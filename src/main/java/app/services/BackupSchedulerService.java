package app.services;

import java.io.*;
import app.config.LogManager;
import app.utils.I18nManager;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.*;
import java.util.Locale;

/**
 * Automated backup scheduler service that handles:
 * - Scheduled backups (Daily, Weekly, Monthly)
 * - H2 database file backups
 * - CSV exports
 * - Backup retention management
 * - Email notifications
 */
public class BackupSchedulerService {
    
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    
    private static BackupSchedulerService instance;
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> scheduledTask;
    private ConfigService configService;
    private CsvImportExportService csvService;
    private I18nManager i18n;
    
    private BackupSchedulerService() {
        this.scheduler = createScheduler();
        this.configService = new ConfigService();
        this.csvService = new CsvImportExportService();
        this.i18n = I18nManager.getInstance();
    }

    private ScheduledExecutorService createScheduler() {
        return Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "BackupScheduler");
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * Re-create the executor if it was never started or has been shut down,
     * so the scheduler can be restarted after a previous {@link #shutdown()}.
     */
    private synchronized void ensureSchedulerRunning() {
        if (scheduler == null || scheduler.isShutdown()) {
            scheduler = createScheduler();
        }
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
        // Recreate the executor if a previous shutdown() terminated it,
        // otherwise scheduleAtFixedRate() would throw RejectedExecutionException.
        ensureSchedulerRunning();

        boolean autoBackupEnabled = configService.getBooleanSetting("auto_backup", false);
        
        if (!autoBackupEnabled) {
            LogManager.logSystemInfo("Auto-backup is disabled");
            stopScheduler();
            return;
        }

        String backupLocation = configService.getSetting("backup_location", "");
        if (backupLocation == null || backupLocation.trim().isEmpty()) {
            LogManager.logSystemWarning("Auto-backup is enabled but backup location is empty. Scheduler will not start.");
            stopScheduler();
            return;
        }
        
        String frequency = normalizeFrequencyCode(configService.getSetting("backup_frequency", "DAILY"));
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
        }
    }
    
    /**
     * Core backup logic
     */
    private BackupResult performBackup() {
        String backupLocation = configService.getValue("backup", "backup_location", "");
        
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
            
            // Send desktop notification
            DesktopNotificationService.getInstance().notifyBackup("successful", 
                i18n.getString("notification.backup.success", backupInfo));
            
            return new BackupResult(true, backupInfo, null);
            
        } catch (Exception e) {
            LogManager.logSystemError("Backup failed", e);
            
            // Send desktop notification
            DesktopNotificationService.getInstance().notifyBackup("failed", 
                i18n.getString("notification.backup.failed", e.getMessage()));
            
            return new BackupResult(false, null, e.getMessage());
        }
    }
    
    /**
     * Backup the H2 database file using H2's BACKUP TO command
     * This ensures a consistent backup without blocking database operations
     */
    private String backupDatabaseFile(Path backupDir, String timestamp) throws IOException {
        String backupFileName = "tmt_db_" + timestamp + ".zip";
        Path targetBackup = backupDir.resolve(backupFileName);
        
        try (org.hibernate.Session session = app.config.HibernateUtil.getSessionFactory().openSession()) {
            // Use H2's BACKUP TO command for consistent online backup
            // This creates a consistent snapshot without locking the database
            String backupPath = targetBackup.toString().replace("\\", "/");
            String sql = "BACKUP TO '" + backupPath + "'";
            
            session.doWork(connection -> {
                try (java.sql.Statement stmt = connection.createStatement()) {
                    stmt.execute(sql);
                }
            });
            
            LogManager.logSystemInfo("Database backed up to: " + targetBackup);
            return targetBackup.toString();
            
        } catch (Exception e) {
            LogManager.logSystemError("Database backup failed", e);
            throw new IOException("Failed to backup database: " + e.getMessage(), e);
        }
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
                    // Prefer last-modified time for retention checks (more reliable across filesystems).
                    // Fall back to creation time when last-modified metadata is unavailable.
                    BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
                    FileTime referenceTime = attrs.lastModifiedTime();
                    if (referenceTime == null || referenceTime.toMillis() <= 0) {
                        referenceTime = attrs.creationTime();
                    }

                    if (referenceTime == null || referenceTime.toMillis() <= 0) {
                        LogManager.logSystemWarning("Could not determine timestamp for backup file " + file.getFileName() + "; skipping retention check.");
                        continue;
                    }

                    LocalDateTime fileTime = LocalDateTime.ofInstant(
                        referenceTime.toInstant(), 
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
        String frequencyCode = normalizeFrequencyCode(frequency);
        
        switch (frequencyCode) {
            case "DAILY":
                nextRun = now.with(targetTime);
                if (nextRun.isBefore(now) || nextRun.isEqual(now)) {
                    nextRun = nextRun.plusDays(1);
                }
                break;
                
            case "WEEKLY":
                nextRun = now.with(DayOfWeek.MONDAY).with(targetTime);
                if (nextRun.isBefore(now) || nextRun.isEqual(now)) {
                    nextRun = nextRun.plusWeeks(1);
                }
                break;
                
            case "MONTHLY":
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
        String frequencyCode = normalizeFrequencyCode(frequency);
        switch (frequencyCode) {
            case "DAILY":
                return 24 * 60 * 60; // 1 day
            case "WEEKLY":
                return 7 * 24 * 60 * 60; // 7 days
            case "MONTHLY":
                return 30 * 24 * 60 * 60; // 30 days (approximation)
            default:
                return 24 * 60 * 60; // Default to daily
        }
    }

    private String normalizeFrequencyCode(String value) {
        if (value == null) {
            return "DAILY";
        }

        String upper = value.trim().toUpperCase(Locale.ROOT);
        if (upper.equals("DAILY") || upper.equals("WEEKLY") || upper.equals("MONTHLY")) {
            return upper;
        }

        return "DAILY";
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
