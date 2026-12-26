# Arquitetura da central de TI

```mermaid
flowchart TD
  U["PowerShell ou Swagger UI"] --> G["Gateway 8080"]
  G -->|"lb://chamados-service"| B["Chamados 8082"]
  G -->|"lb://catalogo-servicos-service"| A["Catálogo 8081 e 8091"]
  B -->|"GET /servicos/{id}/sla"| A
  G -.-> E["Eureka 8761"]
  A -.-> E
  B -.-> E
  A --> C[("db_catalogo • 3306")]
  B --> D[("db_chamados • 3306")]
```

As linhas tracejadas indicam registro e descoberta. O Eureka fornece endereços ao cliente e não encaminha requisições de negócio. O gateway remove o prefixo /api. As duas instâncias do catálogo compartilham apenas o banco do próprio serviço.

**Catálogo** é responsável pela oferta de suporte. Cada serviço tem nome único, categoria, disponibilidade, prioridade e prazo de resolução em horas. A equipe pode desativar temporariamente uma oferta. Uma exclusão definitiva mantém o histórico de chamados porque os IDs são externos e os prazos já foram registrados.

**Chamados** é responsável pela fila e pelo ciclo de atendimento. A abertura consulta o catálogo antes de gravar, copia a prioridade e soma as horas ao instante UTC. A edição altera apenas a descrição. Atribuição, solução e encerramento pertencem a esse contexto e continuam disponíveis quando o catálogo cai.

```mermaid
stateDiagram-v2
    [*] --> ABERTO
    ABERTO --> EM_ATENDIMENTO : atribuir técnico
    EM_ATENDIMENTO --> ENCERRADO : registrar solução
    ABERTO --> [*] : excluir
    ENCERRADO --> [*]
```

## Rotas pelo gateway

Base em http://localhost:8080. Os campos dos corpos estão nos exemplos do script de teste e no Swagger.

| Método | Caminho | Resultado |
|---|---|---|
| GET | /api/servicos | Lista o catálogo |
| POST | /api/servicos | Cria oferta com SLA de 1 a 168 horas, 201 |
| GET | /api/servicos/{id} | Detalha oferta |
| PUT | /api/servicos/{id} | Substitui dados da oferta |
| DELETE | /api/servicos/{id} | Exclui oferta, 204 |
| GET | /api/servicos/{id}/sla | Exibe política e porta de origem |
| GET | /api/chamados | Lista a fila |
| GET | /api/chamados/{id} | Consulta histórico individual |
| POST | /api/chamados | Abre com prazo calculado, 201 |
| PUT | /api/chamados/{id} | Altera descrição enquanto aberto |
| PATCH | /api/chamados/{id}/atribuicao | Exige técnico e estado ABERTO |
| PATCH | /api/chamados/{id}/encerramento | Exige solução e estado EM_ATENDIMENTO |
| DELETE | /api/chamados/{id} | Exclui apenas aberto, 204 |
| GET | /api/chamados/previsao/{servicoId} | Consulta política via B → A sem gravar |
| GET | /api/chamados/circuito | Consulta estado do Circuit Breaker |
| GET | /v3/api-docs/servicos | OpenAPI do catálogo |
| GET | /v3/api-docs/chamados | OpenAPI da fila |

Erros de domínio usam os campos status e mensagem. Entrada inválida retorna 400, recurso local ausente 404, conflito de estado ou duplicidade 409, referência externa ausente na abertura 422 e indisponibilidade 503. Falhas de infraestrutura geradas diretamente pelo gateway podem usar o formato padrão do Spring.
