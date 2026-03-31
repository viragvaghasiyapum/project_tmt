package app.services;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SearchResultTest {

    @Test
    void paginationMetadata_isCalculatedCorrectly() {
        SearchResult<String> result = new SearchResult<>(List.of("a", "b"), 21, 1, 10);

        assertEquals(3, result.getTotalPages());
        assertTrue(result.hasNext());
        assertTrue(result.hasPrevious());
    }

    @Test
    void paginationMetadata_handlesFirstAndLastPage() {
        SearchResult<String> firstPage = new SearchResult<>(List.of("a"), 1, 0, 10);
        SearchResult<String> lastPage = new SearchResult<>(List.of("a"), 20, 1, 10);

        assertFalse(firstPage.hasPrevious());
        assertFalse(firstPage.hasNext());

        assertTrue(lastPage.hasPrevious());
        assertFalse(lastPage.hasNext());
    }
}
