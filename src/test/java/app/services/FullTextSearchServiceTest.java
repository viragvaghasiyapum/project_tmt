package app.services;

import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FullTextSearchServiceTest extends IntegrationTestBase {

    @Test
    void initialize_rebuild_and_search_paths_execute_without_throwing() {
        assertDoesNotThrow(FullTextSearchService::initializeFullTextIndexes);
        assertDoesNotThrow(FullTextSearchService::rebuildIndexes);
        assertTrue(FullTextSearchService.searchThesisIds("ab").isEmpty());
    }

    @Test
    void search_returns_list_for_valid_keyword_after_insert() {
        ThesisService thesisService = new ThesisService();
        Thesis thesis = new Thesis();
        thesis.setStudentId("S-FT-1");
        thesis.setName("Alice");
        thesis.setSurname("Search");
        thesis.setUniEmail("alice.search@uni.de");
        thesis.setDob(LocalDate.of(2000, 1, 1));
        thesis.setBirthPlace("Marburg");
        thesis.setDegree("MSc");
        thesis.setFieldOfStudy("CS");
        thesis.setExaminationRegulations("2020");
        thesis.setExaminer("Prof X");
        thesis.setReviewer("Dr Y");
        thesis.setTitle("FullText Neural Study");
        thesis.setStartDate(LocalDate.now().minusDays(5));

        assertTrue(thesisService.saveWithResult(thesis));

        assertDoesNotThrow(FullTextSearchService::initializeFullTextIndexes);
        List<Long> ids = FullTextSearchService.searchThesisIds("Neural");
        assertNotNull(ids);
    }
}
