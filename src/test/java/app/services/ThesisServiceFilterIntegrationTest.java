package app.services;

import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisServiceFilterIntegrationTest extends DatabaseIntegrationTest {

    private final ThesisService thesisService = new ThesisService();
    private final ConfigService configService = new ConfigService();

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

    @Test
    void upcomingRegistrationStartsMatchGridFilterAndSortByStartDate() {
        LocalDate today = LocalDate.now();

        Thesis daySeven = TestThesisFactory.validThesis("START-DAY7");
        daySeven.setStartDate(today.plusDays(7));
        Thesis dayThree = TestThesisFactory.validThesis("START-DAY3");
        dayThree.setStartDate(today.plusDays(3));
        Thesis todayStart = TestThesisFactory.validThesis("START-TODAY");
        todayStart.setStartDate(today);
        Thesis tooLate = TestThesisFactory.validThesis("START-DAY8");
        tooLate.setStartDate(today.plusDays(8));
        Thesis alreadyStarted = TestThesisFactory.validThesis("START-PAST");
        alreadyStarted.setStartDate(today.minusDays(1));
        Thesis emailSent = TestThesisFactory.validThesis("START-SENT");
        emailSent.setStartDate(today.plusDays(2));
        emailSent.setRegistrationEmailSent(true);

        for (Thesis thesis : List.of(daySeven, dayThree, todayStart, tooLate, alreadyStarted, emailSent)) {
            ThesisValidation.sanitizeThesis(thesis);
            assertThat(thesisService.saveSanitizedWithResult(thesis)).isTrue();
        }

        List<String> tileIds = thesisService.getUpcomingRegistrationStarts(today, today.plusDays(7))
            .stream().map(Thesis::getStudentId).toList();
        assertThat(tileIds).containsExactly("STUSTART-TODAY", "STUSTART-DAY3", "STUSTART-DAY7");

        FilterCriteria gridFilter = new FilterCriteria();
        gridFilter.setStartDateFrom(today);
        gridFilter.setStartDateTo(today.plusDays(7));
        gridFilter.setPendingEmailType("registration");
        gridFilter.setThesisStatus("active");
        List<String> gridIds = thesisService.getPage(0, 25, null, gridFilter, "startDate", true)
            .stream().map(Thesis::getStudentId).toList();
        assertThat(gridIds).containsExactlyElementsOf(tileIds);
        assertThat(thesisService.count(null, gridFilter)).isEqualTo(tileIds.size());
    }

    @Test
    void dashboardPendingEmailDrilldownsMatchTheirCounters() {
        configService.setValue("general", "deadline_reminder_days", "7");

        Thesis active = TestThesisFactory.validThesis("MAIL-ACTIVE");
        active.setEndDate(LocalDate.now().plusMonths(2));

        Thesis submitted = TestThesisFactory.validThesis("MAIL-SUBMITTED");
        submitted.setSubmittedDate(LocalDate.now().minusDays(1));

        Thesis deadlineDue = TestThesisFactory.validThesis("MAIL-DEADLINE");
        deadlineDue.setEndDate(LocalDate.now().plusDays(3));

        for (Thesis thesis : List.of(active, submitted, deadlineDue)) {
            ThesisValidation.sanitizeThesis(thesis);
            assertThat(thesisService.saveSanitizedWithResult(thesis)).isTrue();
        }

        assertPendingFilterMatchesCounter("registration", thesisService.countThesesNeedingRegistrationEmail());
        assertPendingFilterMatchesCounter("submission", thesisService.countThesesNeedingSubmissionEmail());
        assertPendingFilterMatchesCounter("deadline",
            thesisService.countThesesNeedingDeadlineEmail(LocalDate.now().plusDays(7)));

        FilterCriteria submissionFilter = new FilterCriteria();
        submissionFilter.setPendingEmailType("submission");
        assertThat(thesisService.getPage(0, 100, null, submissionFilter, "studentId", true))
            .extracting(Thesis::getStudentId)
            .contains("STUMAIL-SUBMITTED")
            .doesNotContain("STUMAIL-ACTIVE");
    }

    @Test
    void anyPendingEmailIsExactlyTheUnionOfActionableCategories() {
        Set<String> expected = new HashSet<>();
        for (String type : List.of("registration", "submission", "deadline")) {
            FilterCriteria category = new FilterCriteria();
            category.setPendingEmailType(type);
            thesisService.getPage(0, 1000, null, category, "studentId", true).stream()
                .map(Thesis::getStudentId)
                .forEach(expected::add);
        }

        FilterCriteria any = new FilterCriteria();
        any.setPendingEmailType("any");
        Set<String> actual = thesisService.getPage(0, 1000, null, any, "studentId", true).stream()
            .map(Thesis::getStudentId)
            .collect(java.util.stream.Collectors.toSet());

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void completedRecordWithoutSubmissionIsExcludedFromDeadlineWork() {
        Thesis legacyCompleted = TestThesisFactory.validThesis("DONE-NOSUB");
        legacyCompleted.setEndDate(LocalDate.now().minusDays(10));
        legacyCompleted.setCertificateIssued(true);
        legacyCompleted.setCertificateIssueDate(LocalDate.now().minusDays(1));
        ThesisValidation.sanitizeThesis(legacyCompleted);
        assertThat(thesisService.saveSanitizedWithResult(legacyCompleted)).isTrue();

        assertThat(thesisService.getOverdueTheses())
            .extracting(Thesis::getStudentId)
            .doesNotContain("STUDONE-NOSUB");

        FilterCriteria overdue = new FilterCriteria();
        overdue.setDeadlineStatus("overdue");
        assertThat(thesisService.getPage(0, 100, null, overdue, "studentId", true))
            .extracting(Thesis::getStudentId)
            .doesNotContain("STUDONE-NOSUB");
    }

    @Test
    void databaseDeadlineQueriesIgnoreAnEarlierLegacyExtension() {
        configService.setValue("general", "deadline_reminder_days", "7");
        Thesis thesis = TestThesisFactory.validThesis("LEGACY-EXT");
        thesis.setEndDate(LocalDate.now().plusDays(3));
        thesis.setExtension1(LocalDate.now().minusDays(5));
        ThesisValidation.sanitizeThesis(thesis);
        assertThat(thesisService.saveSanitizedWithResult(thesis)).isTrue();

        assertThat(thesisService.getOverdueTheses())
            .extracting(Thesis::getStudentId)
            .doesNotContain("STULEGACY-EXT");
        assertThat(thesisService.getUpcomingDeadlines())
            .extracting(Thesis::getStudentId)
            .contains("STULEGACY-EXT");
    }

    private void assertPendingFilterMatchesCounter(String type, long expectedCount) {
        FilterCriteria filters = new FilterCriteria();
        filters.setPendingEmailType(type);
        assertThat(thesisService.count(null, filters)).isEqualTo(expectedCount);
    }
}
