package app.support;

import app.entities.Thesis;

import java.time.LocalDate;

public final class TestThesisFactory {

    private TestThesisFactory() {
    }

    public static Thesis validThesis(String studentIdSuffix) {
        Thesis thesis = new Thesis();
        thesis.setStudentId("STU" + studentIdSuffix);
        thesis.setName("Max");
        thesis.setSurname("Mustermann");
        thesis.setUniEmail("max." + studentIdSuffix + "@uni-marburg.de");
        thesis.setDob(LocalDate.of(1998, 5, 20));
        thesis.setBirthPlace("Marburg");
        thesis.setDegree("Master");
        thesis.setFieldOfStudy("Computer Science");
        thesis.setExaminationRegulations("MPO 2020");
        thesis.setExaminer("Prof. Dr. John Smith");
        thesis.setReviewer("Prof. Dr. Alice Brown");
        thesis.setTitle("An analysis of thesis management systems in universities");
        thesis.setStartDate(LocalDate.of(2024, 1, 15));
        thesis.setPreferredLang("DE");
        thesis.setRequirementMet(false);
        thesis.setAlumniParticipation(false);
        return thesis;
    }
}
