$ErrorActionPreference = 'Stop'
$Root = Split-Path $PSScriptRoot -Parent
$Run = Join-Path $Root '.run'
New-Item -ItemType Directory -Force -Path $Run | Out-Null

function Stop-LabService([int]$Port) {
    $file = Join-Path $Run "$Port.pid"
    if (!(Test-Path $file)) { return }
    $info = Get-Content $file -Raw | ConvertFrom-Json
    $proc = Get-Process -Id $info.id -ErrorAction SilentlyContinue
    if ($proc) {
        if ($proc.ProcessName -ne 'java' -or [Math]::Abs($proc.StartTime.ToUniversalTime().Ticks - [long]$info.ticks) -gt 1000000) {
            throw "PID reutilizado. Confira $file"
        }
        Stop-Process -InputObject $proc -Force
        $proc.WaitForExit()
    }
    Remove-Item $file
}

function Start-LabService([string]$Service,[int]$Port) {
    $jar = Join-Path $Root "$Service/target/$Service-1.0.0.jar"
    if (!(Test-Path $jar)) { throw "Compile primeiro: $Service" }
    $file = Join-Path $Run "$Port.pid"
    if (Test-Path $file) { throw "Execute stop-all.ps1 antes de iniciar novamente" }
    if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) {
        throw "Porta $Port ocupada"
    }
    Write-Host "Iniciando $Service em $Port"
    $params = @{
        FilePath = 'java.exe'
        ArgumentList = "-Xmx320m -jar `"$jar`" --server.port=$Port"
        WorkingDirectory = $Root
        RedirectStandardOutput = "$Run/$Port.log"
        RedirectStandardError = "$Run/$Port.err"
        WindowStyle = 'Hidden'
        PassThru = $true
    }
    $proc = Start-Process @params
    @{id=$proc.Id; ticks=$proc.StartTime.ToUniversalTime().Ticks.ToString()} | ConvertTo-Json | Set-Content $file
    for ($i=0; $i -lt 90; $i++) {
        if ($proc.HasExited) { break }
        try {
            $health = Invoke-RestMethod "http://localhost:$Port/actuator/health" -TimeoutSec 3
            if ($health.status -eq 'UP') { return }
        } catch {}
        Start-Sleep 2
    }
    throw "Sem health UP em $Port. Consulte .run/$Port.log e .run/$Port.err"
}

function Wait-LabRoutes {
    for ($i=0; $i -lt 60; $i++) {
        try {
            $base = 'http://localhost:8080'
            $a = Invoke-RestMethod "$base/v3/api-docs/servicos" -TimeoutSec 5
            $b = Invoke-RestMethod "$base/v3/api-docs/chamados" -TimeoutSec 5
            $reg = Invoke-RestMethod 'http://localhost:8761/eureka/apps/CATALOGO-SERVICOS-SERVICE' -Headers @{Accept='application/json'} -TimeoutSec 5
            if ($a.openapi -and $b.openapi -and @($reg.application.instance | Where-Object status -eq 'UP').Count -eq 2) {
                Start-Sleep 5
                return
            }
        } catch {}
        Start-Sleep 2
    }
    throw 'Confira o registro no Eureka e as rotas OpenAPI.'
}
