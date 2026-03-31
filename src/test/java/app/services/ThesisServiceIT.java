package app.services;

import app.config.HibernateUtil;
import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThesisServiceIT extends IntegrationTestBase {

    private Student persistStudent(String studentId, String name, String surname, String uniEmail) {
        Student student = new Student(name, surname, uniEmail);
        student.setStudentId(studentId);
        student.setDob(LocalDate.of(2000, 1, 1));
        student.setBirthPlace("Marburg");
        student.setDegree("MSc");
        student.setFieldOfStudy("Computer Science");
        student.setExaminationRegulations("PO2024");

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            session.persist(student);
            session.getTransaction().commit();
        }

        return student;
    }

    private Thesis persistThesis(Student student, String title, LocalDate startDate, LocalDate endDate, LocalDate submittedDate) {
        Thesis thesis = new Thesis(student, "Prof. Alpha", "Dr. Beta", title, startDate);
        thesis.setEndDate(endDate);
        thesis.setSubmittedDate(submittedDate);
        thesis.setPreferredLang("EN");
        thesis.setComment("keyword-comment");

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            session.persist(thesis);
            session.getTransaction().commit();
        }

        return thesis;
    }

    @Test
    void crud_lookup_and_basic_search_methods_work() {
        ThesisService service = new ThesisService();
        Student alice = persistStudent("S2001", "Alice", "Anderson", "alice@uni.de");
        Thesis thesis = persistThesis(alice, "Neural IR", LocalDate.now().minusDays(10), LocalDate.now().plusDays(10), null);

        assertFalse(service.getAll().isEmpty());
        assertNotNull(service.findById(thesis.getId()));
        assertEquals(1, service.findByStudent(alice).size());
        assertNotNull(service.findByStudentIdAndTitle("S2001", "Neural IR"));
        assertEquals(1, service.findByExaminer("Prof. Alpha").size());
        assertEquals(1, service.findByReviewer("Dr. Beta").size());

        assertTrue(service.searchByKeyword("ne").isEmpty());
        assertEquals(1, service.searchByKeyword("neural").size());
    }

    @Test
    void fulltext_pagination_filters_count_and_sort_work() {
        ThesisService service = new ThesisService();

        Student alice = persistStudent("S3001", "Alice", "Filter", "alice.filter@uni.de");
        Student bob = persistStudent("S3002", "Bob", "Filter", "bob.filter@uni.de");

        persistThesis(alice, "NLP Search", LocalDate.now().minusDays(30), LocalDate.now().plusDays(3), null);
        persistThesis(bob, "Vision Search", LocalDate.now().minusDays(25), LocalDate.now().plusDays(5), null);

        FullTextSearchService.initializeFullTextIndexes();
        assertFalse(service.fullTextSearch("Search").isEmpty());

        FilterCriteria filters = new FilterCriteria();
        filters.setStudentName("Alice");
        filters.setTitle("NLP");
        filters.setRequirementMet(false);

        List<Thesis> page = service.getPage(0, 10, "Search", filters, "studentName", true);
        assertEquals(1, page.size());

        long count = service.count("Search", filters);
        assertEquals(1, count);
    }

    @Test
    void emailFlags_dashboard_upcoming_overdue_and_dateRange_work() {
        ThesisService service = new ThesisService();

        Student student = persistStudent("S4001", "Dashboard", "User", "dash@uni.de");

        Thesis pendingRegistration = persistThesis(student, "Registration Pending", LocalDate.now().minusDays(5), LocalDate.now().plusDays(2), null);
        pendingRegistration.setRegistrationEmailSent(false);

        Thesis pendingSubmission = persistThesis(student, "Submission Pending", LocalDate.now().minusDays(10), LocalDate.now().plusDays(4), LocalDate.now());
        pendingSubmission.setSubmissionEmailSent(false);

        Thesis deadlinePending = persistThesis(student, "Deadline Pending", LocalDate.now().minusDays(10), LocalDate.now(), null);
        deadlinePending.setDeadlineEmailSent(false);

        Thesis overdue = persistThesis(student, "Overdue", LocalDate.now().minusDays(20), LocalDate.now().minusDays(1), null);

        List<Thesis> needsRegistration = service.getThesesNeedingRegistrationEmail();
        assertFalse(needsRegistration.isEmpty());

        List<Thesis> needsSubmission = service.getThesesNeedingSubmissionEmail();
        assertFalse(needsSubmission.isEmpty());

        List<Thesis> needsDeadline = service.getThesesNeedingDeadlineEmail(LocalDate.now());
        assertFalse(needsDeadline.isEmpty());

        service.bulkUpdateRegistrationEmailSent(needsRegistration, true);
        service.bulkUpdateSubmissionEmailSent(needsSubmission, true);
        service.bulkUpdateDeadlineEmailSent(needsDeadline, true);

        assertNotNull(service.getThesesNeedingRegistrationEmail());
        assertNotNull(service.getThesesNeedingSubmissionEmail());
        assertNotNull(service.getThesesNeedingDeadlineEmail(LocalDate.now()));

        long[] stats = service.getDashboardStats();
        assertEquals(3, stats.length);

        assertNotNull(service.getUpcomingDeadlines());
        assertNotNull(service.getOverdueTheses());

        Instant from = Instant.now().minus(2, ChronoUnit.DAYS);
        Instant to = Instant.now().plus(2, ChronoUnit.DAYS);
        assertFalse(service.getAllByDateRange(from, to).isEmpty());

        service.delete(overdue);
        assertNull(service.findById(overdue.getId()));
    }
}
