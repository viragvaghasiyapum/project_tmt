package app.services;

import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisServiceFilterIntegrationTest extends DatabaseIntegrationTest {

    private final ThesisService thesisService = new ThesisService();

    @BeforeEach
    void seedVariedTheses() {
        Thesis inProgress = TestThesisFactory.validThesis("FLT01");
        inProgress.setEndDate(LocalDate.now().plusMonths(2));
        inProgress.setSubmittedDate(null);
        inProgress.setRegistrationEmailSent(false);

        Thesis completed = TestThesisFactory.validThesis("FLT02");
        completed.setSubmittedDate(LocalDate.now().minusMonths(1));
        completed.setEndDate(LocalDate.now().minusDays(10));
        completed.setRegistrationEmailSent(true);
        completed.setSubmissionEmailSent(true);
        completed.setCertificateIssued(true);
        completed.setCertificateIssueDate(LocalDate.now().minusDays(3));

        Thesis withComment = TestThesisFactory.validThesis("FLT03");
        withComment.setComment("Needs follow-up from examination office");
        withComment.setAlumniParticipation(true);
        withComment.setRequirementMet(true);

        for (Thesis thesis : List.of(inProgress, completed, withComment)) {
            ThesisValidation.sanitizeThesis(thesis);
            thesisService.saveSanitizedWithResult(thesis);
        }
    }

    @Test
    void filtersByThesisStatusActive() {
        FilterCriteria filters = new FilterCriteria();
        filters.setThesisStatus("active");

        List<Thesis> results = thesisService.getPage(0, 50, null, filters, "studentId", true);
        assertThat(results).isNotEmpty();
        assertThat(results).allMatch(t -> t.getSubmittedDate() == null);
    }

    @Test
    void filtersByThesisStatusCompleted() {
        FilterCriteria filters = new FilterCriteria();
        filters.setThesisStatus("completed");

        List<Thesis> results = thesisService.getPage(0, 50, null, filters, "studentId", true);
        assertThat(results).extracting(Thesis::getStudentId).contains("STUFLT02");
    }

    @Test
    void overdueUsesEffectiveDeadlineNotEndDate() {
        Thesis extended = TestThesisFactory.validThesis("EXT01");
        extended.setEndDate(LocalDate.now().minusDays(20));    // original deadline lapsed
        extended.setExtension2(LocalDate.now().plusDays(30));  // extension moves it into the future
        extended.setSubmittedDate(null);

        Thesis lapsed = TestThesisFactory.validThesis("EXT02");
        lapsed.setEndDate(LocalDate.now().minusDays(20));      // lapsed, no extension
        lapsed.setSubmittedDate(null);

        for (Thesis thesis : List.of(extended, lapsed)) {
            ThesisValidation.sanitizeThesis(thesis);
            thesisService.saveSanitizedWithResult(thesis);
        }

        List<String> overdueIds = thesisService.getOverdueTheses().stream()
            .map(Thesis::getStudentId).toList();
        assertThat(overdueIds).contains("STUEXT02");       // no extension -> still overdue
        assertThat(overdueIds).doesNotContain("STUEXT01"); // extension into the future -> not overdue
    }

    @Test
    void dashboardStats_countSubmittedButNotCertifiedAsUnderReview() {
        Thesis submittedOnly = TestThesisFactory.validThesis("REV09");
        submittedOnly.setSubmittedDate(LocalDate.now().minusDays(5)); // submitted, no certificate/completion
        ThesisValidation.sanitizeThesis(submittedOnly);
        thesisService.saveSanitizedWithResult(submittedOnly);

        long[] stats = thesisService.getDashboardStats(); // [active, underReview, completed]
        assertThat(stats[1]).isGreaterThanOrEqualTo(1);   // submitted-but-not-certified counts as under review
    }

    @Test
    void filtersByStudentNamePartialMatch() {
        FilterCriteria filters = new FilterCriteria();
        filters.setStudentName("Must");

        assertThat(thesisService.count(null, filters)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void filtersByCommentAndBooleanFlags() {
        FilterCriteria filters = new FilterCriteria();
        filters.setComment("examination");
        filters.setAlumniParticipation(true);
        filters.setRequirementMet(true);

        List<Thesis> results = thesisService.getPage(0, 50, null, filters, "studentId", true);
        assertThat(results).extracting(Thesis::getStudentId).contains("STUFLT03");
    }

    @Test
    void filtersByDateRanges() {
        FilterCriteria filters = new FilterCriteria();
        filters.setStartDateFrom(LocalDate.of(2020, 1, 1));
        filters.setStartDateTo(LocalDate.of(2030, 12, 31));

        assertThat(thesisService.count(null, filters)).isGreaterThanOrEqualTo(3);
    }

    @Test
    void filtersByPendingEmailFlag() {
        FilterCriteria filters = new FilterCriteria();
        filters.setAnyPendingEmail(true);

        assertThat(thesisService.count(null, filters)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void streamAllThesesProcessesEveryRecord() {
        AtomicInteger counter = new AtomicInteger();
        thesisService.streamAllTheses(ignored -> counter.incrementAndGet(), 2);
        assertThat(counter.get()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void findByExaminerAndReviewer() {
        assertThat(thesisService.findByExaminer("Prof. Dr. John Smith")).isNotEmpty();
        assertThat(thesisService.findByReviewer("Prof. Dr. Alice Brown")).isNotEmpty();
    }

    @Test
    void bulkUpdateRegistrationEmailSent() {
        List<Thesis> pending = thesisService.findByStudentId("STUFLT01");
        int updated = thesisService.bulkUpdateRegistrationEmailSent(pending, true);
        assertThat(updated).isGreaterThanOrEqualTo(1);
    }

    @Test
    void getDistinctFieldValuesUsesCache() {
        List<String> degrees = thesisService.getDistinctFieldValues("degree");
        assertThat(degrees).isNotEmpty();
        ThesisService.clearDistinctValuesCache();
        assertThat(thesisService.getDistinctFieldValues("degree")).isNotEmpty();
    }

    @Test
    void fullTextSearchFindsByKeyword() {
        FullTextSearchService.initializeFullTextIndexes();
        List<Thesis> matches = thesisService.fullTextSearch("Mustermann");
        assertThat(matches).isNotEmpty();
    }

    @Test
    void getUpcomingDeadlinesAndOverdueLists() {
        assertThat(thesisService.getUpcomingDeadlines()).isNotNull();
        assertThat(thesisService.getOverdueTheses()).isNotNull();
    }

    @Test
    void emailPendingCountersAreNonNegative() {
        assertThat(thesisService.countThesesNeedingRegistrationEmail()).isGreaterThanOrEqualTo(0);
        assertThat(thesisService.countThesesNeedingSubmissionEmail()).isGreaterThanOrEqualTo(0);
        assertThat(thesisService.countThesesNeedingDeadlineEmail(LocalDate.now().plusDays(30)))
            .isGreaterThanOrEqualTo(0);
    }
}
