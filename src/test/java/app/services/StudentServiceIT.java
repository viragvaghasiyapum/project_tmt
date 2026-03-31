package app.services;

import app.entities.Student;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StudentServiceIT extends IntegrationTestBase {

    private Student buildStudent(String studentId, String name, String surname, String uniEmail) {
        Student student = new Student(name, surname, uniEmail);
        student.setStudentId(studentId);
        student.setDob(LocalDate.of(2000, 1, 1));
        student.setBirthPlace("Marburg");
        student.setDegree("MSc");
        student.setFieldOfStudy("Computer Science");
        student.setExaminationRegulations("PO2024");
        return student;
    }

    @Test
    void save_find_search_count_page_and_delete_work() {
        StudentService service = new StudentService();

        Student alice = buildStudent("S1001", "Alice", "Anderson", "alice@uni.de");
        Student bob = buildStudent("S1002", "Bob", "Zimmer", "bob@uni.de");

        service.save(alice);
        service.save(bob);

        Student foundById = service.findByStudentId("S1001");
        assertNotNull(foundById);
        assertEquals("Alice", foundById.getName());

        Student foundByEmail = service.findByUniEmail("bob@uni.de");
        assertNotNull(foundByEmail);
        assertEquals("S1002", foundByEmail.getStudentId());

        List<Student> searchResults = service.searchByKeyword("alice");
        assertEquals(1, searchResults.size());

        assertEquals(2, service.count(null));

        List<Student> page = service.getPage(0, 10, null, "Surname", true);
        assertEquals(2, page.size());
        assertEquals("Anderson", page.getFirst().getSurname());

        service.delete(foundById);
        assertEquals(1, service.count(null));
    }
}
