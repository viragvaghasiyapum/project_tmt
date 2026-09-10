package app.services;

import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisServiceQueryIntegrationTest extends DatabaseIntegrationTest {

    private final ThesisService thesisService = new ThesisService();

    @BeforeEach
    void insertSampleTheses() {
        Thesis first = TestThesisFactory.validThesis("QRY01");
        Thesis second = TestThesisFactory.validThesis("QRY02");
        second.setDegree("Bachelor");
        ThesisValidation.sanitizeThesis(first);
        ThesisValidation.sanitizeThesis(second);
        thesisService.saveSanitizedWithResult(first);
        thesisService.saveSanitizedWithResult(second);
    }

    @Test
    void getPage_returnsPagedResults() {
        List<Thesis> page = thesisService.getPage(0, 10, null, "studentId", true);

        assertThat(page).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void count_matchesFilteredResults() {
        FilterCriteria filters = new FilterCriteria();
        filters.setDegree("Master");

        long total = thesisService.count(null, filters);
        List<Thesis> page = thesisService.getPage(0, 50, null, filters, "studentId", true);

        assertThat(total).isGreaterThanOrEqualTo(1);
        assertThat(page).allMatch(t -> "Master".equals(t.getDegree()));
    }

    @Test
    void getDashboardStats_returnsThreeCounters() {
        long[] stats = thesisService.getDashboardStats();

        assertThat(stats).hasSize(3);
        assertThat(stats[0] + stats[1] + stats[2]).isGreaterThanOrEqualTo(2);
    }

    @Test
    void findByStudentId_returnsMatchingRecords() {
        List<Thesis> matches = thesisService.findByStudentId("STUQRY01");

        assertThat(matches).isNotEmpty();
        assertThat(matches.get(0).getStudentId()).isEqualTo("STUQRY01");
    }
}
