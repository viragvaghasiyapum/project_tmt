package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThesisServiceFilterCoverageIT extends IntegrationTestBase {

    @Test
    void advanced_filter_conditions_cover_multiple_query_branches() {
        StudentService studentService = new StudentService();
        ThesisService thesisService = new ThesisService();

        Student student = new Student("Alice", "Filter", "alice.filter2@uni.de");
        student.setStudentId("S-FILTER-1");
        student.setDob(LocalDate.of(2000, 1, 1));
        student.setBirthPlace("Marburg");
        student.setDegree("MSc");
        student.setFieldOfStudy("Computer Science");
        student.setExaminationRegulations("PO2024");
        studentService.save(student);

        Student persisted = studentService.findByStudentId("S-FILTER-1");
        Thesis thesis = new Thesis(persisted, "Prof Filter", "Dr Filter", "Advanced Query Thesis", LocalDate.now().minusDays(20));
        thesis.setEndDate(LocalDate.now().plusDays(20));
        thesis.setSubmittedDate(LocalDate.now().minusDays(1));
        thesis.setPreferredLang("EN");
        thesis.setComment("keyword-comment");
        thesis.setAlumniParticipation(true);
        thesis.setRequirementMet(true);
        thesisService.save(thesis);

        FilterCriteria filters = new FilterCriteria();
        filters.setStudentIdFrom("S-");
        filters.setStudentIdTo("S-ZZZ");
        filters.setStudentName("Alice");
        filters.setStudentEmail("alice.filter2");
        filters.setDegree("MSc");
        filters.setFieldOfStudy("Computer");
        filters.setExamRegulations("PO2024");
        filters.setTitle("Advanced Query");
        filters.setExaminer("Prof");
        filters.setReviewer("Dr");
        filters.setStartDateFrom(LocalDate.now().minusDays(30));
        filters.setStartDateTo(LocalDate.now());
        filters.setEndDateFrom(LocalDate.now().plusDays(1));
        filters.setEndDateTo(LocalDate.now().plusDays(30));
        filters.setSubmittedDateFrom(LocalDate.now().minusDays(5));
        filters.setSubmittedDateTo(LocalDate.now());
        filters.setCreatedAtFrom(LocalDate.now().minusDays(2));
        filters.setCreatedAtTo(LocalDate.now().plusDays(1));
        filters.setUpdatedAtFrom(LocalDate.now().minusDays(2));
        filters.setUpdatedAtTo(LocalDate.now().plusDays(1));
        filters.setPreferredLang("EN");
        filters.setComment("keyword");
        filters.setAlumniParticipation(true);
        filters.setRequirementMet(true);

        long count = thesisService.count(null, filters);
        assertEquals(1, count);

        List<Thesis> page = thesisService.getPage(0, 10, null, filters, "title", true);
        assertEquals(1, page.size());
        assertEquals("Advanced Query Thesis", page.getFirst().getTitle());
    }
}
