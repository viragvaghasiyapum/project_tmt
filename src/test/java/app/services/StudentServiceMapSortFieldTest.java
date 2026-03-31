package app.services;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudentServiceMapSortFieldTest {

    @Test
    void mapSortField_covers_all_declared_ui_mappings() throws Exception {
        StudentService service = new StudentService();
        Method method = StudentService.class.getDeclaredMethod("mapSortField", String.class);
        method.setAccessible(true);

        assertEquals("s.id", method.invoke(service, (Object) null));
        assertEquals("s.id", method.invoke(service, ""));
        assertEquals("s.studentId", method.invoke(service, "Student ID"));
        assertEquals("s.name", method.invoke(service, "Name"));
        assertEquals("s.surname", method.invoke(service, "Surname"));
        assertEquals("s.uniEmail", method.invoke(service, "Uni Email"));
        assertEquals("s.privateEmail", method.invoke(service, "Private Email"));
        assertEquals("s.phone", method.invoke(service, "Phone"));
        assertEquals("s.dateOfBirth", method.invoke(service, "Date of Birth"));
        assertEquals("s.birthPlace", method.invoke(service, "Birth Place"));
        assertEquals("s.degree", method.invoke(service, "Degree"));
        assertEquals("s.fieldOfStudy", method.invoke(service, "Field of Study"));
        assertEquals("s.examinationRegulations", method.invoke(service, "Exam Regulations"));
        assertEquals("s.id", method.invoke(service, "unknown"));
    }
}
