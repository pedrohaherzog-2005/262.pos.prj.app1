USE db_catalogo;
INSERT IGNORE INTO servico(id,nome,categoria,prioridade,sla_horas,ativo) VALUES
(1,'Rede indisponível','Redes','ALTA',2,1),
(2,'Desbloqueio de conta','Identidade','MEDIA',4,1),
(3,'Instalação de impressora','Equipamentos','BAIXA',48,1),
(4,'Correio indisponível','Comunicação','ALTA',3,1),
(5,'Acesso remoto legado','Redes','BAIXA',24,0);
