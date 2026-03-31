package app.services;

import app.entities.Student;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudentServiceAdditionalIT extends IntegrationTestBase {

    private Student student(String id, String name, String surname, String email) {
        Student s = new Student(name, surname, email);
        s.setStudentId(id);
        s.setDob(LocalDate.of(2000, 1, 1));
        s.setBirthPlace("Marburg");
        s.setDegree("MSc");
        s.setFieldOfStudy("Computer Science");
        s.setExaminationRegulations("PO2024");
        return s;
    }

    @Test
    void count_and_getPage_cover_keyword_and_default_sort_branches() {
        StudentService service = new StudentService();
        service.save(student("A-1", "Alpha", "One", "a1@uni.de"));
        service.save(student("B-1", "Beta", "Two", "b1@uni.de"));

        assertEquals(0, service.count("zzzz"));
        assertEquals(2, service.count("ab")); // <3 chars -> count all branch

        assertEquals(2, service.getPage(0, 10, null, null, true).size()); // default sort branch
    }
}
