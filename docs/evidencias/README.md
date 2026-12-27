# Evidências para a entrega no Windows

Execute o README em uma pasta recém-extraída. Grave as capturas nesta pasta com Win + Shift + S e salve a imagem. Preserve a barra de endereço ou o comando e os resultados. Não capture senhas, tokens ou dados pessoais reais.

| Arquivo sugerido | O que precisa ficar visível |
|---|---|
| 01-eureka.png | localhost:8761 com API-GATEWAY, CHAMADOS-SERVICE e as duas entradas UP de CATALOGO-SERVICOS-SERVICE |
| 02-swagger.png | localhost:8080/swagger-ui.html com o seletor aberto e as duas definições |
| 03-balanceamento.png | Seis respostas de previsão com instanciaOrigem alternando entre 8081 e 8091 |
| 04-validacao.png | POST inválido e HTTP 400 com status e mensagem |
| 05-caos.png | HTTP 503, OPEN, contagem preservada e recuperação até CLOSED |

O teste cria execucao-*.txt nesta pasta com saídas reais. Guarde o relatório completo de uma execução bem-sucedida sem o parâmetro SemCaos. Para localizar os trechos no terminal use, a partir da raiz,

```powershell
$saida = Get-ChildItem .\docs\evidencias\execucao-*.txt | Sort-Object LastWriteTime -Descending | Select-Object -First 1
Select-String -Path $saida.FullName -Pattern 'Sequencia|HTTP 400|HTTP 503|estado|indevida|concluidos'
Select-String -Path .run\8082.log -Pattern 'Circuito' | Set-Content .\docs\evidencias\transicoes.txt
```

## Diagnóstico no Windows

Os casos abaixo são orientações de diagnóstico. A especificação pede ao menos três problemas reais encontrados no Windows. Registre em ocorrencias.md os sintomas que observou, comando de diagnóstico, causa, correção aplicada e resultado da repetição. Não apresente uma hipótese como incidente ocorrido.

| Sintoma | Como verificar | Como resolver |
|---|---|---|
| mvn não reconhecido | Get-Command mvn e where.exe mvn | Adicione a pasta bin do Maven ao Path e reabra o PowerShell. Confira mvn -version. |
| release version 21 not supported | Compare mvn -version, javac -version e $env:JAVA_HOME | Aponte JAVA_HOME para a raiz do JDK 21 e coloque seu bin antes das instalações antigas. |
| Conexão recusada no MariaDB | Get-Service *Maria* e Test-NetConnection 127.0.0.1 -Port 3306 | Inicie o serviço instalado e ajuste DB_PORT para a porta real antes do setup e da subida. |
| Porta 8080 ocupada | Get-NetTCPConnection -LocalPort 8080 -State Listen e Get-Process -Id seguido do número OwningProcess | Encerre a aplicação identificada pelo próprio menu ou use stop-all se for uma execução anterior deste projeto. |
| Script baixado bloqueado | Get-ExecutionPolicy -List e Get-Item .\scripts\start-all.ps1 -Stream * | Após revisar o conteúdo, use Unblock-File nos scripts baixados. Respeite políticas administradas da máquina. |

## Problemas encontrados e soluções

Os problemas encontrados durante a execução do projeto no Windows
e suas respectivas soluções estão documentados em
[ocorrencias.md](relatórios/ocorrencias.md).

## Transições do Circuit Breaker

O registro das transições ocorridas durante o experimento de
resiliência está disponível em [transicoes.txt](relatórios/transicoes.txt).

## GitHub e AVA

Crie um repositório vazio no GitHub. Se privado, convide rfdouro e confirme o acesso. Revise, teste e registre cada etapa conforme avançar. Em equipe, cada integrante deve contribuir com a própria conta e atualizar a divisão de tarefas e o README. Não versione a pasta .run nem o conteúdo de target.

```powershell
git init -b main
git add .gitignore scripts/*.sql eureka-server
git commit -m "Prepara bancos isolados e registro Eureka"
git add catalogo-servicos-service
git commit -m "Implementa catalogo e consulta de SLA"
git add chamados-service
git commit -m "Implementa fluxo de atendimento, resiliencia e testes"
git add api-gateway scripts/*.ps1
git commit -m "Integra gateway, Swagger e automacao local"
git add README.md docs
git commit -m "Documenta arquitetura e resultados medidos no Windows"
git status
git remote add origin https://github.com/SEU_USUARIO/SEU_REPOSITORIO.git
git push -u origin main
git archive --format=zip --output=../262.pos.prj.app1.zip HEAD
```

Substitua SEU_USUARIO e SEU_REPOSITORIO antes de cadastrar a origem. Escolha uma pasta de saída sem outro ZIP de mesmo nome. O comando archive inclui somente arquivos já registrados no commit. Verifique se todas as evidências constam em `git ls-files docs/evidencias`. Extraia o ZIP final em outra pasta e repita o README. Não rode as duas cópias simultaneamente.

No AVA faça uma única postagem com o ZIP, link do repositório e nome completo de cada participante. Confira o prazo na plataforma. A especificação dispensa seminário.
