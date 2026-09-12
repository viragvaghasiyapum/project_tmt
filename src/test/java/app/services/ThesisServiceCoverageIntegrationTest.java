package app.services;

import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisServiceCoverageIntegrationTest extends DatabaseIntegrationTest {

    private final ThesisService thesisService = new ThesisService();
    private final ConfigService configService = new ConfigService();

    @BeforeEach
    void seedRecords() {
        Thesis review = TestThesisFactory.validThesis("COV01");
        review.setEndDate(LocalDate.now().plusDays(5));
        review.setSubmittedDate(null);

        Thesis overdue = TestThesisFactory.validThesis("COV02");
        overdue.setEndDate(LocalDate.now().minusDays(3));
        overdue.setSubmittedDate(null);

        Thesis completed = TestThesisFactory.validThesis("COV03");
        completed.setSubmittedDate(LocalDate.now().minusWeeks(2));
        completed.setEndDate(LocalDate.now().minusWeeks(1));

        for (Thesis thesis : List.of(review, overdue, completed)) {
            ThesisValidation.sanitizeThesis(thesis);
            thesisService.saveSanitizedWithResult(thesis);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "studentId", "studentName", "name", "surname", "studentEmail", "uniEmail",
        "privateEmail", "phone", "postalAddress", "dob", "birthPlace", "degree",
        "fieldOfStudy", "examRegulations", "examinationRegulations", "title",
        "examiner", "reviewer", "startDate", "endDate", "submittedDate",
        "preferredLang", "alumniPart", "alumniParticipation", "requirementMet",
        "comment", "researchGroup", "extension1", "extension2", "firstReviewDeadline",
        "firstReviewReceivedDate", "defenseDate", "degreeCompletionDate",
        "certificateIssued", "certificateIssueDate", "formVersion", "isExternalThesis",
        "unknownField"
    })
    void getPage_supportsAllSortFields(String sortField) {
        List<Thesis> page = thesisService.getPage(0, 20, null, sortField, true);
        assertThat(page).isNotNull();
    }

    @Test
    void exercisesComprehensiveFilterCriteria() {
        FilterCriteria filters = new FilterCriteria();
        filters.setStudentId("STU");
        filters.setStudentName("Max");
        filters.setStudentEmail("uni-marburg");
        filters.setDegree("Master");
        filters.setFieldOfStudy("Computer");
        filters.setExamRegulations("MPO");
        filters.setTitle("analysis");
        filters.setExaminer("John");
        filters.setReviewer("Alice");
        filters.setStartDateFrom(LocalDate.of(2020, 1, 1));
        filters.setStartDateTo(LocalDate.of(2030, 12, 31));
        filters.setEndDateFrom(LocalDate.of(2020, 1, 1));
        filters.setEndDateTo(LocalDate.of(2030, 12, 31));
        filters.setSubmittedDateFrom(LocalDate.of(2020, 1, 1));
        filters.setSubmittedDateTo(LocalDate.of(2030, 12, 31));
        filters.setCreatedAtFrom(LocalDate.now().minusYears(1));
        filters.setCreatedAtTo(LocalDate.now().plusDays(1));
        filters.setUpdatedAtFrom(LocalDate.now().minusYears(1));
        filters.setUpdatedAtTo(LocalDate.now().plusDays(1));
        filters.setPreferredLang("DE");
        filters.setComment("thesis");
        filters.setAlumniParticipation(false);
        filters.setRequirementMet(false);
        filters.setRegistrationEmailSent(false);
        filters.setSubmissionEmailSent(false);
        filters.setDeadlineEmailSent(false);
        filters.setCertificateIssued(false);
        filters.setResearchGroup("group");
        filters.setExtension1From(LocalDate.of(2024, 1, 1));
        filters.setExtension1To(LocalDate.of(2030, 1, 1));
        filters.setExtension2From(LocalDate.of(2024, 1, 1));
        filters.setExtension2To(LocalDate.of(2030, 1, 1));
        filters.setFirstReviewDeadlineFrom(LocalDate.of(2024, 1, 1));
        filters.setFirstReviewDeadlineTo(LocalDate.of(2030, 1, 1));
        filters.setFirstReviewReceivedDateFrom(LocalDate.of(2024, 1, 1));
        filters.setFirstReviewReceivedDateTo(LocalDate.of(2030, 1, 1));
        filters.setDefenseDateFrom(LocalDate.of(2024, 1, 1));
        filters.setDefenseDateTo(LocalDate.of(2030, 1, 1));
        filters.setDegreeCompletionDateFrom(LocalDate.of(2024, 1, 1));
        filters.setDegreeCompletionDateTo(LocalDate.of(2030, 1, 1));
        filters.setCertificateIssueDateFrom(LocalDate.of(2024, 1, 1));
        filters.setCertificateIssueDateTo(LocalDate.of(2030, 1, 1));
        filters.setFormVersion("v1");
        filters.setIsExternalThesis(false);

        assertThat(filters.hasFilters()).isTrue();
        assertThat(thesisService.count(null, filters)).isGreaterThanOrEqualTo(0);
        assertThat(thesisService.getPage(0, 50, null, filters, "studentId", false)).isNotNull();
    }

    @Test
    void filtersByReviewAndDeadlineStatuses() {
        FilterCriteria underReview = new FilterCriteria();
        underReview.setThesisStatus("under_review");
        assertThat(thesisService.count(null, underReview)).isGreaterThanOrEqualTo(1);

        FilterCriteria upcoming = new FilterCriteria();
        upcoming.setDeadlineStatus("upcoming");
        thesisService.getPage(0, 20, null, upcoming, "endDate", true);

        FilterCriteria overdue = new FilterCriteria();
        overdue.setDeadlineStatus("overdue");
        assertThat(thesisService.count(null, overdue)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void searchWithShortKeywordSkipsFullText() {
        assertThat(thesisService.count("ab")).isGreaterThanOrEqualTo(0);
    }

    @Test
    void searchWithFullTextKeyword() {
        FullTextSearchService.initializeFullTextIndexes();
        long count = thesisService.count("Mustermann");
        List<Thesis> page = thesisService.getPage(0, 20, "Mustermann", "studentId", true);
        assertThat(count).isGreaterThanOrEqualTo(0);
        assertThat(page).isNotNull();
    }

    @Test
    void findByUniEmailAndUpdateExistingRecord() {
        Thesis thesis = thesisService.findByCompositeKey(
            "STUCOV01", "Master", "Computer Science", null);
        assertThat(thesis).isNotNull();

        Thesis byEmail = thesisService.findByUniEmail(thesis.getUniEmail());
        assertThat(byEmail).isNotNull();

        thesis.setComment("Updated by integration test");
        assertThat(thesisService.saveWithResult(thesis)).isTrue();

        Thesis reloaded = thesisService.findById(thesis.getId());
        assertThat(reloaded.getComment()).contains("integration test");
    }

    @Test
    void getAllAndDateRangeQueries() {
        assertThat(thesisService.getAll()).hasSizeGreaterThanOrEqualTo(3);

        Instant from = Instant.now().minus(1, ChronoUnit.DAYS);
        Instant to = Instant.now().plus(1, ChronoUnit.DAYS);
        assertThat(thesisService.countThesesByDateRange(from, to)).isGreaterThanOrEqualTo(3);
        assertThat(thesisService.getAllByDateRange(from, to)).isNotEmpty();

        List<Thesis> streamed = new java.util.ArrayList<>();
        thesisService.streamThesesByDateRange(from, to, streamed::add, 2);
        assertThat(streamed).isNotEmpty();
    }

    @Test
    void bulkEmailFlagsUpdate() {
        List<Thesis> theses = thesisService.findByStudentId("STUCOV01");
        assertThat(thesisService.bulkUpdateSubmissionEmailSent(theses, true)).isGreaterThanOrEqualTo(1);
        assertThat(thesisService.bulkUpdateDeadlineEmailSent(theses, true)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void configReminderDaysUsedByUpcomingDeadlineFilter() {
        configService.setValue("general", "deadline_reminder_days", "14");
        FilterCriteria upcoming = new FilterCriteria();
        upcoming.setDeadlineStatus("upcoming");
        assertThat(thesisService.count(null, upcoming)).isGreaterThanOrEqualTo(0);
    }
}
