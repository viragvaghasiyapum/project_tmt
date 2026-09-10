package app.services;

import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class FullTextSearchServiceIntegrationTest extends DatabaseIntegrationTest {

    private final ThesisService thesisService = new ThesisService();

    @BeforeEach
    void seedSearchableThesis() {
        FullTextSearchService.initializeFullTextIndexes();

        Thesis thesis = TestThesisFactory.validThesis("FTS01");
        thesis.setTitle("Quantum cryptography in distributed systems");
        ThesisValidation.sanitizeThesis(thesis);
        thesisService.saveSanitizedWithResult(thesis);

        FullTextSearchService.rebuildIndexes();
    }

    @Test
    void initializeFullTextIndexes_runsWithoutError() {
        assertThatCode(() -> FullTextSearchService.initializeFullTextIndexes())
            .doesNotThrowAnyException();
    }

    @Test
    void searchThesisIds_findsMatchingKeyword() {
        List<Long> ids = FullTextSearchService.searchThesisIds("Quantum");

        assertThat(ids).isNotEmpty();
    }

    @Test
    void searchThesisIds_returnsEmptyForShortKeyword() {
        assertThat(FullTextSearchService.searchThesisIds("Qu")).isEmpty();
    }
}
