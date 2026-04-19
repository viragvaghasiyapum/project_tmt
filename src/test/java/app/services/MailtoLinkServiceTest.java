package app.services;

import app.entities.Thesis;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MailtoLinkServiceTest {

    @Test
    void singleton_returns_same_instance() {
        MailtoLinkService first = MailtoLinkService.getInstance();
        MailtoLinkService second = MailtoLinkService.getInstance();

        assertSame(first, second);
    }

    @Test
    void simple_mailto_link_is_generated() {
        MailtoLinkService service = MailtoLinkService.getInstance();

        assertEquals("mailto:student@uni.de", service.getSimpleMailtoLink("student@uni.de"));
    }

    @Test
    void mailto_supported_check_is_safe_to_call() {
        MailtoLinkService service = MailtoLinkService.getInstance();

        assertDoesNotThrow(service::isMailtoSupported);
    }

    @Test
    void bulk_deadline_reminders_deduplicate_emails_and_use_expected_subject() {
        CapturingMailtoLinkService service = new CapturingMailtoLinkService();
        Thesis t1 = thesisWithEmail("a@uni.de");
        Thesis t2 = thesisWithEmail("b@uni.de");
        Thesis t3 = thesisWithEmail("a@uni.de");

        assertDoesNotThrow(() -> service.openBulkDeadlineReminders(List.of(t1, t2, t3)));
        assertNotNull(service.to);
        assertTrue(service.to.contains("a@uni.de"));
        assertTrue(service.to.contains("b@uni.de"));
        assertEquals("Thesis Deadline Reminder", service.subject);
        assertTrue(service.body.contains("upcoming thesis deadlines"));
    }

    @Test
    void bulk_deadline_reminders_with_empty_input_do_not_trigger_mailto() {
        CapturingMailtoLinkService service = new CapturingMailtoLinkService();

        assertDoesNotThrow(() -> service.openBulkDeadlineReminders(List.of()));
        assertNull(service.to);
        assertNull(service.subject);
        assertNull(service.body);
    }

    private Thesis thesisWithEmail(String email) {
        Thesis thesis = new Thesis();
        thesis.setStudentId("S1");
        thesis.setName("A");
        thesis.setSurname("B");
        thesis.setUniEmail(email);
        thesis.setExaminer("Examiner");
        thesis.setReviewer("Reviewer");
        thesis.setTitle("Title");
        thesis.setStartDate(LocalDate.now());
        thesis.setDob(LocalDate.of(2000, 1, 1));
        thesis.setBirthPlace("Marburg");
        thesis.setDegree("MSc");
        thesis.setFieldOfStudy("CS");
        thesis.setExaminationRegulations("2020");
        return thesis;
    }

    private static class CapturingMailtoLinkService extends MailtoLinkService {
        private String to;
        private String subject;
        private String body;

        @Override
        protected void openMailtoLink(String to, String subject, String body) {
            this.to = to;
            this.subject = subject;
            this.body = body;
        }
    }
}
