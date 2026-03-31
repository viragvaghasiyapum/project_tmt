package app.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.*;

/**
 * Centralized logging manager for system and email errors
 */
public class LogManager {
    
    private static String getLogDir() {
        return System.getProperty("app.home", ".") + java.io.File.separator + "logs";
    }
    private static final String SYSTEM_LOG_FILE = "system_errors.log";
    private static final String EMAIL_LOG_FILE = "email_errors.log";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    private static Logger systemLogger;
    private static Logger emailLogger;
    
    static {
        try {
            initializeLoggers();
        } catch (IOException e) {
            Logger.getLogger(LogManager.class.getName()).log(Level.SEVERE, "Failed to initialize loggers", e);
        }
    }
    
    /**
     * Initialize system and email loggers with file handlers
     */
    private static void initializeLoggers() throws IOException {
        String logDir = getLogDir();
        // Create logs directory if it doesn't exist
        Path logDirPath = Paths.get(logDir);
        if (!Files.exists(logDirPath)) {
            Files.createDirectories(logDirPath);
        }
        
        // Initialize System Logger
        systemLogger = Logger.getLogger("SystemLogger");
        systemLogger.setUseParentHandlers(false);
        
        FileHandler systemHandler = new FileHandler(logDir + "/" + SYSTEM_LOG_FILE, true);
        systemHandler.setFormatter(new CustomFormatter());
        systemLogger.addHandler(systemHandler);
        
        // Also log to console for system errors
        ConsoleHandler systemConsoleHandler = new ConsoleHandler();
        systemConsoleHandler.setFormatter(new CustomFormatter());
        systemConsoleHandler.setLevel(Level.WARNING);
        systemLogger.addHandler(systemConsoleHandler);
        
        // Initialize Email Logger
        emailLogger = Logger.getLogger("EmailLogger");
        emailLogger.setUseParentHandlers(false);
        
        FileHandler emailHandler = new FileHandler(logDir + "/" + EMAIL_LOG_FILE, true);
        emailHandler.setFormatter(new CustomFormatter());
        emailLogger.addHandler(emailHandler);
        
        // Also log to console for email errors
        ConsoleHandler emailConsoleHandler = new ConsoleHandler();
        emailConsoleHandler.setFormatter(new CustomFormatter());
        emailConsoleHandler.setLevel(Level.WARNING);
        emailLogger.addHandler(emailConsoleHandler);
    }
    
    /**
     * Get system error logger
     */
    public static Logger getSystemLogger() {
        return systemLogger;
    }
    
    /**
     * Get email error logger
     */
    public static Logger getEmailLogger() {
        return emailLogger;
    }
    
    /**
     * Log system error
     */
    public static void logSystemError(String message) {
        systemLogger.severe(message);
    }
    
    /**
     * Log system error with exception
     */
    public static void logSystemError(String message, Throwable e) {
        systemLogger.severe(message + " - " + e.getClass().getSimpleName() + ": " + e.getMessage());
        if (e.getStackTrace().length > 0) {
            StringBuilder stackTrace = new StringBuilder();
            for (int i = 0; i < Math.min(5, e.getStackTrace().length); i++) {
                stackTrace.append("\n    at ").append(e.getStackTrace()[i]);
            }
            systemLogger.severe(stackTrace.toString());
        }
    }
    
    /**
     * Log system warning
     */
    public static void logSystemWarning(String message) {
        systemLogger.warning(message);
    }
    
    /**
     * Log system info
     */
    public static void logSystemInfo(String message) {
        systemLogger.info(message);
    }
    
    /**
     * Log email error
     */
    public static void logEmailError(String message) {
        emailLogger.severe(message);
    }
    
    /**
     * Log email error with exception
     */
    public static void logEmailError(String message, Throwable e) {
        emailLogger.severe(message + " - " + e.getClass().getSimpleName() + ": " + e.getMessage());
        if (e.getStackTrace().length > 0) {
            StringBuilder stackTrace = new StringBuilder();
            for (int i = 0; i < Math.min(5, e.getStackTrace().length); i++) {
                stackTrace.append("\n    at ").append(e.getStackTrace()[i]);
            }
            emailLogger.severe(stackTrace.toString());
        }
    }
    
    /**
     * Log email warning
     */
    public static void logEmailWarning(String message) {
        emailLogger.warning(message);
    }
    
    /**
     * Log email info
     */
    public static void logEmailInfo(String message) {
        emailLogger.info(message);
    }
    
    /**
     * Custom formatter for log messages
     */
    private static class CustomFormatter extends Formatter {
        @Override
        public String format(LogRecord record) {
            return String.format("[%s] [%s] %s%n",
                LocalDateTime.now().format(DATE_FORMATTER),
                record.getLevel(),
                record.getMessage()
            );
        }
    }
    
    /**
     * Clear system log file
     */
    public static void clearSystemLog() {
        clearLogFile(getLogDir() + "/" + SYSTEM_LOG_FILE);
    }
    
    /**
     * Clear email log file
     */
    public static void clearEmailLog() {
        clearLogFile(getLogDir() + "/" + EMAIL_LOG_FILE);
    }
    
    /**
     * Clear a specific log file
     */
    private static void clearLogFile(String logFile) {
        try {
            Path path = Paths.get(logFile);
            Files.write(path, new byte[0], StandardOpenOption.TRUNCATE_EXISTING);
            systemLogger.info("Cleared log file: " + logFile);
        } catch (IOException e) {
            systemLogger.warning("Could not clear log file " + logFile + ": " + e.getMessage());
        }
    }
    
    /**
     * Get system log file path
     */
    public static String getSystemLogPath() {
        return getLogDir() + "/" + SYSTEM_LOG_FILE;
    }
    
    public static String getEmailLogPath() {
        return getLogDir() + "/" + EMAIL_LOG_FILE;
    }
}
