package app.entities;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class StudentTest {

    @Test
    void getters_setters_fullName_andToString_work() {
        Student student = new Student("Alice", "Doe", "alice@uni.de");
        student.setId(3L);
        student.setStudentId("S-001");
        student.setPrivateEmail("alice@example.com");
        student.setPostalAddress("Street 1");
        student.setPhone("+49 123 456");
        student.setDob(LocalDate.of(2000, 1, 2));
        student.setBirthPlace("Berlin");
        student.setDegree("MSc");
        student.setFieldOfStudy("Informatics");
        student.setExaminationRegulations("PO2024");
        Instant now = Instant.now();
        student.setCreatedAt(now);
        student.setUpdatedAt(now);

        assertEquals(3L, student.getId());
        assertEquals("S-001", student.getStudentId());
        assertEquals("Alice", student.getName());
        assertEquals("Doe", student.getSurname());
        assertEquals("alice@uni.de", student.getUniEmail());
        assertEquals("alice@example.com", student.getPrivateEmail());
        assertEquals("Street 1", student.getPostalAddress());
        assertEquals("+49 123 456", student.getPhone());
        assertEquals(LocalDate.of(2000, 1, 2), student.getDob());
        assertEquals("Berlin", student.getBirthPlace());
        assertEquals("MSc", student.getDegree());
        assertEquals("Informatics", student.getFieldOfStudy());
        assertEquals("PO2024", student.getExaminationRegulations());
        assertEquals(now, student.getCreatedAt());
        assertEquals(now, student.getUpdatedAt());
        assertEquals("Alice Doe", student.getFullName());

        String asText = student.toString();
        assertTrue(asText.contains("Student{"));
        assertTrue(asText.contains("Alice"));
        assertTrue(asText.contains("Doe"));
    }
}
