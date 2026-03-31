package app.services;

import app.entities.Student;
import app.entities.Thesis;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;
import app.config.LogManager;

/**
 * Automated backup scheduler service that handles:
 * - Scheduled backups (Daily, Weekly, Monthly)
 * - H2 database file backups
 * - CSV exports
 * - Backup retention management
 * - Email notifications
 */
public class BackupSchedulerService {
    
    private static final Logger LOGGER = LogManager.getSystemLogger();
    private static final String DATABASE_PATH = "./data/tmt.mv.db";
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    
    private static BackupSchedulerService instance;
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> scheduledTask;
    private ConfigService configService;
    private CsvImportExportService csvService;
    private EmailService emailService;
    
    BackupSchedulerService() {
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "BackupScheduler");
            thread.setDaemon(true);
            return thread;
        });
        this.configService = new ConfigService();
        this.csvService = new CsvImportExportService();
        this.emailService = new EmailService();
    }
    
    public static synchronized BackupSchedulerService getInstance() {
        if (instance == null) {
            instance = new BackupSchedulerService();
        }
        return instance;
    }
    
    /**
     * Start the backup scheduler based on current settings
     */
    public void startScheduler() {
        boolean autoBackupEnabled = configService.getBooleanSetting("auto_backup", false);
        
        if (!autoBackupEnabled) {
            LogManager.logSystemInfo("Auto-backup is disabled");
            stopScheduler();
            return;
        }
        
        String frequency = configService.getSetting("backup_frequency", "Daily");
        String time = configService.getSetting("backup_time", "02:00");
        
        // Cancel existing task if any
        stopScheduler();
        
        // Calculate delay until next backup time
        long initialDelay = calculateInitialDelay(frequency, time);
        long period = calculatePeriod(frequency);
        
        LogManager.logSystemInfo(String.format("Scheduling %s backups at %s (initial delay: %d minutes)", 
            frequency, time, initialDelay / 60));
        
        // Schedule the backup task
        scheduledTask = scheduler.scheduleAtFixedRate(
            this::performScheduledBackup,
            initialDelay,
            period,
            TimeUnit.SECONDS
        );
    }
    
    /**
     * Stop the backup scheduler
     */
    public void stopScheduler() {
        if (scheduledTask != null && !scheduledTask.isCancelled()) {
            scheduledTask.cancel(false);
            LogManager.logSystemInfo("Backup scheduler stopped");
        }
    }
    
    /**
     * Restart the scheduler (useful when settings change)
     */
    public void restartScheduler() {
        LogManager.logSystemInfo("Restarting backup scheduler");
        stopScheduler();
        startScheduler();
    }
    
    /**
     * Perform a backup manually (on-demand)
     */
    public BackupResult performManualBackup() {
        LogManager.logSystemInfo("Performing manual backup");
        return performBackup();
    }
    
    /**
     * Scheduled backup execution
     */
    private void performScheduledBackup() {
        try {
            LogManager.logSystemInfo("Starting scheduled backup");
            BackupResult result = performBackup();
            
            if (result.isSuccess()) {
                LogManager.logSystemInfo("Scheduled backup completed successfully: " + result.getBackupPath());
            } else {
                LogManager.logSystemError("Scheduled backup failed: " + result.getErrorMessage());
            }
        } catch (Exception e) {
            LogManager.logSystemError("Scheduled backup error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Core backup logic
     */
    private BackupResult performBackup() {
        String backupLocation = configService.getValue("backup", "backup_location", "./backups");
        
        if (backupLocation == null || backupLocation.trim().isEmpty()) {
            return new BackupResult(false, null, "Backup location not configured");
        }
        
        try {
            // Create backup directory if it doesn't exist
            Path backupDir = Paths.get(backupLocation);
            Files.createDirectories(backupDir);
            
            String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMATTER);
            
            // 1. Backup H2 database file
            String dbBackupPath = backupDatabaseFile(backupDir, timestamp);
            
            // 2. Export CSV
            String csvBackupPath = exportCsvBackup(backupDir, timestamp);
            
            // 3. Clean old backups based on retention policy
            cleanOldBackups(backupDir);
            
            String backupInfo = String.format("Database: %s, CSV: %s", dbBackupPath, csvBackupPath);
            
            // Send email notification if enabled
            emailService.sendBackupNotification(backupInfo, true);
            
            // Send desktop notification
            DesktopNotificationService.getInstance().notifyBackup("successful", 
                "Backup completed successfully\n" + backupInfo);
            
            return new BackupResult(true, backupInfo, null);
            
        } catch (Exception e) {
            LogManager.logSystemError("Backup failed", e);
            
            // Send failure notification
            emailService.sendBackupNotification(null, false);
            
            // Send desktop notification
            DesktopNotificationService.getInstance().notifyBackup("failed", 
                "Backup failed: " + e.getMessage());
            
            return new BackupResult(false, null, e.getMessage());
        }
    }
    
    /**
     * Backup the H2 database file
     */
    private String backupDatabaseFile(Path backupDir, String timestamp) throws IOException {
        Path sourceDb = Paths.get(getDatabasePath());
        
        if (!Files.exists(sourceDb)) {
            LogManager.logSystemWarning("Database file not found at: " + DATABASE_PATH);
            return "Database file not found";
        }
        
        String backupFileName = "tmt_db_" + timestamp + ".mv.db";
        Path targetDb = backupDir.resolve(backupFileName);
        
        Files.copy(sourceDb, targetDb, StandardCopyOption.REPLACE_EXISTING);
        LogManager.logSystemInfo("Database backed up to: " + targetDb);
        
        return targetDb.toString();
    }

    protected String getDatabasePath() {
        return DATABASE_PATH;
    }
    
    /**
     * Export CSV backup
     */
    private String exportCsvBackup(Path backupDir, String timestamp) throws IOException {
        String csvFileName = "tmt_export_" + timestamp + ".csv";
        Path csvFile = backupDir.resolve(csvFileName);
        
        csvService.exportCombinedToCSV(csvFile.toFile());
        LogManager.logSystemInfo("CSV exported to: " + csvFile);
        
        return csvFile.toString();
    }
    
    /**
     * Clean old backups based on retention policy
     */
    private void cleanOldBackups(Path backupDir) {
        int retentionDays = Integer.parseInt(configService.getValue("backup", "backup_retention", "30"));
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(retentionDays);
        
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(backupDir, "tmt_*")) {
            for (Path file : stream) {
                try {
                    // Get file creation time
                    BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
                    LocalDateTime fileTime = LocalDateTime.ofInstant(
                        attrs.creationTime().toInstant(), 
                        ZoneId.systemDefault()
                    );
                    
                    if (fileTime.isBefore(cutoffDate)) {
                        Files.delete(file);
                        LogManager.logSystemInfo("Deleted old backup: " + file.getFileName());
                    }
                } catch (Exception e) {
                    LogManager.logSystemWarning("Could not process backup file " + file + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            LogManager.logSystemWarning("Could not clean old backups: " + e.getMessage());
        }
    }
    
    /**
     * Calculate initial delay in seconds until next backup time
     */
    private long calculateInitialDelay(String frequency, String timeStr) {
        LocalTime targetTime = parseTime(timeStr);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextRun;
        
        switch (frequency) {
            case "Daily":
                nextRun = now.with(targetTime);
                if (nextRun.isBefore(now) || nextRun.isEqual(now)) {
                    nextRun = nextRun.plusDays(1);
                }
                break;
                
            case "Weekly":
                nextRun = now.with(DayOfWeek.MONDAY).with(targetTime);
                if (nextRun.isBefore(now) || nextRun.isEqual(now)) {
                    nextRun = nextRun.plusWeeks(1);
                }
                break;
                
            case "Monthly":
                nextRun = now.withDayOfMonth(1).with(targetTime);
                if (nextRun.isBefore(now) || nextRun.isEqual(now)) {
                    nextRun = nextRun.plusMonths(1);
                }
                break;
                
            default:
                nextRun = now.with(targetTime).plusDays(1);
        }
        
        return Duration.between(now, nextRun).getSeconds();
    }
    
    /**
     * Calculate period in seconds between backups
     */
    private long calculatePeriod(String frequency) {
        switch (frequency) {
            case "Daily":
                return 24 * 60 * 60; // 1 day
            case "Weekly":
                return 7 * 24 * 60 * 60; // 7 days
            case "Monthly":
                return 30 * 24 * 60 * 60; // 30 days (approximation)
            default:
                return 24 * 60 * 60; // Default to daily
        }
    }
    
    /**
     * Parse time string (HH:mm format)
     */
    private LocalTime parseTime(String timeStr) {
        try {
            String[] parts = timeStr.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            return LocalTime.of(hour, minute);
        } catch (Exception e) {
            LogManager.logSystemWarning("Invalid time format: " + timeStr + ", using 02:00");
            return LocalTime.of(2, 0);
        }
    }
    
    /**
     * Shutdown the scheduler gracefully
     */
    public void shutdown() {
        LogManager.logSystemInfo("Shutting down backup scheduler");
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
    
    /**
     * Result of a backup operation
     */
    public static class BackupResult {
        private final boolean success;
        private final String backupPath;
        private final String errorMessage;
        
        public BackupResult(boolean success, String backupPath, String errorMessage) {
            this.success = success;
            this.backupPath = backupPath;
            this.errorMessage = errorMessage;
        }
        
        public boolean isSuccess() {
            return success;
        }
        
        public String getBackupPath() {
            return backupPath;
        }
        
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
