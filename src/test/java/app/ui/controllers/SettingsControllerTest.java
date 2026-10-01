package app.ui.controllers;

import app.support.JavaFxTestSupport;
import app.support.DatabaseIntegrationTest;
import app.services.ConfigService;
import app.ui.InAppAlerts;
import app.utils.I18nManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import java.lang.reflect.Field;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class SettingsControllerTest extends DatabaseIntegrationTest {

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @Test
    void loadsSettingsFxml() {
        JavaFxTestSupport.runOnFxThread(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/settings.fxml"));
                loader.setResources(I18nManager.getInstance().getBundle());
                Parent root = loader.load();

                assertThat(root).isNotNull();
                Object controller = loader.getController();
                assertThat(controller).isNotNull().isInstanceOf(SettingsController.class);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private FXMLLoader loadSettings() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/settings.fxml"));
            loader.setResources(I18nManager.getInstance().getBundle());
            loader.load();
            return loader;
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    @Test
    void saveButtonTracksChangesAndRevertingThem() {
        JavaFxTestSupport.runOnFxThread(() -> {
            FXMLLoader loader = loadSettings();
            SettingsController controller = loader.getController();
            Button save = (Button) loader.getNamespace().get("save");
            CheckBox review = (CheckBox) loader.getNamespace().get("review_qr_before_import");
            boolean initial = review.isSelected();

            assertThat(save.isDisabled()).isTrue();
            review.setSelected(!initial);
            assertThat(save.isDisabled()).isFalse();
            assertThat(controller.hasUnsavedGeneralSettings()).isTrue();
            controller.reloadSettings();
            assertThat(review.isSelected()).isEqualTo(!initial);
            review.setSelected(initial);
            assertThat(save.isDisabled()).isTrue();
        });
    }

    @Test
    void trayPreferenceIsTrackedSavedAndRestoredOnDiscard() {
        JavaFxTestSupport.runOnFxThread(() -> {
            ConfigService config = new ConfigService();
            String original = config.getValue("general", "minimize_to_tray_on_close", "false");
            try {
                FXMLLoader loader = loadSettings();
                SettingsController controller = loader.getController();
                CheckBox tray = (CheckBox) loader.getNamespace().get("minimize_to_tray_on_close");
                Button save = (Button) loader.getNamespace().get("save");
                boolean initial = tray.isSelected();

                tray.setSelected(!initial);
                assertThat(controller.hasUnsavedGeneralSettings()).isTrue();
                assertThat(save.isDisabled()).isFalse();
                assertThat(controller.resolveUnsavedChanges(ButtonBar.ButtonData.NO)).isTrue();
                assertThat(tray.isSelected()).isEqualTo(initial);
                assertThat(save.isDisabled()).isTrue();

                tray.setSelected(!initial);
                assertThat(controller.resolveUnsavedChanges(ButtonBar.ButtonData.YES)).isTrue();
                assertThat(config.getBooleanSetting("minimize_to_tray_on_close", initial))
                    .isEqualTo(!initial);
                assertThat(controller.hasUnsavedGeneralSettings()).isFalse();
            } finally {
                config.setValue("general", "minimize_to_tray_on_close", original);
            }
        });
    }

    @Test
    void cancelPreservesDraftAndDiscardRestoresOnlyGeneralSettings() {
        JavaFxTestSupport.runOnFxThread(() -> {
            FXMLLoader loader = loadSettings();
            SettingsController controller = loader.getController();
            CheckBox review = (CheckBox) loader.getNamespace().get("review_qr_before_import");
            TextArea template = (TextArea) loader.getNamespace().get("thesis_reminder_template");
            boolean initial = review.isSelected();
            review.setSelected(!initial);
            template.setText("Draft template that is saved separately");

            assertThat(controller.resolveUnsavedChanges(ButtonBar.ButtonData.CANCEL_CLOSE)).isFalse();
            assertThat(review.isSelected()).isEqualTo(!initial);
            assertThat(controller.resolveUnsavedChanges(ButtonBar.ButtonData.NO)).isTrue();
            assertThat(review.isSelected()).isEqualTo(initial);
            assertThat(controller.hasUnsavedGeneralSettings()).isFalse();
            assertThat(template.getText()).isEqualTo("Draft template that is saved separately");
            assertThat(((Button) loader.getNamespace().get("save")).isDisabled()).isFalse();
        });
    }

    @Test
    void otherTabsDoNotTriggerGeneralPrompt() {
        JavaFxTestSupport.runOnFxThread(() -> {
            FXMLLoader loader = loadSettings();
            SettingsController controller = loader.getController();
            ((PasswordField) loader.getNamespace().get("new_password")).setText("temporaryPassword");
            assertThat(((Button) loader.getNamespace().get("save")).isDisabled()).isTrue();
            ((TextField) loader.getNamespace().get("backup_time")).setText("04:30");
            assertThat(controller.hasUnsavedGeneralSettings()).isFalse();
            assertThat(controller.confirmNavigationAway()).isTrue();
            assertThat(((Button) loader.getNamespace().get("save")).isDisabled()).isFalse();
        });
    }

    @Test
    void saveOnLeavingCommitsTypedReminderValueWithoutSavingOtherTabs() {
        JavaFxTestSupport.runOnFxThread(() -> {
            ConfigService config = new ConfigService();
            String original = config.getValue("general", "deadline_reminder_days", "7");
            String originalBackup = config.getValue("backup", "backup_time", "02:00");
            try {
                FXMLLoader loader = loadSettings();
                SettingsController controller = loader.getController();
                Spinner<?> days = (Spinner<?>) loader.getNamespace().get("deadline_reminder_days");
                days.getEditor().setText("19");
                ((TextField) loader.getNamespace().get("backup_time")).setText("invalid backup draft");

                assertThat(controller.resolveUnsavedChanges(ButtonBar.ButtonData.YES)).isTrue();
                assertThat(config.getIntSetting("deadline_reminder_days", 0)).isEqualTo(19);
                assertThat(controller.hasUnsavedGeneralSettings()).isFalse();
                assertThat(config.getValue("backup", "backup_time", "")).isEqualTo(originalBackup);
            } finally {
                config.setValue("general", "deadline_reminder_days", original);
            }
        });
    }

    @Test
    void invalidReminderPreventsLeavingAndKeepsDraft() {
        JavaFxTestSupport.runOnFxThread(() -> {
            FXMLLoader loader = loadSettings();
            SettingsController controller = loader.getController();
            Spinner<?> days = (Spinner<?>) loader.getNamespace().get("deadline_reminder_days");
            days.getEditor().setText("99");
            try (var alerts = mockStatic(InAppAlerts.class)) {
                assertThat(controller.resolveUnsavedChanges(ButtonBar.ButtonData.YES)).isFalse();
                assertThat(controller.hasUnsavedGeneralSettings()).isTrue();
                assertThat(days.getEditor().getText()).isEqualTo("99");
                alerts.verify(() -> InAppAlerts.error(any(), anyString(), anyString()));
            }
        });
    }

    @Test
    void saveFailurePreventsLeavingAndKeepsSaveEnabled() {
        JavaFxTestSupport.runOnFxThread(() -> {
            FXMLLoader loader = loadSettings();
            SettingsController controller = loader.getController();
            CheckBox review = (CheckBox) loader.getNamespace().get("review_qr_before_import");
            review.setSelected(!review.isSelected());
            ConfigService failingConfig = mock(ConfigService.class);
            doThrow(new IllegalStateException("Simulated save failure"))
                .when(failingConfig).saveSettingWithCategory(anyString(), anyString(), anyString());
            try (var alerts = mockStatic(InAppAlerts.class)) {
                Field field = SettingsController.class.getDeclaredField("configService");
                field.setAccessible(true);
                field.set(controller, failingConfig);
                assertThat(controller.resolveUnsavedChanges(ButtonBar.ButtonData.YES)).isFalse();
                assertThat(controller.hasUnsavedGeneralSettings()).isTrue();
                assertThat(((Button) loader.getNamespace().get("save")).isDisabled()).isFalse();
                alerts.verify(() -> InAppAlerts.error(any(), anyString(), anyString()));
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
    }
}
