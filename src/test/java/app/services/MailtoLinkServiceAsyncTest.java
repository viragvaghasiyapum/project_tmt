package app.services;

import app.entities.Thesis;
import app.ui.JavaFxTestSupport;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MailtoLinkServiceAsyncTest extends JavaFxTestSupport {

    @Test
    void deadline_registration_and_submission_email_builders_invoke_mailto() throws Exception {
        CapturingMailto service = new CapturingMailto();
        Thesis thesis = sampleThesis();

        service.openDeadlineReminderEmail(thesis);
        assertTrue(service.awaitCall());
        assertNotNull(service.lastTo);
        assertTrue(service.lastSubject.contains("Deadline"));

        service.resetLatch();
        service.openRegistrationConfirmationEmail(thesis);
        assertTrue(service.awaitCall());
        assertTrue(service.lastSubject.contains("Registration Confirmed"));

        service.resetLatch();
        service.openSubmissionConfirmationEmail(thesis);
        assertTrue(service.awaitCall());
        assertTrue(service.lastSubject.contains("Submission Received"));
    }

    private Thesis sampleThesis() {
        Thesis thesis = new Thesis();
        thesis.setStudentId("S1");
        thesis.setName("Alice");
        thesis.setSurname("Meyer");
        thesis.setUniEmail("alice@uni.de");
        thesis.setDob(LocalDate.of(2000, 1, 1));
        thesis.setBirthPlace("Marburg");
        thesis.setDegree("MSc");
        thesis.setFieldOfStudy("CS");
        thesis.setExaminationRegulations("2020");
        thesis.setExaminer("Prof A");
        thesis.setReviewer("Dr B");
        thesis.setTitle("Thesis X");
        thesis.setStartDate(LocalDate.now().minusDays(5));
        thesis.setEndDate(LocalDate.now().plusDays(10));
        thesis.setSubmittedDate(LocalDate.now());
        return thesis;
    }

    private static class CapturingMailto extends MailtoLinkService {
        private volatile String lastTo;
        private volatile String lastSubject;
        private volatile String lastBody;
        private CountDownLatch latch = new CountDownLatch(1);

        @Override
        protected void openMailtoLink(String to, String subject, String body) {
            this.lastTo = to;
            this.lastSubject = subject;
            this.lastBody = body;
            latch.countDown();
        }

        void resetLatch() {
            latch = new CountDownLatch(1);
        }

        boolean awaitCall() throws InterruptedException {
            return latch.await(3, TimeUnit.SECONDS);
        }
    }

    @Test
    void open_mailto_link_executes_for_platform_paths() {
        MailtoLinkService service = new MailtoLinkService();
        String oldOs = System.getProperty("os.name");
        try {
            System.setProperty("os.name", "Windows 11");
            assertDoesNotThrow(() -> service.openMailtoLink("a@b.com", "Sub j", "Body text"));
        } finally {
            if (oldOs != null) {
                System.setProperty("os.name", oldOs);
            }
        }
    }

    @Test
    void async_mail_builders_handle_open_mailto_failures() throws Exception {
        FailingMailto service = new FailingMailto();
        Thesis thesis = sampleThesis();

        service.openDeadlineReminderEmail(thesis);
        assertTrue(service.awaitCall());

        service.resetLatch();
        service.openRegistrationConfirmationEmail(thesis);
        assertTrue(service.awaitCall());

        service.resetLatch();
        service.openSubmissionConfirmationEmail(thesis);
        assertTrue(service.awaitCall());
    }

    private static class FailingMailto extends MailtoLinkService {
        private CountDownLatch latch = new CountDownLatch(1);

        @Override
        protected void openMailtoLink(String to, String subject, String body) {
            latch.countDown();
            throw new RuntimeException("fail");
        }

        void resetLatch() {
            latch = new CountDownLatch(1);
        }

        boolean awaitCall() throws InterruptedException {
            return latch.await(3, TimeUnit.SECONDS);
        }
    }
}
