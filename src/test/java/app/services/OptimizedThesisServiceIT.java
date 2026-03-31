package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OptimizedThesisServiceIT extends IntegrationTestBase {

    private Student persistStudent(String studentId, String name, String surname, String degree) {
        StudentService studentService = new StudentService();
        Student student = new Student(name, surname, studentId.toLowerCase() + "@uni.de");
        student.setStudentId(studentId);
        student.setDob(LocalDate.of(2000, 1, 1));
        student.setBirthPlace("Marburg");
        student.setDegree(degree);
        student.setFieldOfStudy("Computer Science");
        student.setExaminationRegulations("PO2024");
        studentService.save(student);
        return studentService.findByStudentId(studentId);
    }

    private Thesis persistThesis(Student student, String title, String examiner, String reviewer, LocalDate startDate) {
        Thesis thesis = new Thesis(student, examiner, reviewer, title, startDate);
        thesis.setRequirementMet(false);
        thesis.setAlumniParticipation(false);
        thesis.setRegistrationEmailSent(false);
        thesis.setSubmissionEmailSent(false);
        thesis.setDeadlineEmailSent(false);

        OptimizedThesisService service = new OptimizedThesisService();
        service.save(thesis);
        return service.searchPaginated(0, 50, title, null).getResults().stream()
                .filter(t -> title.equals(t.getTitle()))
                .findFirst()
                .orElse(null);
    }

    @Test
    void paginated_search_filters_sort_and_uniques_work() {
        OptimizedThesisService service = new OptimizedThesisService();

        Student s1 = persistStudent("S8001", "Alice", "Zulu", "MSc");
        Student s2 = persistStudent("S8002", "Bob", "Alpha", "BSc");

        Thesis t1 = persistThesis(s1, "Optimized Search A", "Prof One", "Dr One", LocalDate.now().minusDays(20));
        Thesis t2 = persistThesis(s2, "Optimized Search B", "Prof Two", "Dr Two", LocalDate.now().minusDays(10));

        assertNotNull(t1);
        assertNotNull(t2);

        ThesisSearchFilter filter = new ThesisSearchFilter();
        filter.setDegree("BSc");
        filter.setSortBy("studentName");
        filter.setDescending(false);

        SearchResult<Thesis> result = service.searchPaginated(0, 10, "Optimized", filter);
        assertEquals(1, result.getResults().size());
        assertEquals("Optimized Search B", result.getResults().getFirst().getTitle());
        assertTrue(result.getTotalCount() >= 1);

        List<String> examiners = service.getUniqueExaminers();
        List<String> reviewers = service.getUniqueReviewers();
        assertTrue(examiners.contains("Prof One") || examiners.contains("Prof Two"));
        assertTrue(reviewers.contains("Dr One") || reviewers.contains("Dr Two"));

        Thesis found = service.findById(result.getResults().getFirst().getId());
        assertNotNull(found);

        service.delete(found);
        assertNull(service.findById(found.getId()));
    }

    @Test
    void paginated_search_supports_boolean_date_and_sort_field_combinations() {
        OptimizedThesisService service = new OptimizedThesisService();

        Student s1 = persistStudent("S8101", "Nina", "Bravo", "MSc");
        Student s2 = persistStudent("S8102", "Omar", "Charlie", "BSc");

        Thesis t1 = new Thesis(s1, "Prof A", "Dr A", "Predicate Thesis A", LocalDate.now().minusDays(8));
        t1.setRequirementMet(true);
        t1.setAlumniParticipation(false);
        t1.setRegistrationEmailSent(true);
        t1.setSubmissionEmailSent(false);
        t1.setDeadlineEmailSent(true);
        service.save(t1);

        Thesis t2 = new Thesis(s2, "Prof B", "Dr B", "Predicate Thesis B", LocalDate.now().minusDays(2));
        t2.setRequirementMet(false);
        t2.setAlumniParticipation(true);
        t2.setRegistrationEmailSent(false);
        t2.setSubmissionEmailSent(true);
        t2.setDeadlineEmailSent(false);
        service.save(t2);

        ThesisSearchFilter strict = new ThesisSearchFilter();
        strict.setExaminer("Prof A");
        strict.setReviewer("Dr A");
        strict.setDegree("MSc");
        strict.setFieldOfStudy("Computer Science");
        strict.setStartDateFrom(LocalDate.now().minusDays(20));
        strict.setStartDateTo(LocalDate.now().minusDays(1));
        strict.setRequirementMet(true);
        strict.setAlumniParticipation(false);
        strict.setRegistrationEmailSent(true);
        strict.setSubmissionEmailSent(false);
        strict.setDeadlineEmailSent(true);

        strict.setSortBy("studentId");
        strict.setDescending(false);
        SearchResult<Thesis> studentIdSort = service.searchPaginated(0, 10, "Predicate", strict);
        assertEquals(1, studentIdSort.getResults().size());
        assertEquals("Predicate Thesis A", studentIdSort.getResults().getFirst().getTitle());

        strict.setSortBy("degree");
        SearchResult<Thesis> degreeSort = service.searchPaginated(0, 10, "Predicate", strict);
        assertEquals(1, degreeSort.getResults().size());

        strict.setSortBy("fieldOfStudy");
        SearchResult<Thesis> fieldSort = service.searchPaginated(0, 10, "Predicate", strict);
        assertEquals(1, fieldSort.getResults().size());

        // Unknown sort field uses default branch in getSortPath switch.
        strict.setSortBy("startDate");
        SearchResult<Thesis> defaultSortPath = service.searchPaginated(0, 10, "Predicate", strict);
        assertEquals(1, defaultSortPath.getResults().size());

        // Keyword shorter than 3 should bypass keyword predicate branch and still use filters.
        SearchResult<Thesis> shortKeyword = service.searchPaginated(0, 10, "ab", strict);
        assertEquals(1, shortKeyword.getResults().size());
    }
}
