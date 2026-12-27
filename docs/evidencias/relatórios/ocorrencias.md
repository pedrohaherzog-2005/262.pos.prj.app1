# Ocorrências no Windows 11

**Projeto 262.pos.prj.app1 — Central de Atendimento de TI**  
Pedro Henrique Alvarenga Herzog

Os três sintomas abaixo foram observados no PowerShell durante a preparação do ambiente. Os procedimentos de correção e verificação permitem reproduzir o diagnóstico. O registro do circuito documenta uma etapa posterior de execução.

## 1. Cliente MariaDB não reconhecido

Ao executar `mariadb --version`, o PowerShell retornou `CommandNotFoundException`. A falha ocorreu antes de qualquer tentativa de conexão. O terminal não localizou o programa cliente.

**Diagnóstico e solução.** Localizar o executável com `Get-ChildItem "C:\Program Files\MariaDB*\bin\mariadb.exe"`. Se encontrado, adicionar ao Path do usuário a pasta bin correspondente e reabrir o terminal. Se o cliente estiver ausente, incluir o cliente de linha de comando na instalação do MariaDB.

**Verificação.** Executar `Get-Command mariadb` e `mariadb --version`. O primeiro comando deve indicar o caminho do cliente e o segundo deve exibir a versão instalada.

## 2. Maven não reconhecido na compilação

O comando `mvn` retornou `CommandNotFoundException` nas quatro iterações do laço de compilação. O PowerShell não conseguiu iniciar o Maven para nenhum dos módulos.

**Diagnóstico e solução.** Conferir `Get-Command mvn` e `where.exe mvn`. Localizar a pasta bin que contém mvn.cmd, extrair a distribuição binária do Maven caso ainda esteja ausente e adicionar essa pasta ao Path. Reabrir o terminal e conferir a versão do Java usada pelo Maven.

**Verificação.** Executar `mvn -version` e repetir a compilação da seção 5.3 do README. Espera-se Java 21 e um BUILD SUCCESS por módulo.

## 3. Bloqueio de scripts pelo PowerShell

A chamada `.\scripts\start-all.ps1` retornou `PSSecurityException` com identificação `UnauthorizedAccess`. A política de execução impediu o carregamento do inicializador.

**Diagnóstico e solução.** Consultar `Get-ExecutionPolicy -List`. Quando permitido pelas políticas da máquina, usar `Set-ExecutionPolicy -Scope Process -ExecutionPolicy RemoteSigned` na sessão atual. Caso os arquivos baixados estejam marcados como externos, revisar os scripts do projeto e desbloquear somente os arquivos confiáveis com `Get-ChildItem .\scripts\*.ps1 | Unblock-File`.

**Verificação.** Executar `.\scripts\start-all.ps1` na mesma janela e conferir os registros no Eureka. A configuração no escopo Process termina ao fechar a sessão.

## Evidência posterior de funcionamento

Em 26/12/2026, o log do serviço de chamados na porta 8082 registrou as seguintes transições durante o experimento de resiliência.

| Horário local (UTC−03) | Transição | Interpretação |
|---|---|---|
| 20:41:26.881 | CLOSED → OPEN | O circuito abriu e passou a recusar novas consultas protegidas. |
| 20:42:46.057 | OPEN → HALF_OPEN | O circuito admitiu chamadas de teste para avaliar a recuperação. |
| 20:42:46.814 | HALF_OPEN → CLOSED | O circuito voltou ao funcionamento normal. |

Fonte — [transicoes.txt](transicoes.txt). O arquivo registra o comportamento do circuito. Os códigos HTTP e a contagem de chamados antes e depois da interrupção devem ser conferidos no relatório de execução da API.
