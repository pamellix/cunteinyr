package demo.recommendations;

import demo.recommendations.RecommendationController.Candidate;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationControllerTest {
    private final RecommendationController controller = new RecommendationController();
    private final List<Candidate> books = List.of(
            new Candidate(1, "Роман"), new Candidate(2, "Детектив"), new Candidate(3, "Роман"));

    @Test
    void picksAnotherBookOfSameGenre() {
        assertEquals(3, controller.choose(1, books).id());
    }

    @Test
    void noMatchOrUnknownBook() {
        for (long id : List.of(2L, 42L)) {
            var ex = assertThrows(ResponseStatusException.class, () -> controller.choose(id, books));
            assertEquals(404, ex.getStatusCode().value());
        }
    }
}
