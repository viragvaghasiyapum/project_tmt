package app.services;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThesisServiceInternalTest {

    @Test
    void add_filter_conditions_and_duplicate_detection_cover_internal_branches() throws Exception {
        ThesisService service = new ThesisService();

        FilterCriteria filters = new FilterCriteria();
        filters.setStudentIdFrom("S1");
        filters.setStudentIdTo("S9");
        filters.setStudentName("Alice");
        filters.setStudentEmail("uni");
        filters.setDegree("MSc");
        filters.setFieldOfStudy("CS");
        filters.setExamRegulations("PO");
        filters.setTitle("AI");
        filters.setExaminer("Prof");
        filters.setReviewer("Dr");
        filters.setStartDateFrom(LocalDate.now().minusDays(10));
        filters.setStartDateTo(LocalDate.now().plusDays(1));
        filters.setEndDateFrom(LocalDate.now().minusDays(5));
        filters.setEndDateTo(LocalDate.now().plusDays(20));
        filters.setSubmittedDateFrom(LocalDate.now().minusDays(2));
        filters.setSubmittedDateTo(LocalDate.now().plusDays(2));
        filters.setCreatedAtFrom(LocalDate.now().minusDays(7));
        filters.setCreatedAtTo(LocalDate.now());
        filters.setUpdatedAtFrom(LocalDate.now().minusDays(7));
        filters.setUpdatedAtTo(LocalDate.now());
        filters.setPreferredLang("DE");
        filters.setComment("x");
        filters.setAlumniParticipation(false);
        filters.setRequirementMet(true);
        filters.setCertificateIssued(false);
        filters.setRegistrationEmailSent(false);
        filters.setSubmissionEmailSent(true);
        filters.setDeadlineEmailSent(false);
        filters.setAnyPendingEmail(true);
        filters.setResearchGroup("RG");
        filters.setExtension1From(LocalDate.now().minusDays(1));
        filters.setExtension1To(LocalDate.now().plusDays(1));
        filters.setExtension2From(LocalDate.now().minusDays(1));
        filters.setExtension2To(LocalDate.now().plusDays(1));
        filters.setFirstReviewDeadlineFrom(LocalDate.now().minusDays(1));
        filters.setFirstReviewDeadlineTo(LocalDate.now().plusDays(1));
        filters.setFirstReviewReceivedDateFrom(LocalDate.now().minusDays(1));
        filters.setFirstReviewReceivedDateTo(LocalDate.now().plusDays(1));
        filters.setDefenseDateFrom(LocalDate.now().minusDays(1));
        filters.setDefenseDateTo(LocalDate.now().plusDays(1));
        filters.setDegreeCompletionDateFrom(LocalDate.now().minusDays(1));
        filters.setDegreeCompletionDateTo(LocalDate.now().plusDays(1));
        filters.setCertificateIssueDateFrom(LocalDate.now().minusDays(1));
        filters.setCertificateIssueDateTo(LocalDate.now().plusDays(1));
        filters.setFormVersion("v1");
        filters.setIsExternalThesis(true);
        filters.setThesisStatus("completed");
        filters.setDeadlineStatus("upcoming");

        Method addFilter = ThesisService.class.getDeclaredMethod("addFilterConditions", StringBuilder.class, List.class, FilterCriteria.class);
        addFilter.setAccessible(true);

        StringBuilder hql = new StringBuilder("FROM Thesis t WHERE 1=1");
        List<Object> params = new ArrayList<>();
        addFilter.invoke(service, hql, params, filters);

        String generated = hql.toString();
        assertTrue(generated.contains("t.studentId >="));
        assertTrue(generated.contains("t.submittedDate IS NOT NULL"));
        assertTrue(generated.contains("t.endDate >="));
        assertFalse(params.isEmpty());

        filters.setThesisStatus("in_progress");
        filters.setDeadlineStatus("overdue");
        StringBuilder hql2 = new StringBuilder("FROM Thesis t WHERE 1=1");
        List<Object> params2 = new ArrayList<>();
        addFilter.invoke(service, hql2, params2, filters);
        assertTrue(hql2.toString().contains("t.submittedDate IS NULL AND t.endDate IS NULL"));
        assertTrue(hql2.toString().contains("t.endDate <"));

        Method duplicate = ThesisService.class.getDeclaredMethod("isDuplicateConstraintViolation", Throwable.class);
        duplicate.setAccessible(true);

        assertFalse((Boolean) duplicate.invoke(service, new RuntimeException("other")));
        assertTrue((Boolean) duplicate.invoke(service, new RuntimeException("uq_thesis_duplicate_key_norm")));
        assertTrue((Boolean) duplicate.invoke(service,
            new ConstraintViolationException("dup", new SQLException("dup", "23505"), "INSERT")));

        Method mapSort = ThesisService.class.getDeclaredMethod("mapSortField", String.class);
        mapSort.setAccessible(true);
        assertEquals("t.studentId", mapSort.invoke(service, "studentId"));
        assertEquals("t.id", mapSort.invoke(service, "unknown_key"));
    }

    @Test
    void map_sort_field_covers_declared_ui_keys() throws Exception {
        ThesisService service = new ThesisService();
        Method mapSort = ThesisService.class.getDeclaredMethod("mapSortField", String.class);
        mapSort.setAccessible(true);

        String[] keys = new String[] {
            "studentId", "studentName", "name", "surname", "studentEmail", "uniEmail", "privateEmail", "phone", "postalAddress",
            "dob", "birthPlace", "degree", "fieldOfStudy", "examRegulations", "examinationRegulations", "title", "examiner", "reviewer",
            "startDate", "endDate", "submittedDate", "preferredLang", "alumniPart", "alumniParticipation", "requirementMet", "comment",
            "researchGroup", "extension1", "extension2", "firstReviewDeadline", "firstReviewReceivedDate", "defenseDate",
            "degreeCompletionDate", "certificateIssued", "certificateIssueDate", "formVersion", "isExternalThesis"
        };

        for (String key : keys) {
            String mapped = (String) mapSort.invoke(service, key);
            assertNotNull(mapped);
            assertTrue(mapped.startsWith("t."));
        }
    }
}
