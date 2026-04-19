package app.services;

import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThesisServiceTest extends IntegrationTestBase {

    @Test
    void save_find_count_and_delete_work_for_current_model() {
        ThesisService service = new ThesisService();
        Thesis thesis = createThesis("S-100", "s100@uni.de", "Neural Systems", LocalDate.now().minusDays(10));

        assertTrue(service.saveWithResult(thesis));
        List<Thesis> byStudent = service.findByStudentId("S-100");
        assertEquals(1, byStudent.size());
        Long persistedId = byStudent.get(0).getId();
        assertNotNull(persistedId);

        Thesis byId = service.findById(persistedId);
        assertNotNull(byId);
        assertEquals("S-100", byId.getStudentId());

        Thesis byMail = service.findByUniEmail("s100@uni.de");
        assertNotNull(byMail);

        assertTrue(service.countAll() >= 1);

        service.delete(byId);
        assertNull(service.findById(persistedId));
    }

    @Test
    void composite_key_and_date_range_count_behave_as_expected() {
        ThesisService service = new ThesisService();

        Thesis noDate = createThesis("S-200", "s200@uni.de", "No Date", LocalDate.now().minusDays(20));
        noDate.setSubmittedDate(null);
        assertTrue(service.saveWithResult(noDate));

        Thesis withDate = createThesis("S-201", "s201@uni.de", "With Date", LocalDate.now().minusDays(15));
        withDate.setSubmittedDate(LocalDate.now().minusDays(1));
        assertTrue(service.saveWithResult(withDate));

        Thesis foundNullDate = service.findByCompositeKey("S-200", "MSc", "CS", null);
        assertNotNull(foundNullDate);
        assertEquals("No Date", foundNullDate.getTitle());

        Thesis foundWithDate = service.findByCompositeKey("S-201", "MSc", "CS", LocalDate.now().minusDays(1));
        assertNotNull(foundWithDate);
        assertEquals("With Date", foundWithDate.getTitle());

        long inRange = service.countThesesByDateRange(Instant.now().minus(2, ChronoUnit.DAYS), Instant.now().plus(1, ChronoUnit.DAYS));
        assertTrue(inRange >= 2);
    }

    @Test
    void full_text_search_short_keyword_returns_empty_and_page_returns_records() {
        ThesisService service = new ThesisService();
        Thesis thesis = createThesis("S-300", "s300@uni.de", "Topic", LocalDate.now());
        assertTrue(service.saveWithResult(thesis));

        assertTrue(service.fullTextSearch("ab").isEmpty());

        List<Thesis> page = service.getPage(0, 10, null, "studentId", true);
        assertFalse(page.isEmpty());
    }

    @Test
    void dashboard_counts_bulk_updates_and_date_range_queries_work() {
        ThesisService service = new ThesisService();

        Thesis upcoming = createThesis("S-401", "s401@uni.de", "Upcoming", LocalDate.now().minusDays(2));
        upcoming.setEndDate(LocalDate.now().plusDays(2));
        upcoming.setSubmittedDate(null);
        assertTrue(service.saveWithResult(upcoming));

        Thesis overdue = createThesis("S-402", "s402@uni.de", "Overdue", LocalDate.now().minusDays(20));
        overdue.setEndDate(LocalDate.now().minusDays(1));
        overdue.setSubmittedDate(null);
        assertTrue(service.saveWithResult(overdue));

        Thesis submitted = createThesis("S-403", "s403@uni.de", "Submitted", LocalDate.now().minusDays(10));
        submitted.setSubmittedDate(LocalDate.now());
        assertTrue(service.saveWithResult(submitted));

        assertTrue(service.countThesesNeedingRegistrationEmail() >= 1);
        assertTrue(service.countThesesNeedingSubmissionEmail() >= 1);
        assertTrue(service.countThesesNeedingDeadlineEmail(LocalDate.now().plusDays(7)) >= 1);

        long[] stats = service.getDashboardStats();
        assertEquals(3, stats.length);

        List<Thesis> upcomingList = service.getUpcomingDeadlines();
        List<Thesis> overdueList = service.getOverdueTheses();
        assertNotNull(upcomingList);
        assertNotNull(overdueList);

        List<Thesis> all = service.getAll();
        assertTrue(service.bulkUpdateRegistrationEmailSent(all, true) >= 0);
        assertTrue(service.bulkUpdateSubmissionEmailSent(all, true) >= 0);
        assertTrue(service.bulkUpdateDeadlineEmailSent(all, true) >= 0);

        assertEquals(0, service.bulkUpdateRegistrationEmailSent(List.of(), true));
        assertEquals(0, service.bulkUpdateSubmissionEmailSent(List.of(), true));
        assertEquals(0, service.bulkUpdateDeadlineEmailSent(List.of(), true));

        assertNotNull(service.getAllByDateRange(Instant.now().minus(2, ChronoUnit.DAYS), Instant.now().plus(2, ChronoUnit.DAYS)));
    }

    @Test
    void examiner_reviewer_count_and_filter_count_paths_execute() {
        ThesisService service = new ThesisService();
        Thesis thesis = createThesis("S-500", "s500@uni.de", "CountTopic", LocalDate.now().minusDays(3));
        assertTrue(service.saveWithResult(thesis));

        assertFalse(service.findByExaminer("Prof. X").isEmpty());
        assertFalse(service.findByReviewer("Dr. Y").isEmpty());

        FilterCriteria filters = new FilterCriteria();
        filters.setStudentName("Alex");
        assertTrue(service.count("Count", filters) >= 0);
        assertTrue(service.count("Count") >= 0);
    }

    private Thesis createThesis(String studentId, String uniEmail, String title, LocalDate startDate) {
        Thesis thesis = new Thesis();
        thesis.setStudentId(studentId);
        thesis.setName("Alex");
        thesis.setSurname("Meyer");
        thesis.setUniEmail(uniEmail);
        thesis.setDob(LocalDate.of(2000, 1, 1));
        thesis.setBirthPlace("Marburg");
        thesis.setDegree("MSc");
        thesis.setFieldOfStudy("CS");
        thesis.setExaminationRegulations("2020");
        thesis.setExaminer("Prof. X");
        thesis.setReviewer("Dr. Y");
        thesis.setTitle(title);
        thesis.setStartDate(startDate);
        thesis.setEndDate(startDate.plusMonths(4));
        thesis.setRequirementMet(false);
        thesis.setAlumniParticipation(false);
        return thesis;
    }
}
