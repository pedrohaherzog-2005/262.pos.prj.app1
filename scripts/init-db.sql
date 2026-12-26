CREATE DATABASE IF NOT EXISTS db_catalogo CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS db_chamados CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'lab_catalogo'@'localhost' IDENTIFIED BY 'Lab_catalogo_262';
CREATE USER IF NOT EXISTS 'lab_chamados'@'localhost' IDENTIFIED BY 'Lab_chamados_262';
GRANT SELECT,INSERT,UPDATE,DELETE ON db_catalogo.* TO 'lab_catalogo'@'localhost';
GRANT SELECT,INSERT,UPDATE,DELETE ON db_chamados.* TO 'lab_chamados'@'localhost';
