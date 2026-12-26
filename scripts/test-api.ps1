param([switch]$SemCaos)
. "$PSScriptRoot/common.ps1"
$base = 'http://localhost:8080/api'
$dest = Join-Path $Root 'docs/evidencias'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$report = Join-Path $dest "execucao-$stamp.txt"
function Registrar([string]$Texto) {
    Write-Host $Texto
    Add-Content -Path $report -Value $Texto -Encoding UTF8
}
function Verificar($Ok, [string]$Texto) {
    if (!$Ok) { throw "Falha: $Texto" }
    Registrar "OK - $Texto"
}
function Requisicao($Metodo,$Rota,[int]$Esperado,$Dados=$null) {
    $params = @('-sS','--max-time','15','-X',$Metodo,'-o',"$Run/body.txt",'-w','%{http_code}')
    if ($null -ne $Dados) {
        [IO.File]::WriteAllText("$Run/request.json", ($Dados | ConvertTo-Json -Compress))
        $params += @('-H','Content-Type: application/json','--data-binary',"@$Run/request.json")
    }
    $code = & curl.exe @params "$base/$Rota"
    if ($LASTEXITCODE -ne 0) { throw "Falha de transporte em $Rota" }
    $body = [IO.File]::ReadAllText("$Run/body.txt")
    Registrar "$Metodo /api/$Rota -> HTTP $code $body"
    if ([int]$code -ne $Esperado) { throw "Esperado HTTP $Esperado" }
    if ($body) {
        $obj = $body | ConvertFrom-Json
        if ($Esperado -ge 400 -and ($obj.status -ne $Esperado -or !$obj.mensagem)) {
            throw 'Erro sem o contrato status/mensagem'
        }
        return $obj
    }
}

Registrar "Inicio $(Get-Date -Format o) | $([Environment]::OSVersion.VersionString) | PS $($PSVersionTable.PSVersion)"
Wait-LabRoutes
$reg = Invoke-RestMethod 'http://localhost:8761/eureka/apps' -Headers @{Accept='application/json'}
foreach ($app in $reg.applications.application) {
    foreach ($inst in $app.instance) { Registrar "Eureka $($inst.instanceId) $($inst.status)" }
}
foreach ($nome in 'servicos','chamados') {
    $spec = Invoke-RestMethod "http://localhost:8080/v3/api-docs/$nome"
    Verificar ($null -ne $spec.paths."/$nome") "OpenAPI /$nome"
}
$portas = 1..6 | ForEach-Object { (Requisicao GET chamados/previsao/1 200).instanciaOrigem }
Registrar "Sequencia: $($portas -join ' -> ')"
for ($i=1; $i -lt 6; $i++) {
    if ($portas[$i] -eq $portas[$i-1] -or $portas[$i] -notin 8081,8091) { throw 'Sem alternancia' }
}
$s = @{nome="VPN teste $stamp";categoria='Redes';prioridade='ALTA';slaHoras=2;ativo=$true}
$id = (Requisicao POST servicos 201 $s).id
$s.slaHoras = 3
$null = Requisicao PUT "servicos/$id" 200 $s
$null = Requisicao GET "servicos/$id" 200
$null = Requisicao POST chamados 400 @{servicoId=1;solicitante='invalido';descricao='Erro'}
$dados = @{servicoId=$id;solicitante='teste@example.org';descricao='VPN indisponivel'}
$c = Requisicao POST chamados 201 $dados
Verificar ($c.prioridade -eq 'ALTA' -and (([datetime]$c.prazo)-([datetime]$c.abertura)).TotalHours -eq 3) 'SLA de 3 horas'
$r = "chamados/$($c.id)"
$null = Requisicao PUT $r 200 @{descricao='VPN sem acesso desde ontem'}
$null = Requisicao DELETE $r 204
$null = Requisicao GET $r 404
$s.ativo = $false
$null = Requisicao PUT "servicos/$id" 200 $s
$null = Requisicao POST chamados 409 $dados
$null = Requisicao DELETE "servicos/$id" 204
$null = Requisicao POST chamados 422 $dados
$dados.servicoId = 1
$c = Requisicao POST chamados 201 $dados
$r = "chamados/$($c.id)"
$null = Requisicao PATCH "$r/encerramento" 409 @{solucao='Teste'}
$null = Requisicao PATCH "$r/atribuicao" 200 @{tecnico='Ana'}
$fim = Requisicao PATCH "$r/encerramento" 200 @{solucao='Rota corrigida'}
Verificar ($fim.status -eq 'ENCERRADO') 'Encerramento'
if (!$SemCaos) {
    foreach ($port in 8081,8091) {
        if (!(Test-Path "$Run/$port.pid")) { throw "Use start-all.ps1 para controlar $port" }
    }
    $antes = @(Invoke-RestMethod "$base/chamados" | ForEach-Object { $_ }).Count
    try {
        Registrar 'Caos: interrompendo catalogo em 8081 e 8091'
        Stop-LabService 8081
        Stop-LabService 8091
        1..5 | ForEach-Object {
            $null = Requisicao POST chamados 503 $dados
            $estado = Requisicao GET chamados/circuito 200
        }
        Verificar ($estado.estado -eq 'OPEN') 'Circuito aberto'
        $depois = @(Invoke-RestMethod "$base/chamados" | ForEach-Object { $_ }).Count
        Verificar ($antes -eq $depois) "Sem abertura indevida ($antes antes, $depois depois)"
        $null = Requisicao GET $r 200
    } finally {
        Registrar 'Restaurando as duas instancias'
        foreach ($port in 8081,8091) {
            if (!(Test-Path "$Run/$port.pid")) { Start-LabService catalogo-servicos-service $port }
        }
    }
    Wait-LabRoutes
    Start-Sleep 16
    1..2 | ForEach-Object {
        $null = Requisicao GET chamados/previsao/1 200
        $estado = Requisicao GET chamados/circuito 200
    }
    Verificar ($estado.estado -eq 'CLOSED') 'Circuito recuperado'
}
Registrar "Testes concluidos. SemCaos=$SemCaos"
