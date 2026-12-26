package br.edu.pos.chamados;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import java.util.List;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name="chamado")
public class Chamado {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @Version public long versao;
    public long servicoId;
    public String solicitante, descricao, prioridade, status, tecnico, solucao;
    public LocalDateTime abertura, prazo, encerramento;

    static Chamado abrir(CatalogoClient.Politica p, String email, String texto, LocalDateTime agora) {
        if (!p.ativo()) throw new ResponseStatusException(CONFLICT,"Serviço desativado");
        var c = new Chamado();
        c.servicoId = p.id();
        c.solicitante = email;
        c.descricao = texto;
        c.prioridade = p.prioridade();
        c.abertura = agora;
        c.prazo = agora.plusHours(p.slaHoras());
        c.status = "ABERTO";
        return c;
    }

    void exigir(String esperado) {
        if (!esperado.equals(status)) throw new ResponseStatusException(CONFLICT,"Estado exigido: " + esperado);
    }

    void atribuir(String nome) {
        exigir("ABERTO");
        tecnico = nome;
        status = "EM_ATENDIMENTO";
    }

    void encerrar(String texto, LocalDateTime agora) {
        exigir("EM_ATENDIMENTO");
        solucao = texto;
        encerramento = agora;
        status = "ENCERRADO";
    }
}

interface Chamados extends JpaRepository<Chamado, Long> {}

@RestController
@RequestMapping("/chamados")
class ChamadosController {
    private final Chamados banco;
    private final CatalogoClient catalogo;

    ChamadosController(Chamados banco, CatalogoClient catalogo) {
        this.banco = banco;
        this.catalogo = catalogo;
    }

    record Abertura(@NotNull @Positive Long servicoId,
                    @NotBlank @Email @Size(max=120) String solicitante,
                    @NotBlank @Size(max=500) String descricao) {}
    record Edicao(@NotBlank @Size(max=500) String descricao) {}
    record Atribuicao(@NotBlank @Size(max=80) String tecnico) {}
    record Fechamento(@NotBlank @Size(max=500) String solucao) {}
    record Circuito(String estado) {}

    @GetMapping("/circuito")
    public Circuito circuito() { return new Circuito(catalogo.estado()); }

    @GetMapping("/previsao/{servicoId}")
    public CatalogoClient.Politica prever(@PathVariable long servicoId) {
        return catalogo.consultar(servicoId);
    }

    @GetMapping public List<Chamado> listar() { return banco.findAll(); }

    @GetMapping("/{id}")
    public Chamado buscar(@PathVariable long id) {
        return banco.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Chamado inexistente"));
    }

    private LocalDateTime agora() { return LocalDateTime.now(ZoneOffset.UTC).withNano(0); }

    @PostMapping @ResponseStatus(CREATED)
    public Chamado criar(@RequestBody @Valid Abertura e) {
        var sla = catalogo.consultar(e.servicoId());
        return banco.saveAndFlush(Chamado.abrir(sla, e.solicitante(), e.descricao(), agora()));
    }

    @PutMapping("/{id}")
    public Chamado editar(@PathVariable long id, @RequestBody @Valid Edicao e) {
        var c = buscar(id);
        c.exigir("ABERTO");
        c.descricao = e.descricao();
        return banco.saveAndFlush(c);
    }

    @PatchMapping("/{id}/atribuicao")
    public Chamado atribuir(@PathVariable long id, @RequestBody @Valid Atribuicao e) {
        var c = buscar(id);
        c.atribuir(e.tecnico());
        return banco.saveAndFlush(c);
    }

    @PatchMapping("/{id}/encerramento")
    public Chamado encerrar(@PathVariable long id, @RequestBody @Valid Fechamento e) {
        var c = buscar(id);
        c.encerrar(e.solucao(), agora());
        return banco.saveAndFlush(c);
    }

    @DeleteMapping("/{id}") @ResponseStatus(NO_CONTENT)
    public void excluir(@PathVariable long id) {
        var c = buscar(id);
        c.exigir("ABERTO");
        banco.delete(c);
    }
}
