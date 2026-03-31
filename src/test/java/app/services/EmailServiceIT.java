package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class EmailServiceIT extends IntegrationTestBase {

    private Thesis createPersistedThesis() {
        StudentService studentService = new StudentService();
        ThesisService thesisService = new ThesisService();

        Student student = new Student("Mail", "Student", "mail.student@uni.de");
        student.setStudentId("S7001");
        student.setDob(LocalDate.of(2000, 1, 1));
        student.setBirthPlace("Marburg");
        student.setDegree("MSc");
        student.setFieldOfStudy("Computer Science");
        student.setExaminationRegulations("PO2024");
        studentService.save(student);

        Student persisted = studentService.findByStudentId("S7001");
        Thesis thesis = new Thesis(persisted, "Prof Mail", "Dr Mail", "Mail Thesis", LocalDate.now().minusDays(5));
        thesis.setEndDate(LocalDate.now().plusDays(10));
        thesis.setSubmittedDate(LocalDate.now());
        thesisService.save(thesis);

        return thesisService.findByStudentIdAndTitle("S7001", "Mail Thesis");
    }

    @Test
    void disabled_or_missing_config_paths_return_expected_results() {
        ConfigService config = new ConfigService();
        EmailService service = new EmailService();

        config.setValue("email_and_templates", "email_notifications", "false");
        assertFalse(service.isEmailEnabled());
        assertFalse(service.sendEmail("x@example.com", "sub", "body"));

        EmailService.EmailTestResult result = service.sendTestEmail();
        assertFalse(result.isSuccess());

        EmailService.EmailTestResult templateResult = service.sendTestEmailWithTemplate();
        assertFalse(templateResult.isSuccess());
    }

    @Test
    void enabled_but_incomplete_smtp_config_fails_safely() {
        ConfigService config = new ConfigService();
        EmailService service = new EmailService();

        config.setValue("email_and_templates", "email_notifications", "true");
        config.setValue("email_and_templates", "email_address", "sender@uni.de");
        config.setValue("email_and_templates", "email_password", "");

        assertTrue(service.isEmailEnabled());
        assertFalse(service.sendEmail("target@uni.de", "subject", "body"));

        // Exercise reminder/backup paths (should not throw)
        assertDoesNotThrow(() -> service.sendDeadlineReminder("target@uni.de", "Name", "Title", "01.01.2027"));
        assertDoesNotThrow(() -> service.sendDeadlineReminderDirect("target@uni.de", "Name", "Title", "01.01.2027"));
        assertDoesNotThrow(() -> service.sendBackupNotification("/tmp/backup", true));
        assertDoesNotThrow(() -> service.sendBackupNotification(null, false));
    }

    @Test
    void thesis_confirmation_methods_cover_enabled_and_direct_paths() {
        ConfigService config = new ConfigService();
        EmailService service = new EmailService();
        Thesis thesis = createPersistedThesis();

        config.setValue("email_and_templates", "email_notifications", "false");
        assertFalse(service.sendThesisRegistrationConfirmation(thesis));
        assertFalse(service.sendThesisSubmissionConfirmation(thesis));

        config.setValue("email_and_templates", "email_notifications", "true");
        config.setValue("email_and_templates", "email_address", "sender@uni.de");
        config.setValue("email_and_templates", "email_password", "");

        assertFalse(service.sendThesisRegistrationConfirmationDirect(thesis));
        assertFalse(service.sendThesisSubmissionConfirmationDirect(thesis));
    }
}
