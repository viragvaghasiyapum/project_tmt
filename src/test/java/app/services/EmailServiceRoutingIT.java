package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class EmailServiceRoutingIT extends IntegrationTestBase {

    static class RoutingEmailService extends EmailService {
        boolean internalCalled;
        boolean publicCalled;
        boolean internalResult = true;
        boolean publicResult = true;

        @Override
        public boolean sendEmail(String to, String subject, String body, boolean isHtml, java.io.File attachment) {
            publicCalled = true;
            return publicResult;
        }

        @Override
        protected boolean sendEmailInternal(String to, String subject, String body, boolean isHtml, java.io.File attachment) {
            internalCalled = true;
            return internalResult;
        }
    }

    private Thesis persistedThesis(String studentId, String title) {
        StudentService studentService = new StudentService();
        ThesisService thesisService = new ThesisService();

        Student student = new Student("Alice", "Route", studentId.toLowerCase() + "@uni.de");
        student.setStudentId(studentId);
        student.setDob(LocalDate.of(2000, 1, 1));
        student.setBirthPlace("Marburg");
        student.setDegree("MSc");
        student.setFieldOfStudy("Computer Science");
        student.setExaminationRegulations("PO2024");
        studentService.save(student);

        Student persisted = studentService.findByStudentId(studentId);
        Thesis thesis = new Thesis(persisted, "Prof A", "Dr B", title, LocalDate.now().minusDays(5));
        thesis.setEndDate(LocalDate.now().plusDays(20));
        thesis.setSubmittedDate(LocalDate.now());
        thesisService.save(thesis);
        return thesisService.findByStudentIdAndTitle(studentId, title);
    }

    @Test
    void backup_and_deadline_methods_follow_toggle_branches() {
        ConfigService config = new ConfigService();
        RoutingEmailService service = new RoutingEmailService();

        config.setValue("email_and_templates", "email_notifications", "false");
        service.sendBackupNotification("/tmp/x", true);
        assertFalse(service.publicCalled);

        config.setValue("email_and_templates", "email_notifications", "true");
        config.setValue("general", "notify_backup", "false");
        service.sendBackupNotification("/tmp/x", true);
        assertFalse(service.publicCalled);

        config.setValue("general", "notify_backup", "true");
        service.sendBackupNotification("/tmp/x", false);
        assertTrue(service.publicCalled);

        service.publicCalled = false;
        config.setValue("email_and_templates", "notify_thesis_deadline", "false");
        service.sendDeadlineReminder("a@uni.de", "A", "T", "01.01.2030");
        assertFalse(service.publicCalled);

        config.setValue("email_and_templates", "notify_thesis_deadline", "true");
        service.sendDeadlineReminder("a@uni.de", "A", "T", "01.01.2030");
        assertTrue(service.publicCalled);
    }

    @Test
    void registration_submission_and_direct_methods_cover_success_and_disabled_paths() {
        ConfigService config = new ConfigService();
        RoutingEmailService service = new RoutingEmailService();
        Thesis thesis = persistedThesis("S-ROUTE-1", "Routing Thesis");

        config.setValue("email_and_templates", "email_notifications", "false");
        assertFalse(service.sendThesisRegistrationConfirmation(thesis));
        assertFalse(service.sendThesisSubmissionConfirmation(thesis));

        config.setValue("email_and_templates", "email_notifications", "true");
        config.setValue("email_and_templates", "notify_thesis_registration", "false");
        config.setValue("email_and_templates", "notify_thesis_submission_received", "false");
        assertFalse(service.sendThesisRegistrationConfirmation(thesis));
        assertFalse(service.sendThesisSubmissionConfirmation(thesis));

        config.setValue("email_and_templates", "notify_thesis_registration", "true");
        config.setValue("email_and_templates", "notify_thesis_submission_received", "true");
        service.publicResult = true;

        assertTrue(service.sendThesisRegistrationConfirmation(thesis));
        assertTrue(service.sendThesisSubmissionConfirmation(thesis));

        service.internalResult = true;
        assertTrue(service.sendThesisRegistrationConfirmationDirect(thesis));
        assertTrue(service.sendThesisSubmissionConfirmationDirect(thesis));

        assertTrue(service.internalCalled);
        assertTrue(service.publicCalled);
    }

    @Test
    void send_test_email_and_overload_paths_cover_success_and_failure_messages() throws Exception {
        ConfigService config = new ConfigService();
        RoutingEmailService service = new RoutingEmailService();

        config.setValue("email_and_templates", "email_notifications", "true");
        config.setValue("email_and_templates", "email_address", "tester@uni.de");

        service.publicResult = true;
        EmailService.EmailTestResult ok = service.sendTestEmail();
        assertTrue(ok.isSuccess());

        service.publicResult = false;
        EmailService.EmailTestResult fail = service.sendTestEmail();
        assertFalse(fail.isSuccess());

        File tempTemplate = File.createTempFile("template-", ".txt");
        config.setValue("email_and_templates", "thesis_template", tempTemplate.getAbsolutePath());

        service.publicResult = true;
        EmailService.EmailTestResult withTemplate = service.sendTestEmailWithTemplate();
        assertTrue(withTemplate.isSuccess());

        assertTrue(tempTemplate.delete());

        config.setValue("email_and_templates", "email_notifications", "false");
        EmailService base = new EmailService();
        assertFalse(base.sendEmail("x@uni.de", "s", "b"));
        assertFalse(base.sendEmail("x@uni.de", "s", "b", true));
        assertFalse(base.sendEmail("x@uni.de", "s", "b", true, null));
    }
}
