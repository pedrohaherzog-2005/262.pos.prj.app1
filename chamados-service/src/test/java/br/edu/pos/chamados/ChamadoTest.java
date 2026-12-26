package br.edu.pos.chamados;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.web.server.ResponseStatusException;

class ChamadoTest {
    final LocalDateTime t = LocalDateTime.of(2026,12,31,23,0);
    Chamado novo(boolean ativo) {
        return Chamado.abrir(new CatalogoClient.Politica(7,"ALTA",4,ativo,8091),"ana@example.org","Sem rede",t);
    }

    @Test void prazoCruzaAno() {
        var c = novo(true);
        assertEquals("ALTA", c.prioridade);
        assertEquals(LocalDateTime.of(2027,1,1,3,0), c.prazo);
    }

    @Test void inativo() {
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> novo(false)).getStatusCode().value());
    }

    @Test void exigeAtribuicao() {
        var c = novo(true);
        assertThrows(ResponseStatusException.class, () -> c.encerrar("OK",t));
        assertEquals("ABERTO", c.status);
    }

    @Test void preservaFechamento() {
        var c = novo(true);
        c.atribuir("Ana");
        assertThrows(ResponseStatusException.class, () -> c.atribuir("Leo"));
        c.encerrar("Cabo trocado",t.plusMinutes(15));
        assertEquals("ENCERRADO", c.status);
        assertThrows(ResponseStatusException.class, () -> c.encerrar("Outro",t));
        assertEquals("Cabo trocado", c.solucao);
    }
}
