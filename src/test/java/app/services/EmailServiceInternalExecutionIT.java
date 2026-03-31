package app.services;

import app.integration.IntegrationTestBase;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class EmailServiceInternalExecutionIT extends IntegrationTestBase {

    static class SimulatedEmailService extends EmailService {
        boolean throwOnSend;
        boolean sendInvoked;

        @Override
        protected void sendMailMessage(Message message) throws MessagingException {
            sendInvoked = true;
            if (throwOnSend) {
                throw new MessagingException("simulated send failure");
            }
        }
    }

    @Test
    void send_email_internal_covers_config_validation_success_attachment_and_failure_paths() throws Exception {
        ConfigService config = new ConfigService();
        SimulatedEmailService service = new SimulatedEmailService();

        config.setValue("email_and_templates", "email_notifications", "true");
        config.setValue("email_and_templates", "smtp_server", "smtp.example.com");
        config.setValue("email_and_templates", "smtp_port", "587");
        config.setValue("email_and_templates", "use_ssl", "false");

        config.setValue("email_and_templates", "email_address", "sender@uni.de");
        config.setValue("email_and_templates", "email_password", "");
        assertFalse(service.sendEmail("target@uni.de", "sub", "body", false, null));

        config.setValue("email_and_templates", "email_password", "secret");
        assertTrue(service.sendEmail("target@uni.de", "sub", "body", false, null));
        assertTrue(service.sendInvoked);

        File attachment = File.createTempFile("mail-attach-", ".txt");
        assertTrue(service.sendEmail("target@uni.de", "sub", "<b>body</b>", true, attachment));

        service.throwOnSend = true;
        assertFalse(service.sendEmail("target@uni.de", "sub", "body", false, attachment));

        assertTrue(attachment.delete());
    }
}
