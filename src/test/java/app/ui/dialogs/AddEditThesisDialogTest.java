package app.ui.dialogs;

import app.support.JavaFxTestSupport;
import app.services.DataInitializationService;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class AddEditThesisDialogTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
        new DataInitializationService().initializeDefaultData();
    }

    @Test
    void constructsAddDialogForNewThesis() {
        JavaFxTestSupport.runOnFxThread(() -> {
            AddEditThesisDialog dialog = new AddEditThesisDialog(null);

            assertThat(dialog.getTitle()).isNotBlank();
            assertThat(dialog.getDialogPane()).isNotNull();
            assertThat(dialog.getDialogPane().getButtonTypes()).isNotEmpty();
        });
    }

    @Test
    void newMasterThesisDefaultsEndDateToSixMonthsAndPreservesManualOverride() {
        JavaFxTestSupport.runOnFxThread(() -> {
            AddEditThesisDialog dialog = new AddEditThesisDialog(null);
            DatePicker startDate = field(dialog, "startDatePicker", DatePicker.class);
            DatePicker endDate = field(dialog, "endDatePicker", DatePicker.class);
            ComboBox<String> degree = field(dialog, "degreeField", ComboBox.class);

            degree.setValue("Master");
            assertThat(endDate.getValue()).isEqualTo(startDate.getValue().plusMonths(6));

            LocalDate manualEndDate = LocalDate.of(2030, 12, 15);
            endDate.setValue(manualEndDate);
            startDate.setValue(startDate.getValue().plusDays(1));

            assertThat(endDate.getValue()).isEqualTo(manualEndDate);
        });
    }

    @Test
    void newBachelorThesisDefaultsEndDateToFourMonths() {
        JavaFxTestSupport.runOnFxThread(() -> {
            AddEditThesisDialog dialog = new AddEditThesisDialog(null);
            DatePicker startDate = field(dialog, "startDatePicker", DatePicker.class);
            DatePicker endDate = field(dialog, "endDatePicker", DatePicker.class);
            ComboBox<String> degree = field(dialog, "degreeField", ComboBox.class);

            degree.setValue("Bachelor");

            assertThat(endDate.getValue()).isEqualTo(startDate.getValue().plusMonths(4));
        });
    }

    @Test
    void unsupportedDegreeLeavesEndDateForManualEntry() {
        JavaFxTestSupport.runOnFxThread(() -> {
            AddEditThesisDialog dialog = new AddEditThesisDialog(null);
            DatePicker endDate = field(dialog, "endDatePicker", DatePicker.class);
            ComboBox<String> degree = field(dialog, "degreeField", ComboBox.class);

            degree.setValue("Other");

            assertThat(endDate.getValue()).isNull();
        });
    }

    @Test
    void examinationRegulationsUseManagedDropdownValues() {
        JavaFxTestSupport.runOnFxThread(() -> {
            AddEditThesisDialog dialog = new AddEditThesisDialog(null);
            ComboBox<?> regulations = field(dialog, "examinationRegulationsField", ComboBox.class);

            assertThat(regulations.getItems())
                .extracting(Object::toString)
                .contains("Summer 2018", "Winter 2023/24", "Other");
        });
    }

    private static <T> T field(Object target, String name, Class<T> type) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(target));
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not inspect dialog field " + name, exception);
        }
    }
}
