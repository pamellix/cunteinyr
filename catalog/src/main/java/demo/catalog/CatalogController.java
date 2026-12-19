package demo.catalog;

import io.micrometer.tracing.Tracer;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/books")
public class CatalogController {
    record Book(long id, String title, String author, String genre, int favorites) {}
    record Suggestion(Book book, String reason, String traceId) {}

    private final JdbcClient db;
    private final RecommendationClient client;
    private final Tracer tracer;

    CatalogController(JdbcClient db, RecommendationClient client, Tracer tracer) {
        this.db = db;
        this.client = client;
        this.tracer = tracer;
    }

    @GetMapping
    public List<Book> books() {
        return db.sql("""
            SELECT b.id, b.title, a.name AS author, b.genre, b.favorites
            FROM books b JOIN authors a ON a.id = b.author_id ORDER BY b.id
            """).query(Book.class).list();
    }

    @PostMapping("/{id}/favorite")
    public int favorite(@PathVariable long id) {
        return db.sql("UPDATE books SET favorites = favorites + 1 WHERE id = ? RETURNING favorites")
                .param(id).query(Integer.class).optional().orElseThrow(CatalogController::missing);
    }

    @GetMapping("/{id}/recommendation")
    public Suggestion recommend(@PathVariable long id) {
        List<Book> all = books();
        if (all.stream().noneMatch(b -> b.id() == id)) throw missing();
        var result = client.choose(id, all);
        var selected = all.stream().filter(b -> b.id() == result.id()).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        var span = tracer.currentSpan();
        return new Suggestion(selected, result.reason(), span == null ? "" : span.context().traceId());
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Книга не найдена");
    }
}
