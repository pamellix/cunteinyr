package demo.catalog;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
class RecommendationClient {
    record Candidate(long id, String genre) {}
    record Result(long id, String reason) {}
    private final RestClient http;

    RecommendationClient(RestClient.Builder builder, @Value("${recommendations.url}") String url) {
        // Spring's configured builder propagates the trace context to the next service.
        http = builder.baseUrl(url).build();
    }

    Result choose(long id, List<CatalogController.Book> books) {
        var candidates = books.stream().map(b -> new Candidate(b.id(), b.genre())).toList();
        try {
            var result = http.post().uri("/internal/recommendations/{id}", id)
                    .body(candidates).retrieve().body(Result.class);
            if (result == null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
            return result;
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Нет ответа от рекомендаций", e);
        }
    }
}
