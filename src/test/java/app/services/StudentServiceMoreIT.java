package app.services;

import app.entities.Student;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class StudentServiceMoreIT extends IntegrationTestBase {

    @Test
    void getAll_findById_and_missing_lookup_paths_work() {
        StudentService service = new StudentService();

        Student s = new Student("Carl", "Edge", "carl@uni.de");
        s.setStudentId("S-EDGE-1");
        s.setDob(LocalDate.of(2000, 1, 1));
        s.setBirthPlace("Marburg");
        s.setDegree("MSc");
        s.setFieldOfStudy("CS");
        s.setExaminationRegulations("PO2024");
        service.save(s);

        Student persisted = service.findByStudentId("S-EDGE-1");
        assertNotNull(persisted);

        assertFalse(service.getAll().isEmpty());
        assertNotNull(service.findById(persisted.getId()));

        assertNull(service.findByUniEmail("missing@uni.de"));
        assertNull(service.findByStudentId("missing-id"));
        assertTrue(service.searchByKeyword("no-such-keyword").isEmpty());

        assertFalse(service.getPage(0, 10, null, "Unknown Sort", true).isEmpty());
    }
}
