package app.ui;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.stage.Window;

/**
 * Displays feedback inside the application so core workflows do not depend on
 * Windows desktop notifications being enabled.
 */
public final class InAppAlerts {

    private InAppAlerts() {
    }

    public static void error(Node owner, String title, String message) {
        show(Alert.AlertType.ERROR, owner, title, message);
    }

    public static void warning(Node owner, String title, String message) {
        show(Alert.AlertType.WARNING, owner, title, message);
    }

    public static void information(Node owner, String title, String message) {
        show(Alert.AlertType.INFORMATION, owner, title, message);
    }

    public static void show(Alert.AlertType type, Node owner, String title, String message) {
        Runnable display = () -> {
            Alert alert = new Alert(type);
            alert.setTitle(title == null ? "" : title);
            alert.setHeaderText(null);
            alert.setContentText(message == null ? "" : message);

            Window window = owner != null && owner.getScene() != null
                ? owner.getScene().getWindow()
                : null;
            if (window != null && window.isShowing()) {
                alert.initOwner(window);
            }

            FontSizeManager.getInstance().applyToAlert(alert);
            alert.showAndWait();
        };

        if (Platform.isFxApplicationThread()) {
            display.run();
        } else {
            Platform.runLater(display);
        }
    }
}
