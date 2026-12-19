package demo.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogControllerTest {
    @Test
    void unknownBookDoesNotTriggerRemoteCall() {
        var client = mock(RecommendationClient.class);
        var catalog = spy(new CatalogController(null, client, null));
        doReturn(List.of()).when(catalog).books();
        var ex = assertThrows(ResponseStatusException.class, () -> catalog.recommend(99));
        assertEquals(404, ex.getStatusCode().value());
        verifyNoInteractions(client);
    }
}
