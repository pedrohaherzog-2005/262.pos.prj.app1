# 1. Central de atendimento de TI

Projeto Aplicado I • 262.pos.prj.app1 • Tema 10 — Central de atendimento (help desk de TI).

## 2. Integrante

Pedro Henrique Alvarenga Herzog — trabalho individual.

## 3. Sistema

A equipe de TI define a prioridade e o prazo de cada serviço. Na abertura de um chamado, a fila consulta a política vigente, registra o prazo e exige que um técnico assuma a demanda antes do encerramento.

| Projeto Maven | Porta local | Responsabilidade |
|---|---|---|
| eureka-server | 8761 | Registro e descoberta |
| catalogo-servicos-service | 8081 e 8091 | Ofertas, categorias e SLA em db_catalogo |
| chamados-service | 8082 | Abertura, atribuição e solução em db_chamados |
| api-gateway | 8080 | Entrada HTTP e Swagger agregado |

## 4. Pré-requisitos

Windows 11 com PowerShell 5.1 ou 7, curl.exe, JDK 21, Maven 3.9.x e MariaDB Server 11.8.x local com cliente mariadb no PATH. Git para a entrega. O primeiro build requer acesso ao Maven Central. Spring Boot 4.1.3, Spring Cloud 2025.1.5 e Springdoc 3.2.1 estão definidos nos POMs. Todos os processos são locais, sem Docker ou WSL.

## 5. Execução no PowerShell

Extraia o ZIP em uma pasta curta, por exemplo C:\Projetos\CentralTI. Abra o PowerShell nessa pasta, ao lado deste README. Revise os scripts antes de executá-los. Se necessário, desbloqueie somente os scripts revisados com `Get-ChildItem .\scripts\*.ps1 | Unblock-File`.

### 5.1 Conferir ambiente e banco

```powershell
java -version
javac -version
mvn -version
mariadb --version
curl.exe --version
Get-Service -Name '*Maria*'
$env:DB_PORT = '3306'
Test-NetConnection 127.0.0.1 -Port $env:DB_PORT
```

Confirme Java 21 também em mvn -version e TcpTestSucceeded igual a True. Se o MariaDB estiver parado, inicie o serviço em services.msc. Para instalação na porta 3360 do exemplo de aula, troque 3306 por 3360 acima e mantenha a mesma janela.

### 5.2 Preparar dados

Use uma instalação de laboratório. O cliente solicitará a senha administrativa local. Não salve essa senha em arquivos.

```powershell
mariadb --default-character-set=utf8mb4 --abort-source-on-error -h 127.0.0.1 -P $env:DB_PORT -u root -p -e "source scripts/setup.sql"
if ($LASTEXITCODE -ne 0) { throw 'Falha ao preparar o banco' }
mariadb -h 127.0.0.1 -P $env:DB_PORT -u root -p -e "SELECT COUNT(*) FROM db_catalogo.servico; SELECT COUNT(*) FROM db_chamados.chamado;"
```

Em instalação limpa, espere 5 e 5. O script chama init-db, schemas e cargas em ordem. Repetir preserva registros existentes. Os usuários locais lab_catalogo e lab_chamados usam as senhas fictícias Lab_catalogo_262 e Lab_chamados_262. Se esses usuários já existirem, o script preservará suas senhas. Nesse caso defina CATALOGO_PASSWORD e CHAMADOS_PASSWORD no ambiente com os valores correspondentes. Os serviços só recebem permissões de leitura e escrita no próprio banco.

### 5.3 Compilar e testar com Maven

```powershell
foreach ($projeto in 'eureka-server','catalogo-servicos-service','chamados-service','api-gateway') {
    mvn -f ".\$projeto\pom.xml" clean package
    if ($LASTEXITCODE -ne 0) { throw "Build falhou em $projeto" }
}
```

Confira quatro ocorrências de BUILD SUCCESS e os testes do módulo de chamados.

### 5.4 Subir e testar

```powershell
.\scripts\start-all.ps1
```

Aguarde a mensagem Pronto. Faça as capturas do Eureka e Swagger da seção 6. Feche outras rotinas que consultem o catálogo durante a medição.

```powershell
.\scripts\test-api.ps1
```

O teste usa a oferta inicial 1, cria um chamado encerrado por execução e salva a saída em docs/evidencias. O experimento interrompe as duas instâncias do catálogo iniciadas pelo script e volta a iniciá-las. O resultado esperado inclui alternância, HTTP 400, 409, 422 e 503, OPEN, HALF_OPEN e CLOSED. Para uma verificação parcial use `.\scripts\test-api.ps1 -SemCaos`. Se houver erro confira .run, pare os processos e reinicie após corrigir.

### 5.5 Parar

```powershell
.\scripts\stop-all.ps1
```

O MariaDB instalado permanece ativo. Para descartar **todos os dados de laboratório** e restaurar os exemplos, somente com os serviços parados e se desejar apagar os registros, execute `mariadb --default-character-set=utf8mb4 --abort-source-on-error -h 127.0.0.1 -P $env:DB_PORT -u root -p -e "source scripts/reset-db.sql"`.

## 6. Acesso

- [Eureka](http://localhost:8761) — confira duas instâncias do catálogo e uma de cada cliente restante.
- [Swagger agregado](http://localhost:8080/swagger-ui.html) — selecione servicos ou chamados no menu de definições e o servidor http://localhost:8080/api.
- [Swagger do catálogo](http://localhost:8081/swagger-ui.html) e [Swagger dos chamados](http://localhost:8082/swagger-ui.html).
- [Serviços](http://localhost:8080/api/servicos), [chamados](http://localhost:8080/api/chamados) e [previsão de SLA](http://localhost:8080/api/chamados/previsao/1).
- Em cada porta consulte /actuator/health e /actuator/metrics.

```powershell
$api = 'http://localhost:8080/api'
$corpo = @{servicoId=1; solicitante='ana@example.org'; descricao='Sem rede na sala 2'} | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$api/chamados" -ContentType 'application/json' -Body $corpo
```

## 7. Documentação

Na [pasta docs](docs/) estão [arquitetura e rotas](docs/arquitetura.md), [modelo de dados](docs/modelo-dados.md), [decisões e caos](docs/decisoes.md), [capturas, diagnóstico e entrega](docs/evidencias/README.md), [Problemas encontrados e soluções (Troubleshooting)](docs/evidencias/relatórios/ocorrencias.md) e [Transições do Circuit Breaker](docs/evidencias/relatórios/transicoes.txt).

## 8. Limitações e melhorias

Uso didático em localhost, sem autenticação ou dados pessoais reais. As consultas de lista ainda não têm paginação. O prazo considera horas corridas. Melhorias propostas incluem autorização por perfil, calendário de expediente, auditoria de alterações e réplicas do registro e do banco.
