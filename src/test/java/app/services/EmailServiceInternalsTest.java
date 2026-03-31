package app.services;

import app.entities.Student;
import app.entities.Thesis;
import app.integration.IntegrationTestBase;
import jakarta.mail.Session;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.interactive.form.PDAcroForm;
import org.apache.pdfbox.pdmodel.interactive.form.PDTextField;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class EmailServiceInternalsTest extends IntegrationTestBase {

    @Test
    void placeholder_replacement_and_pdf_helpers_cover_internal_paths() throws Exception {
        EmailService service = new EmailService();

        Method replaceTestData = EmailService.class.getDeclaredMethod("replacePlaceholders", String.class);
        replaceTestData.setAccessible(true);
        String testText = (String) replaceTestData.invoke(service, "{student_id}:{thesis_title}:{examiner}");
        assertTrue(testText.contains("3455657"));
        assertTrue(testText.contains("Sample Thesis Title"));
        assertTrue(testText.contains("Dr. Test Examiner"));

        Student student = new Student("Alice", "Doe", "alice@uni.de");
        student.setStudentId("S-9001");
        student.setDegree("MSc");
        student.setFieldOfStudy("Computer Science");
        student.setBirthPlace("Marburg");
        student.setPrivateEmail("alice@example.com");
        student.setPhone("+49123");
        student.setPostalAddress("Street 1");
        student.setDob(LocalDate.of(2000, 1, 1));

        Thesis thesis = new Thesis(student, "Prof X", "Dr Y", "AI Thesis", LocalDate.of(2025, 1, 1));
        thesis.setEndDate(LocalDate.of(2025, 6, 1));
        thesis.setSubmittedDate(LocalDate.of(2025, 5, 20));

        Method replaceThesisData = EmailService.class.getDeclaredMethod("replacePlaceholdersWithThesisData", String.class, Thesis.class);
        replaceThesisData.setAccessible(true);
        String replaced = (String) replaceThesisData.invoke(service, "{student_id} {student_name} {thesis_title} {start_date}", thesis);
        assertTrue(replaced.contains("S-9001"));
        assertTrue(replaced.contains("Alice Doe"));
        assertTrue(replaced.contains("AI Thesis"));
        assertTrue(replaced.contains("01.01.2025"));

        try (PDDocument doc = new PDDocument()) {
            PDAcroForm form = new PDAcroForm(doc);
            doc.getDocumentCatalog().setAcroForm(form);

            Method fillField = EmailService.class.getDeclaredMethod("fillField", PDAcroForm.class, String.class, String.class);
            fillField.setAccessible(true);
            fillField.invoke(service, form, "missing_field", "x");
        }

        File template = File.createTempFile("email-template-", ".pdf");
        try (PDDocument doc = new PDDocument()) {
            doc.save(template);
        }

        Method fillTemplate = EmailService.class.getDeclaredMethod("fillPdfTemplate", File.class);
        fillTemplate.setAccessible(true);
        File filled = (File) fillTemplate.invoke(service, template);
        assertTrue(filled.exists());

        try (PDDocument loaded = Loader.loadPDF(filled)) {
            assertNotNull(loaded);
        }

        assertTrue(template.delete());
        assertTrue(filled.delete());
    }

    @Test
    void test_email_with_template_handles_empty_and_missing_template_paths() {
        ConfigService config = new ConfigService();
        EmailService service = new EmailService();

        config.setValue("email_and_templates", "email_address", "sender@uni.de");

        config.setValue("email_and_templates", "thesis_template", "");
        EmailService.EmailTestResult emptyResult = service.sendTestEmailWithTemplate();
        assertFalse(emptyResult.isSuccess());
        assertTrue(emptyResult.getMessage().contains("not configured"));

        config.setValue("email_and_templates", "thesis_template", "C:/does/not/exist/template.pdf");
        EmailService.EmailTestResult missingResult = service.sendTestEmailWithTemplate();
        assertFalse(missingResult.isSuccess());
        assertTrue(missingResult.getMessage().contains("not found"));
    }

    @Test
    void send_mail_message_default_and_pdf_acroform_paths_are_executed() throws Exception {
        EmailService service = new EmailService();

        Session session = Session.getInstance(new Properties());
        var msg = new jakarta.mail.internet.MimeMessage(session);
        assertThrows(Exception.class, () -> service.sendMailMessage(msg));

        File template = File.createTempFile("email-acro-", ".pdf");
        try (PDDocument doc = new PDDocument()) {
            PDAcroForm form = new PDAcroForm(doc);
            PDResources resources = new PDResources();
            resources.put(COSName.getPDFName("Helv"), new PDType1Font(Standard14Fonts.FontName.HELVETICA));
            form.setDefaultResources(resources);
            form.setDefaultAppearance("/Helv 10 Tf 0 g");

            PDTextField field = new PDTextField(form);
            field.setPartialName("f1");
            form.getFields().add(field);

            doc.getDocumentCatalog().setAcroForm(form);
            doc.save(template);
        }

        Method fillTemplate = EmailService.class.getDeclaredMethod("fillPdfTemplate", File.class);
        fillTemplate.setAccessible(true);
        File filledA = (File) fillTemplate.invoke(service, template);
        assertTrue(filledA.exists());

        Student student = new Student("A", "B", "a@uni.de");
        student.setStudentId("S1");
        Thesis thesis = new Thesis(student, "Prof", "Dr", "Title", LocalDate.of(2025, 1, 1));
        thesis.setEndDate(LocalDate.of(2025, 6, 1));
        Method fillWithData = EmailService.class.getDeclaredMethod("fillPdfTemplateWithThesisData", File.class, Thesis.class);
        fillWithData.setAccessible(true);
        File filledB = (File) fillWithData.invoke(service, template, thesis);
        assertTrue(filledB.exists());

        assertTrue(template.delete());
        assertTrue(filledA.delete());
        assertTrue(filledB.delete());
    }
}
