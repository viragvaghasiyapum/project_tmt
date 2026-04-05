package app.services;

import app.entities.Thesis;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MailtoLinkServiceCoverageTest {

    private Thesis thesis() {
        Thesis t = new Thesis();
        t.setStudentId("S-MAIL-1");
        t.setName("Alice");
        t.setSurname("Mailer");
        t.setUniEmail("alice.mailer@uni.de");
        t.setDegree("MSc");
        t.setFieldOfStudy("Computer Science");
        t.setExaminationRegulations("PO2024");
        t.setExaminer("Prof X");
        t.setReviewer("Dr Y");
        t.setTitle("Mail Thesis");
        t.setDob(LocalDate.of(2000, 1, 1));
        t.setBirthPlace("Marburg");
        t.setStartDate(LocalDate.now().minusDays(7));
        t.setEndDate(LocalDate.now().plusDays(14));
        t.setSubmittedDate(LocalDate.now());
        return t;
    }

    @Test
    void singleton_support_and_simple_link_paths_work() {
        MailtoLinkService a = MailtoLinkService.getInstance();
        MailtoLinkService b = MailtoLinkService.getInstance();
        assertSame(a, b);

        assertTrue(a.getSimpleMailtoLink("abc@uni.de").startsWith("mailto:"));
        assertDoesNotThrow(a::isMailtoSupported);
    }

    @Test
    void async_email_open_methods_execute_without_throwing() {
        MailtoLinkService service = MailtoLinkService.getInstance();
        Thesis t = thesis();

        assertDoesNotThrow(() -> service.openDeadlineReminderEmail(t));
        assertDoesNotThrow(() -> service.openRegistrationConfirmationEmail(t));
        assertDoesNotThrow(() -> service.openSubmissionConfirmationEmail(t));
        assertDoesNotThrow(() -> service.openBulkDeadlineReminders(List.of(t)));
        assertDoesNotThrow(() -> service.openBulkDeadlineReminders(List.of()));

        assertDoesNotThrow(() -> Thread.sleep(200));
    }
}
