package br.edu.pos.chamados;

import java.time.Duration;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.*;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import io.github.resilience4j.bulkhead.*;
import io.github.resilience4j.circuitbreaker.*;
import io.github.resilience4j.retry.*;
import io.micrometer.core.instrument.MeterRegistry;

@Configuration
class ClienteConfig {
    // Eureka usa o endereço físico do registro, sem balanceamento.
    @Bean @Primary
    RestClient.Builder direto() { return RestClient.builder(); }

    @Bean @LoadBalanced
    RestClient.Builder cliente() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(2000);
        return RestClient.builder().requestFactory(factory);
    }
}

@Component
class CatalogoClient {
    record Politica(long id, String prioridade, int slaHoras, boolean ativo, int instanciaOrigem) {}
    private final RestClient http;
    private final Bulkhead limite = Bulkhead.of("catalogo", BulkheadConfig.custom()
        .maxConcurrentCalls(5).maxWaitDuration(Duration.ZERO).build());
    private final Retry retry = Retry.of("catalogo", RetryConfig.custom()
        .maxAttempts(2).waitDuration(Duration.ofMillis(250))
        .retryExceptions(ResourceAccessException.class, HttpServerErrorException.class,
                         IllegalStateException.class).build());
    private final CircuitBreaker circuito = CircuitBreaker.of("catalogo", CircuitBreakerConfig.custom()
        .slidingWindowSize(4).minimumNumberOfCalls(4).failureRateThreshold(50)
        .ignoreExceptions(HttpClientErrorException.class)
        .waitDurationInOpenState(Duration.ofSeconds(15))
        .permittedNumberOfCallsInHalfOpenState(2).build());

    CatalogoClient(@LoadBalanced RestClient.Builder builder, MeterRegistry metricas) {
        http = builder.baseUrl("http://catalogo-servicos-service").build();
        circuito.getEventPublisher().onStateTransition(event ->
            org.slf4j.LoggerFactory.getLogger(CatalogoClient.class).info("Circuito {}", event.getStateTransition()));
        retry.getEventPublisher().onRetry(event -> metricas.counter("catalogo.retries").increment());
    }

    String estado() { return circuito.getState().name(); }

    Politica consultar(long id) {
        try {
            return limite.executeSupplier(() -> circuito.executeSupplier(() ->
                retry.executeSupplier(() -> http.get().uri("/servicos/{id}/sla",id)
                    .retrieve().body(Politica.class))));
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(UNPROCESSABLE_ENTITY, "Serviço inexistente");
        } catch (CallNotPermittedException e) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Circuito aberto. Tente novamente em 15 segundos");
        } catch (BulkheadFullException e) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Limite de consultas simultâneas atingido");
        } catch (RestClientException | IllegalStateException e) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Catálogo indisponível. Operação recusada sem SLA");
        }
    }
}
