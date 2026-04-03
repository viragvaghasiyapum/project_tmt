package app.ui;

import javafx.scene.control.Dialog;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.InputStream;

public final class StageIconHelper {

    private static final String APP_ICON_RESOURCE = "/icons/philipps-blue.png";
    private static Image appIcon;

    private StageIconHelper() {
    }

    public static void applyAppIcon(Stage stage) {
        if (stage == null || !stage.getIcons().isEmpty()) {
            return;
        }

        Window owner = stage.getOwner();
        if (owner instanceof Stage ownerStage && !ownerStage.getIcons().isEmpty()) {
            stage.getIcons().addAll(ownerStage.getIcons());
            return;
        }

        Image icon = getAppIcon();
        if (icon != null) {
            stage.getIcons().add(icon);
        }
    }

    public static void applyAppIcon(Dialog<?> dialog) {
        if (dialog == null || dialog.getDialogPane() == null) {
            return;
        }

        dialog.getDialogPane().sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null && newScene.getWindow() instanceof Stage stage) {
                applyAppIcon(stage);
            }
        });

        if (dialog.getDialogPane().getScene() != null && dialog.getDialogPane().getScene().getWindow() instanceof Stage stage) {
            applyAppIcon(stage);
        }
    }

    private static Image getAppIcon() {
        if (appIcon != null) {
            return appIcon;
        }

        try (InputStream is = StageIconHelper.class.getResourceAsStream(APP_ICON_RESOURCE)) {
            if (is != null) {
                appIcon = new Image(is);
            }
        } catch (Exception ignored) {
        }

        return appIcon;
    }
}