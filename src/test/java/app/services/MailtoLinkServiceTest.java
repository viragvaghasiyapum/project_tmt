package app.services;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MailtoLinkServiceTest {

    @Test
    void buildMailtoUri_encodesSubjectAndBody() {
        String uri = MailtoLinkService.buildMailtoUri(
            "student@uni-marburg.de",
            "Hello World",
            "Line one\nLine two"
        );

        assertThat(uri).startsWith("mailto:student%40uni-marburg.de");
        assertThat(uri).contains("subject=");
        assertThat(uri).contains("body=");
        assertThat(uri).doesNotContain(" ");
    }

    @Test
    void getSimpleMailtoLink_prefixesEmail() {
        MailtoLinkService service = MailtoLinkService.getInstance();

        assertThat(service.getSimpleMailtoLink("test@example.com"))
            .isEqualTo("mailto:test@example.com");
    }

    @Test
    void isMailtoSupported_returnsBooleanWithoutThrowing() {
        MailtoLinkService service = MailtoLinkService.getInstance();

        assertThat(service.isMailtoSupported()).isIn(true, false);
    }
}
