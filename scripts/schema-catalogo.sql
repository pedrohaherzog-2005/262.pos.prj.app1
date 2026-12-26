USE db_catalogo;
CREATE TABLE IF NOT EXISTS servico (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 nome VARCHAR(100) NOT NULL UNIQUE,
 categoria VARCHAR(60) NOT NULL,
 prioridade VARCHAR(10) NOT NULL CHECK(prioridade IN ('ALTA','MEDIA','BAIXA')),
 sla_horas INT NOT NULL CHECK(sla_horas BETWEEN 1 AND 168),
 ativo BIT(1) NOT NULL,
 versao BIGINT NOT NULL DEFAULT 0,
 INDEX ix_categoria(categoria,ativo)
);
