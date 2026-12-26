package br.edu.pos.catalogo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication

@io.swagger.v3.oas.annotations.OpenAPIDefinition(servers = {
    @io.swagger.v3.oas.annotations.servers.Server(url="http://localhost:8080/api"),
    @io.swagger.v3.oas.annotations.servers.Server(url="http://localhost:8081")
})
public class Aplicacao {
    public static void main(String[] args) {
        SpringApplication.run(Aplicacao.class, args);
    }
}
