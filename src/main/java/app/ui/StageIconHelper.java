package app.ui;

import javafx.scene.control.Dialog;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class StageIconHelper {

    private static final String APP_ICON_RESOURCE = "/icons/philipps-blue-installer.png";
    private static final double[] ICON_SIZES = {16, 20, 24, 32, 40, 48, 64, 96, 128, 256};
    private static List<Image> appIcons;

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

        List<Image> icons = getAppIcons();
        if (!icons.isEmpty()) {
            stage.getIcons().addAll(icons);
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

    private static List<Image> getAppIcons() {
        if (appIcons != null) {
            return appIcons;
        }

        List<Image> loadedIcons = new ArrayList<>();

        try (InputStream is = StageIconHelper.class.getResourceAsStream(APP_ICON_RESOURCE)) {
            if (is != null) {
                byte[] iconBytes = is.readAllBytes();
                for (double size : ICON_SIZES) {
                    loadedIcons.add(new Image(new ByteArrayInputStream(iconBytes), size, size, true, true));
                }
                loadedIcons.add(new Image(new ByteArrayInputStream(iconBytes)));
            }
        } catch (Exception ignored) {
        }

        appIcons = loadedIcons;
        return appIcons;
    }
}