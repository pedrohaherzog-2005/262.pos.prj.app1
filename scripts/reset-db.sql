-- Uso exclusivo no laboratório. Exclui todos os registros das duas tabelas.
TRUNCATE TABLE db_chamados.chamado;
TRUNCATE TABLE db_catalogo.servico;
SOURCE scripts/data-catalogo.sql
SOURCE scripts/data-chamados.sql
