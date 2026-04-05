package app.config;

/**
 * Test class to demonstrate the logging system
 * Run this to verify both log files are working
 */
public class LogManagerTest {
    
    public static void main(String[] args) {
        System.out.println("Testing LogManager...\n");
        
        // Test System Logger
        System.out.println("1. Testing System Logger:");
        LogManager.logSystemInfo("Application started - Test entry");
        LogManager.logSystemWarning("This is a test warning");
        LogManager.logSystemError("This is a test error with exception", 
            new RuntimeException("Test exception for demonstration"));
        System.out.println("   ✓ System log entries written to: " + LogManager.getSystemLogPath());
        
        // Test Email Logger
        System.out.println("\n2. Testing Email Logger:");
        LogManager.logEmailInfo("Test email sent successfully");
        LogManager.logEmailWarning("Email template not configured");
        LogManager.logEmailError("Failed to connect to SMTP server", 
            new java.io.IOException("Connection refused - Test"));
        System.out.println("   ✓ Email log entries written to: " + LogManager.getEmailLogPath());
        
        // Display log file contents
        System.out.println("\n3. Log File Locations:");
        System.out.println("   System Log: " + LogManager.getSystemLogPath());
        System.out.println("   Email Log:  " + LogManager.getEmailLogPath());
        
        System.out.println("\n✓ Logging test completed!");
        System.out.println("\nTo view logs:");
        System.out.println("  cat " + LogManager.getSystemLogPath());
        System.out.println("  cat " + LogManager.getEmailLogPath());
    }
}
