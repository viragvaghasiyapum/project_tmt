package app.services;

import app.entities.Student;
import app.entities.Thesis;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EmailSchedulerServiceAdditionalTest {

    static class RecordingEmailService extends EmailService {
        boolean deadlineCalled;
        boolean registrationCalled;
        boolean submissionCalled;
        boolean enabled = true;

        @Override
        public boolean isEmailEnabled() {
            return enabled;
        }

        @Override
        public void sendDeadlineReminder(String studentEmail, String studentName, String thesisTitle, String deadline) {
            deadlineCalled = true;
        }

        @Override
        public boolean sendThesisRegistrationConfirmation(Thesis thesis) {
            registrationCalled = true;
            return true;
        }

        @Override
        public boolean sendThesisSubmissionConfirmation(Thesis thesis) {
            submissionCalled = true;
            return true;
        }
    }

    static class RecordingThesisService extends ThesisService {
        Thesis lastSaved;
        List<Thesis> deadlines = List.of();
        List<Thesis> registrations = List.of();
        List<Thesis> submissions = List.of();

        @Override
        public void save(Thesis thesis) {
            lastSaved = thesis;
        }

        @Override
        public List<Thesis> getThesesNeedingDeadlineEmail(LocalDate checkDate) {
            return deadlines;
        }

        @Override
        public List<Thesis> getThesesNeedingRegistrationEmail() {
            return registrations;
        }

        @Override
        public List<Thesis> getThesesNeedingSubmissionEmail() {
            return submissions;
        }
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static Thesis thesis(String id, String title) {
        Student s = new Student("Alice", "Doe", "alice@uni.de");
        s.setStudentId(id);
        Thesis t = new Thesis(s, "Prof", "Dr", title, LocalDate.now().minusDays(5));
        t.setEndDate(LocalDate.now().plusDays(3));
        return t;
    }

    @Test
    void scheduler_internal_delay_parsing_and_count_paths_work() throws Exception {
        EmailSchedulerService scheduler = EmailSchedulerService.getInstance();

        Method withOffset = EmailSchedulerService.class.getDeclaredMethod("calculateInitialDelayWithOffset", String.class, int.class);
        withOffset.setAccessible(true);
        long delay = (Long) withOffset.invoke(scheduler, "09:30", 6);
        assertTrue(delay > 0);

        Method noOffset = EmailSchedulerService.class.getDeclaredMethod("calculateInitialDelay", String.class);
        noOffset.setAccessible(true);
        long noOffsetDelay = (Long) noOffset.invoke(scheduler, "08:00");
        assertTrue(noOffsetDelay > 0);

        long fallback = (Long) withOffset.invoke(scheduler, "invalid", 0);
        assertEquals(3600, fallback);

        ConfigService config = new ConfigService();
        config.setValue("general", "deadline_reminder_days", "NaN");
        Map<String, Integer> counts = scheduler.getPendingEmailCounts();
        assertEquals(0, counts.get("deadline"));
        assertEquals(0, counts.get("registration"));
        assertEquals(0, counts.get("submission"));
    }

    @Test
    void check_and_send_emails_processes_all_categories_via_stubbed_dependencies() throws Exception {
        EmailSchedulerService scheduler = EmailSchedulerService.getInstance();
        RecordingEmailService emailService = new RecordingEmailService();
        RecordingThesisService thesisService = new RecordingThesisService();

        Thesis deadline = thesis("S1", "Deadline");
        Thesis registration = thesis("S2", "Registration");
        Thesis submission = thesis("S3", "Submission");
        submission.setSubmittedDate(LocalDate.now());

        thesisService.deadlines = List.of(deadline);
        thesisService.registrations = List.of(registration);
        thesisService.submissions = List.of(submission);

        setField(scheduler, "emailService", emailService);
        setField(scheduler, "thesisService", thesisService);

        Method checkAndSend = EmailSchedulerService.class.getDeclaredMethod("checkAndSendEmails");
        checkAndSend.setAccessible(true);
        assertDoesNotThrow(() -> checkAndSend.invoke(scheduler));

        assertTrue(emailService.deadlineCalled);
        assertTrue(emailService.registrationCalled);
        assertTrue(emailService.submissionCalled);
        assertNotNull(thesisService.lastSaved);
    }
}
