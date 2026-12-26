USE db_chamados;
INSERT IGNORE INTO chamado(id,servico_id,solicitante,descricao,prioridade,status,abertura,prazo,tecnico,solucao,encerramento) VALUES
(1,1,'lia@example.org','Laboratório 2 sem rede','ALTA','ABERTO','2026-11-30 10:00','2026-11-30 12:00',NULL,NULL,NULL),
(2,2,'rui@example.org','Conta bloqueada','MEDIA','EM_ATENDIMENTO','2026-11-30 11:00','2026-11-30 15:00','Lara',NULL,NULL),
(3,3,'bia@example.org','Instalar impressora na recepção','BAIXA','ABERTO','2026-11-30 12:00','2026-12-02 12:00',NULL,NULL,NULL),
(4,4,'ivo@example.org','Falha na caixa compartilhada','ALTA','ENCERRADO','2026-11-30 14:00','2026-11-30 17:00','Leo','Permissão restaurada','2026-11-30 14:40'),
(5,1,'lu@example.org','Porta de rede sem sinal','ALTA','EM_ATENDIMENTO','2026-11-30 15:00','2026-11-30 17:00','Leo',NULL,NULL);
