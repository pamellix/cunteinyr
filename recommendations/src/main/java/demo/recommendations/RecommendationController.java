package demo.recommendations;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class RecommendationController {
    record Candidate(long id, String genre) {}
    record Result(long id, String reason) {}

    @PostMapping("/internal/recommendations/{id}")
    Result choose(@PathVariable long id, @RequestBody List<Candidate> books) {
        String genre = books.stream().filter(b -> b.id() == id)
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)).genre();
        var other = books.stream().filter(b -> b.id() != id && genre.equals(b.genre()))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new Result(other.id(), "Советуем прочитать ещё одну книгу в жанре «" + genre + "»");
    }
}
