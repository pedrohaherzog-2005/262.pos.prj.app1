package br.edu.pos.catalogo;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@RestControllerAdvice
class Erros {
    record Erro(int status, String mensagem) {}

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Erro> negocio(ResponseStatusException ex) {
        int status = ex.getStatusCode().value();
        return ResponseEntity.status(status).body(new Erro(status, ex.getReason()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Erro> campos(MethodArgumentNotValidException ex) {
        String campo = ex.getBindingResult().getFieldErrors().getFirst().getField();
        return ResponseEntity.badRequest().body(new Erro(400, "Campo inválido: " + campo));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<Erro> formato() {
        return ResponseEntity.badRequest().body(new Erro(400, "Confira o JSON, os tipos e o identificador"));
    }

    @ExceptionHandler({DataIntegrityViolationException.class, ObjectOptimisticLockingFailureException.class})
    ResponseEntity<Erro> conflito() {
        return ResponseEntity.status(409).body(new Erro(409, "Registro duplicado ou alterado simultaneamente"));
    }
}
