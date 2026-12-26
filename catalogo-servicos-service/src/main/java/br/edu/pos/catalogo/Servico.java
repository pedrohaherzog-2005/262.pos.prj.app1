package br.edu.pos.catalogo;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import java.util.List;

@Entity
@Table(name="servico")
public class Servico {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @Version public long versao;
    public String nome, categoria, prioridade;
    public int slaHoras;
    public boolean ativo;
}

interface Servicos extends JpaRepository<Servico, Long> {}

@RestController
@RequestMapping("/servicos")
class CatalogoController {
    private final Servicos banco;
    private final int porta;

    CatalogoController(Servicos banco, @org.springframework.beans.factory.annotation.Value("${server.port}") int porta) {
        this.banco = banco;
        this.porta = porta;
    }

    record Entrada(@NotBlank @Size(max=100) String nome,
                   @NotBlank @Size(max=60) String categoria,
                   @NotNull @Pattern(regexp="ALTA|MEDIA|BAIXA") String prioridade,
                   @NotNull @Min(1) @Max(168) Integer slaHoras,
                   @NotNull Boolean ativo) {}

    private Servico salvar(Servico s, Entrada e) {
        s.nome = e.nome().strip();
        s.categoria = e.categoria().strip();
        s.prioridade = e.prioridade();
        s.slaHoras = e.slaHoras();
        s.ativo = e.ativo();
        return banco.saveAndFlush(s);
    }

    @GetMapping public List<Servico> listar() { return banco.findAll(); }

    @GetMapping("/{id}")
    public Servico buscar(@PathVariable long id) {
        return banco.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Serviço inexistente"));
    }

    record Politica(long id, String prioridade, int slaHoras, boolean ativo, int instanciaOrigem) {}

    @GetMapping("/{id}/sla")
    public Politica sla(@PathVariable long id) {
        Servico s = buscar(id);
        return new Politica(s.id, s.prioridade, s.slaHoras, s.ativo, porta);
    }

    @PostMapping @ResponseStatus(CREATED)
    public Servico criar(@RequestBody @Valid Entrada e) { return salvar(new Servico(), e); }

    @PutMapping("/{id}")
    public Servico alterar(@PathVariable long id, @RequestBody @Valid Entrada e) {
        return salvar(buscar(id), e);
    }

    @DeleteMapping("/{id}") @ResponseStatus(NO_CONTENT)
    public void excluir(@PathVariable long id) { banco.delete(buscar(id)); }
}
