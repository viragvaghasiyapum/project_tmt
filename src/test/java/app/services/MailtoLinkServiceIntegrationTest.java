package app.services;

import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThatCode;

class MailtoLinkServiceIntegrationTest extends DatabaseIntegrationTest {

    private Thesis thesis;

    @BeforeEach
    void seedThesis() {
        thesis = TestThesisFactory.validThesis("MAIL01");
        thesis.setEndDate(LocalDate.now().plusWeeks(2));
        thesis.setSubmittedDate(LocalDate.now().minusDays(3));
        ThesisValidation.sanitizeThesis(thesis);
        new ThesisService().saveSanitizedWithResult(thesis);
        thesis = new ThesisService().findByCompositeKey(
            thesis.getStudentId(), thesis.getDegree(), thesis.getFieldOfStudy(), thesis.getSubmittedDate());
    }

    @Test
    void openDeadlineReminderEmail_doesNotThrow() throws Exception {
        MailtoLinkService service = MailtoLinkService.getInstance();
        assertThatCode(() -> {
            service.openDeadlineReminderEmail(thesis);
            TimeUnit.MILLISECONDS.sleep(300);
        }).doesNotThrowAnyException();
    }

    @Test
    void openRegistrationConfirmationEmail_doesNotThrow() throws Exception {
        MailtoLinkService service = MailtoLinkService.getInstance();
        assertThatCode(() -> {
            service.openRegistrationConfirmationEmail(thesis);
            TimeUnit.MILLISECONDS.sleep(300);
        }).doesNotThrowAnyException();
    }

    @Test
    void openSubmissionConfirmationEmail_doesNotThrow() throws Exception {
        MailtoLinkService service = MailtoLinkService.getInstance();
        assertThatCode(() -> {
            service.openSubmissionConfirmationEmail(thesis);
            TimeUnit.MILLISECONDS.sleep(300);
        }).doesNotThrowAnyException();
    }

    @Test
    void openBulkDeadlineReminders_handlesEmptyAndNonEmpty() throws Exception {
        MailtoLinkService service = MailtoLinkService.getInstance();
        assertThatCode(() -> service.openBulkDeadlineReminders(List.of())).doesNotThrowAnyException();
        assertThatCode(() -> {
            service.openBulkDeadlineReminders(List.of(thesis));
            TimeUnit.MILLISECONDS.sleep(300);
        }).doesNotThrowAnyException();
    }
}
