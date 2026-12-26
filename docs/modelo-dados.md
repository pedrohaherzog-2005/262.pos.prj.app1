# Persistência por serviço

## db_catalogo

```mermaid
erDiagram
  SERVICO {
    BIGINT id PK
    VARCHAR nome UK
    VARCHAR categoria
    VARCHAR prioridade
    INT sla_horas
    BIT ativo
    BIGINT versao
  }
```

O índice (categoria, ativo) permite filtrar a oferta. A prioridade aceita ALTA, MEDIA e BAIXA. A categoria é um rótulo sem ciclo de vida próprio.

## db_chamados

```mermaid
erDiagram
  CHAMADO {
    BIGINT id PK
    BIGINT servico_id
    VARCHAR solicitante
    VARCHAR descricao
    VARCHAR prioridade
    VARCHAR status
    VARCHAR tecnico
    VARCHAR solucao
    DATETIME abertura
    DATETIME prazo
    DATETIME encerramento
    BIGINT versao
  }
```

Há um índice por serviço e outro por estado e prazo. O banco verifica a coerência entre estado, técnico, solução e encerramento. As datas são armazenadas em UTC sem sufixo de fuso.

Cada banco tem uma tabela de domínio. Não há relacionamentos internos que exijam FK. Um serviço pode originar vários chamados, mas servico_id é referência lógica validada por HTTP. Uma FK cruzada acoplaria os bancos e impediria uma exclusão independente. A versão em cada registro permite ao JPA detectar gravações concorrentes.
