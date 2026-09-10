package app.services;

import app.entities.Thesis;
import app.support.DatabaseIntegrationTest;
import app.support.TestThesisFactory;
import app.utils.ThesisValidation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ThesisServiceIntegrationTest extends DatabaseIntegrationTest {

    private final ThesisService thesisService = new ThesisService();

    @Test
    void savesAndFindsThesisByCompositeKey() {
        Thesis thesis = TestThesisFactory.validThesis("001");
        ThesisValidation.sanitizeThesis(thesis);

        assertThat(thesisService.saveSanitizedWithResult(thesis)).isTrue();

        Thesis loaded = thesisService.findByCompositeKey(
            thesis.getStudentId(),
            thesis.getDegree(),
            thesis.getFieldOfStudy(),
            thesis.getSubmittedDate()
        );
        assertThat(loaded).isNotNull();
        assertThat(loaded.getId()).isNotNull();
        assertThat(loaded.getUniEmail()).isEqualTo("max.001@uni-marburg.de");
    }

    @Test
    void deletesThesisRecord() {
        Thesis thesis = TestThesisFactory.validThesis("002");
        ThesisValidation.sanitizeThesis(thesis);
        assertThat(thesisService.saveSanitizedWithResult(thesis)).isTrue();

        Thesis persisted = thesisService.findByCompositeKey(
            thesis.getStudentId(),
            thesis.getDegree(),
            thesis.getFieldOfStudy(),
            thesis.getSubmittedDate()
        );
        assertThat(persisted).isNotNull();

        thesisService.delete(persisted);

        assertThat(thesisService.findByCompositeKey(
            thesis.getStudentId(),
            thesis.getDegree(),
            thesis.getFieldOfStudy(),
            thesis.getSubmittedDate()
        )).isNull();
    }

    @Test
    void countsThesisRecords() {
        Thesis first = TestThesisFactory.validThesis("003");
        Thesis second = TestThesisFactory.validThesis("004");
        ThesisValidation.sanitizeThesis(first);
        ThesisValidation.sanitizeThesis(second);

        assertThat(thesisService.saveSanitizedWithResult(first)).isTrue();
        assertThat(thesisService.saveSanitizedWithResult(second)).isTrue();

        assertThat(thesisService.countAll()).isEqualTo(2);
    }
}
