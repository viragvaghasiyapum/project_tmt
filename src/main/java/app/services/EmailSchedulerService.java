package app.services;

import app.entities.Thesis;
import app.entities.Student;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;

import app.config.LogManager;
/**
 * Service for sending automated emails (deadline reminders, registration confirmations, submission confirmations)
 * Checks at configured schedule for theses requiring email notifications
 */
public class EmailSchedulerService {
    
    private static final Logger LOGGER = LogManager.getSystemLogger();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    
    private static EmailSchedulerService instance;
    private ScheduledExecutorService scheduler;
    private ConfigService configService;
    private EmailService emailService;
    private ThesisService thesisService;
    
    private EmailSchedulerService() {
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "EmailScheduler");
            thread.setDaemon(true);
            return thread;
        });
        this.configService = new ConfigService();
        this.emailService = new EmailService();
        this.thesisService = new ThesisService();
    }
    
    public static synchronized EmailSchedulerService getInstance() {
        if (instance == null) {
            instance = new EmailSchedulerService();
        }
        return instance;
    }
    
    /**
     * Start the email scheduler for all automated emails
     */
    public void startScheduler() {
        boolean emailEnabled = emailService.isEmailEnabled();
        
        if (!emailEnabled) {
            LogManager.logSystemInfo("Email notifications disabled - automated emails will not be sent");
            stopScheduler();
            return;
        }
        
        // Get scheduler settings
        String startTime = configService.getValue("scheduler", "scheduler_start_time", "09:00");
        String frequency = configService.getValue("scheduler", "scheduler_frequency", "Once");
        int intervalHours = Integer.parseInt(configService.getValue("scheduler", "scheduler_interval", "6"));
        
        // Cancel existing task if any
        stopScheduler();
        
        // Calculate how many times to schedule per day
        int timesPerDay = frequency.equals("Once") ? 1 : frequency.equals("Twice") ? 2 : 3;
        
        LogManager.logSystemInfo(String.format("Scheduling email checks %d time(s) per day starting at %s with %d hour intervals", 
            timesPerDay, startTime, intervalHours));
        
        // Schedule multiple checks if needed
        for (int i = 0; i < timesPerDay; i++) {
            final int executionNumber = i;
            long initialDelay = calculateInitialDelayWithOffset(startTime, i * intervalHours);
            long period = 24 * 60 * 60; // Repeat daily
            
            scheduler.scheduleAtFixedRate(
                () -> {
                    LogManager.logSystemInfo("Email check #" + (executionNumber + 1) + " of " + timesPerDay);
                    checkAndSendEmails();
                },
                initialDelay,
                period,
                TimeUnit.SECONDS
            );
        }
    }
    
    /**
     * Stop the scheduler
     */
    public void stopScheduler() {
        scheduler.shutdownNow();
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "EmailScheduler");
            thread.setDaemon(true);
            return thread;
        });
        LogManager.logSystemInfo("Email scheduler stopped");
    }
    
    /**
     * Restart the scheduler (useful when settings change)
     */
    public void restartScheduler() {
        stopScheduler();
        startScheduler();
    }
    
    /**
     * Calculate delay in seconds until the next scheduled time
     */
    private long calculateInitialDelay(String time) {
        return calculateInitialDelayWithOffset(time, 0);
    }
    
    /**
     * Calculate delay in seconds until the next scheduled time with hour offset
     */
    private long calculateInitialDelayWithOffset(String time, int offsetHours) {
        try {
            String[] parts = time.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            
            LocalTime scheduledTime = LocalTime.of(hour, minute).plusHours(offsetHours);
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime nextRun = now.with(scheduledTime);
            
            // If the time has passed today, schedule for tomorrow
            if (nextRun.isBefore(now)) {
                nextRun = nextRun.plusDays(1);
            }
            
            Duration duration = Duration.between(now, nextRun);
            return duration.getSeconds();
        } catch (Exception e) {
            LogManager.logSystemWarning("Invalid time format: " + time + ", using 1 hour delay");
            return 3600; // Default to 1 hour
        }
    }
    
    /**
     * Check for all pending emails and send them
     * OPTIMIZED: Uses filtered queries instead of loading all theses
     */
    private void checkAndSendEmails() {
        try {
            LogManager.logSystemInfo("Starting email check...");
            
            int deadlinesSent = 0, deadlinesFailed = 0;
            int registrationsSent = 0, registrationsFailed = 0;
            int submissionsSent = 0, submissionsFailed = 0;
            
            // Get reminder settings
            int reminderDays = Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7"));
            LocalDate checkDate = LocalDate.now().plusDays(reminderDays);
            
            // 1. Process deadline reminders - only fetch theses needing reminders
            List<Thesis> deadlineTheses = thesisService.getThesesNeedingDeadlineEmail(checkDate);
            LogManager.logSystemInfo("Found " + deadlineTheses.size() + " theses needing deadline reminders");
            for (Thesis thesis : deadlineTheses) {
                boolean success = sendDeadlineReminder(thesis);
                if (success) deadlinesSent++; else deadlinesFailed++;
            }
            
            // 2. Process registration confirmations - only fetch theses needing registration emails
            List<Thesis> registrationTheses = thesisService.getThesesNeedingRegistrationEmail();
            LogManager.logSystemInfo("Found " + registrationTheses.size() + " theses needing registration emails");
            for (Thesis thesis : registrationTheses) {
                boolean success = emailService.sendThesisRegistrationConfirmation(thesis);
                if (success) {
                    registrationsSent++;
                } else {
                    registrationsFailed++;
                }
            }
            
            // 3. Process submission confirmations - only fetch theses needing submission emails
            List<Thesis> submissionTheses = thesisService.getThesesNeedingSubmissionEmail();
            LogManager.logSystemInfo("Found " + submissionTheses.size() + " theses needing submission emails");
            for (Thesis thesis : submissionTheses) {
                boolean success = emailService.sendThesisSubmissionConfirmation(thesis);
                if (success) {
                    submissionsSent++;
                } else {
                    submissionsFailed++;
                }
            }
            
            LogManager.logSystemInfo(String.format("Email check completed. Deadlines: %d/%d, Registrations: %d/%d, Submissions: %d/%d", 
                deadlinesSent, deadlinesFailed, registrationsSent, registrationsFailed, submissionsSent, submissionsFailed));
            
            // Show desktop notifications for each category
            if (deadlinesSent > 0 || deadlinesFailed > 0) {
                DesktopNotificationService.getInstance().notifyEmailActivity(
                    deadlinesSent, deadlinesFailed, "Deadline Reminders");
            }
            if (registrationsSent > 0 || registrationsFailed > 0) {
                DesktopNotificationService.getInstance().notifyEmailActivity(
                    registrationsSent, registrationsFailed, "Registration Confirmations");
            }
            if (submissionsSent > 0 || submissionsFailed > 0) {
                DesktopNotificationService.getInstance().notifyEmailActivity(
                    submissionsSent, submissionsFailed, "Submission Confirmations");
            }
            
        } catch (Exception e) {
            LogManager.logSystemError("Error during email check", e);
        }
    }
    
    /**
     * Send deadline reminder for a specific thesis
     * @return true if sent successfully, false otherwise
     */
    private boolean sendDeadlineReminder(Thesis thesis) {
        try {
            Student student = thesis.getStudent();
            String studentEmail = student.getUniEmail();
            String studentName = student.getName() + " " + student.getSurname();
            String thesisTitle = thesis.getTitle();
            String deadline = thesis.getEndDate().format(DATE_FORMATTER);
            
            emailService.sendDeadlineReminder(studentEmail, studentName, thesisTitle, deadline);
            
            thesis.setDeadlineEmailSent(true);
            thesisService.save(thesis);
            
            LogManager.logSystemInfo(String.format("Sent deadline reminder to %s (%s) for thesis: %s", 
                studentName, studentEmail, thesisTitle));
            return true;
                
        } catch (Exception e) {
            LogManager.logSystemWarning("Failed to send deadline reminder for thesis " + thesis.getId() + ": " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Manually trigger a check for testing purposes
     */
    public void triggerManualCheck() {
        LogManager.logSystemInfo("Manual email check triggered");
        checkAndSendEmails();
    }
    
    /**
     * Get the next scheduled execution time
     */
    public String getNextExecutionTime() {
        try {
            String startTime = configService.getValue("scheduler", "scheduler_start_time", "09:00");
            String[] parts = startTime.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            
            LocalTime scheduledTime = LocalTime.of(hour, minute);
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime nextRun = now.with(scheduledTime);
            
            if (nextRun.isBefore(now)) {
                nextRun = nextRun.plusDays(1);
            }
            
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
            return nextRun.format(formatter);
        } catch (Exception e) {
            return "Not configured";
        }
    }
    
    /**
     * Get pending email counts by category
     */
    public Map<String, Integer> getPendingEmailCounts() {
        Map<String, Integer> counts = new HashMap<>();
        
        try {
            // Get reminder settings
            int reminderDays = Integer.parseInt(configService.getValue("general", "deadline_reminder_days", "7"));
            LocalDate checkDate = LocalDate.now().plusDays(reminderDays);
            
            // Count pending emails for each category
            int deadlineCount = thesisService.getThesesNeedingDeadlineEmail(checkDate).size();
            int registrationCount = thesisService.getThesesNeedingRegistrationEmail().size();
            int submissionCount = thesisService.getThesesNeedingSubmissionEmail().size();
            
            counts.put("deadline", deadlineCount);
            counts.put("registration", registrationCount);
            counts.put("submission", submissionCount);
        } catch (Exception e) {
            counts.put("deadline", 0);
            counts.put("registration", 0);
            counts.put("submission", 0);
        }
        
        return counts;
    }
    
    /**
     * Shutdown the scheduler
     */
    public void shutdown() {
        stopScheduler();
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
