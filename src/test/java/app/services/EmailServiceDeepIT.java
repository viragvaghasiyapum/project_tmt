package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Method;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class EmailServiceDeepIT extends IntegrationTestBase {

    static class StubEmailService extends EmailService {
        boolean sendEmailCalled;
        boolean sendEmailInternalCalled;
        boolean sendResult = true;

        @Override
        public boolean sendEmail(String to, String subject, String body, boolean isHtml, File attachment) {
            sendEmailCalled = true;
            return sendResult;
        }

        @Override
        protected boolean sendEmailInternal(String to, String subject, String body, boolean isHtml, File attachment) {
            sendEmailInternalCalled = true;
            return sendResult;
        }
    }

    private Thesis thesis() {
        Student s = new Student("A", "B", "a@uni.de");
        s.setStudentId("S-DEEP-1");
        s.setDob(LocalDate.of(2000, 1, 1));
        s.setBirthPlace("Marburg");
        s.setDegree("MSc");
        s.setFieldOfStudy("CS");
        s.setExaminationRegulations("PO2024");

        Thesis t = new Thesis(s, "Prof X", "Dr Y", "Deep Thesis", LocalDate.of(2025, 1, 1));
        t.setEndDate(LocalDate.of(2025, 6, 1));
        t.setSubmittedDate(LocalDate.of(2025, 5, 20));
        return t;
    }

    @Test
    void no_email_address_and_template_file_paths_cover_failure_branches() {
        ConfigService config = new ConfigService();
        StubEmailService service = new StubEmailService();

        config.setValue("email_and_templates", "email_address", "");
        EmailService.EmailTestResult noAddress = service.sendTestEmail();
        assertFalse(noAddress.isSuccess());

        config.setValue("email_and_templates", "email_address", "sender@uni.de");
        config.setValue("email_and_templates", "thesis_template", "");
        EmailService.EmailTestResult noTemplate = service.sendTestEmailWithTemplate();
        assertFalse(noTemplate.isSuccess());

        config.setValue("email_and_templates", "thesis_template", "C:/missing/template.pdf");
        EmailService.EmailTestResult missingFile = service.sendTestEmailWithTemplate();
        assertFalse(missingFile.isSuccess());
    }

    @Test
    void existing_non_pdf_template_and_direct_methods_cover_internal_call_paths() throws Exception {
        ConfigService config = new ConfigService();
        StubEmailService service = new StubEmailService();

        config.setValue("email_and_templates", "email_address", "sender@uni.de");
        File txt = File.createTempFile("tmpl-", ".txt");
        config.setValue("email_and_templates", "thesis_template", txt.getAbsolutePath());

        service.sendResult = true;
        EmailService.EmailTestResult withTxtTemplate = service.sendTestEmailWithTemplate();
        assertTrue(withTxtTemplate.isSuccess());
        assertTrue(service.sendEmailCalled);

        service.sendDeadlineReminderDirect("x@uni.de", "A B", "T", "01.01.2030");
        assertTrue(service.sendEmailInternalCalled);

        Thesis thesis = thesis();

        Method replace = EmailService.class.getDeclaredMethod("replacePlaceholdersWithThesisData", String.class, Thesis.class);
        replace.setAccessible(true);
        String replaced = (String) replace.invoke(service, null, thesis);
        assertNull(replaced);

        Method fillPdfWithThesis = EmailService.class.getDeclaredMethod("fillPdfTemplateWithThesisData", File.class, Thesis.class);
        fillPdfWithThesis.setAccessible(true);
        File emptyPdf = File.createTempFile("empty-", ".pdf");
        try (PDDocument doc = new PDDocument()) {
            doc.save(emptyPdf);
        }
        File filled = (File) fillPdfWithThesis.invoke(service, emptyPdf, thesis);
        assertTrue(filled.exists());

        assertTrue(txt.delete());
        assertTrue(emptyPdf.delete());
        assertTrue(filled.delete());
    }
}
