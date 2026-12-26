USE db_chamados;
CREATE TABLE IF NOT EXISTS chamado (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 servico_id BIGINT NOT NULL CHECK(servico_id>0),
 solicitante VARCHAR(120) NOT NULL,
 descricao VARCHAR(500) NOT NULL,
 prioridade VARCHAR(10) NOT NULL CHECK(prioridade IN ('ALTA','MEDIA','BAIXA')),
 status VARCHAR(24) NOT NULL,
 tecnico VARCHAR(80),
 solucao VARCHAR(500),
 abertura DATETIME(6) NOT NULL,
 prazo DATETIME(6) NOT NULL,
 encerramento DATETIME(6),
 versao BIGINT NOT NULL DEFAULT 0,
 INDEX ix_fila(status,prazo),
 INDEX ix_servico(servico_id),
 CHECK(prazo>abertura),
 CHECK((status='ABERTO' AND tecnico IS NULL AND encerramento IS NULL AND solucao IS NULL)
 OR (status='EM_ATENDIMENTO' AND tecnico IS NOT NULL AND encerramento IS NULL AND solucao IS NULL)
 OR (status='ENCERRADO' AND tecnico IS NOT NULL AND encerramento IS NOT NULL AND encerramento>=abertura AND solucao IS NOT NULL))
);
