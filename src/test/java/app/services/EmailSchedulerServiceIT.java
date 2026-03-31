package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EmailSchedulerServiceIT extends IntegrationTestBase {

    private Thesis preparePendingThesis(String studentId, String title) {
        StudentService studentService = new StudentService();
        ThesisService thesisService = new ThesisService();

        Student student = new Student("Scheduler", "User", studentId.toLowerCase() + "@uni.de");
        student.setStudentId(studentId);
        student.setDob(LocalDate.of(2000, 1, 1));
        student.setBirthPlace("Marburg");
        student.setDegree("MSc");
        student.setFieldOfStudy("Computer Science");
        student.setExaminationRegulations("PO2024");
        studentService.save(student);

        Student persisted = studentService.findByStudentId(studentId);
        Thesis thesis = new Thesis(persisted, "Prof S", "Dr S", title, LocalDate.now().minusDays(5));
        thesis.setEndDate(LocalDate.now().plusDays(7));
        thesis.setSubmittedDate(LocalDate.now());
        thesis.setRegistrationEmailSent(false);
        thesis.setSubmissionEmailSent(false);
        thesis.setDeadlineEmailSent(false);
        thesisService.save(thesis);

        return thesisService.findByStudentIdAndTitle(studentId, title);
    }

    @Test
    void scheduler_start_stop_manual_check_and_counts_work() {
        ConfigService config = new ConfigService();
        EmailSchedulerService scheduler = EmailSchedulerService.getInstance();

        config.setValue("email_and_templates", "email_notifications", "false");
        config.setValue("general", "notify_email_activity", "false");
        config.setValue("scheduler", "scheduler_start_time", "09:00");
        config.setValue("scheduler", "scheduler_frequency", "Once");
        config.setValue("scheduler", "scheduler_interval", "6");
        config.setValue("general", "deadline_reminder_days", "7");

        preparePendingThesis("S9001", "Email Scheduler Thesis");

        assertDoesNotThrow(scheduler::startScheduler);
        assertDoesNotThrow(scheduler::triggerManualCheck);

        Map<String, Integer> counts = scheduler.getPendingEmailCounts();
        assertNotNull(counts);
        assertTrue(counts.containsKey("deadline"));
        assertTrue(counts.containsKey("registration"));
        assertTrue(counts.containsKey("submission"));

        assertNotNull(scheduler.getNextExecutionTime());

        config.setValue("scheduler", "scheduler_start_time", "invalid-time");
        assertEquals("Not configured", scheduler.getNextExecutionTime());

        assertDoesNotThrow(scheduler::stopScheduler);
        assertDoesNotThrow(scheduler::restartScheduler);
        assertDoesNotThrow(scheduler::shutdown);
    }
}
