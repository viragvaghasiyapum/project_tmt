package app.services;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThesisServiceMapSortFieldTest {

    @Test
    void mapSortField_covers_all_declared_ui_mappings() throws Exception {
        ThesisService service = new ThesisService();
        Method method = ThesisService.class.getDeclaredMethod("mapSortField", String.class);
        method.setAccessible(true);

        assertEquals("t.studentId", method.invoke(service, "studentId"));
        assertEquals("t.surname", method.invoke(service, "studentName"));
        assertEquals("t.uniEmail", method.invoke(service, "studentEmail"));
        assertEquals("t.degree", method.invoke(service, "degree"));
        assertEquals("t.fieldOfStudy", method.invoke(service, "fieldOfStudy"));
        assertEquals("t.examinationRegulations", method.invoke(service, "examRegulations"));
        assertEquals("t.title", method.invoke(service, "title"));
        assertEquals("t.examiner", method.invoke(service, "examiner"));
        assertEquals("t.reviewer", method.invoke(service, "reviewer"));
        assertEquals("t.startDate", method.invoke(service, "startDate"));
        assertEquals("t.endDate", method.invoke(service, "endDate"));
        assertEquals("t.submittedDate", method.invoke(service, "submittedDate"));
        assertEquals("t.preferredLang", method.invoke(service, "preferredLang"));
        assertEquals("t.alumniParticipation", method.invoke(service, "alumniPart"));
        assertEquals("t.requirementMet", method.invoke(service, "requirementMet"));
        assertEquals("t.comment", method.invoke(service, "comment"));
        assertEquals("t.id", method.invoke(service, "unknown"));
    }
}
