package app.services;

import app.config.HibernateUtil;
import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.hibernate.Session;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FullTextSearchServiceIT extends IntegrationTestBase {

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

    private void persistThesis(Student student, String title) {
        Thesis thesis = new Thesis(student, "Prof. Search", "Dr. Search", title, LocalDate.of(2025, 2, 1));

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            session.persist(thesis);
            session.getTransaction().commit();
        }
    }

    @Test
    void initialize_search_rebuild_and_stats_paths_work() {
        Student student = persistStudent("S9001", "Search", "Target", "search@uni.de");
        persistThesis(student, "Neural Search Thesis");

        FullTextSearchService.initializeFullTextIndexes();

        List<Long> studentIds = FullTextSearchService.searchStudentIds("Search");
        assertFalse(studentIds.isEmpty());

        List<Long> thesisIds = FullTextSearchService.searchThesisIds("Neural");
        assertFalse(thesisIds.isEmpty());

        assertTrue(FullTextSearchService.searchStudentIds("ab").isEmpty());
        assertTrue(FullTextSearchService.searchThesisIds(null).isEmpty());

        FullTextSearchService.rebuildIndexes();
        assertDoesNotThrow(FullTextSearchService::printIndexStats);
    }
}
