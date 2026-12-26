# Decisões e validação

## Consistência e disponibilidade

O SLA usa horas corridas, inclusive fins de semana. Por exemplo, com prazo de três horas, uma solicitação aberta às 23h vence às 02h do dia seguinte. A fila mantém o compromisso assumido mesmo que o catálogo mude. A contrapartida é que a oferta pode ser desativada entre a leitura e a gravação. Não há transação distribuída.

O cliente direto atende ao registro Eureka. O RestClient marcado com @LoadBalanced resolve catalogo-servicos-service e distribui consultas por round-robin. As duas instâncias usam o mesmo schema. Isso tolera a perda de um processo, mas a falha do MariaDB local pode afetar os dois serviços.

## Experimento de caos

1. Com as duas instâncias registradas, consulte seis vezes a previsão pelo serviço de chamados. A sequência deve alternar entre 8081 e 8091. Não use outras janelas de teste durante a medição.
2. O teste interrompe os dois processos do catálogo e repete cinco aberturas. Derrubar só uma instância pode ser insuficiente porque a repetição pode encontrar a outra.
3. O Bulkhead admite cinco consultas simultâneas, sem fila. O Retry permite duas tentativas totais do GET, com intervalo de 250 ms, para falha de transporte, descoberta ou erro 5xx. Os limites de conexão e leitura são 1 e 2 segundos. O POST de criação não é repetido automaticamente.
4. O circuito avalia as quatro últimas chamadas lógicas, com mínimo de quatro e limiar de 50% de falhas. Um 404 remoto é ignorado. Com o circuito aberto, as novas operações dependentes recebem 503 imediatamente. O fallback impede prazos inventados. A contagem de chamados deve permanecer igual e a consulta local deve continuar funcionando.
5. O bloco finally reinicia as duas instâncias. Após pelo menos 15 segundos, a primeira sondagem leva a HALF_OPEN. Duas sondagens bem-sucedidas fecham o circuito. O arquivo de execução registra os estados observados. Para conferir as transições use `Select-String -Path .run/8082.log -Pattern 'Circuito'`.

## Autoria e distribuição

Projeto individual preparado para Pedro Henrique Alvarenga Herzog. Escopo sob sua responsabilidade para revisão e entrega individual — catálogo, chamados, infraestrutura, scripts, testes e documentação. O código e a documentação tiveram auxílio de IA. A validação no Windows, a seleção das evidências e a publicação devem refletir o trabalho efetivamente realizado pelo aluno.
