package app.ui;

import app.config.LogManager;
import app.utils.I18nManager;
import java.awt.AWTException;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import javafx.application.Platform;
import javafx.stage.Stage;

/** Keeps the application reachable when its main window is hidden. */
public final class SystemTrayService {
    private static final SystemTrayService INSTANCE = new SystemTrayService();
    private static final String ICON_RESOURCE = "/icons/philipps-blue-installer.png";

    private TrayIcon trayIcon;
    private Stage hiddenStage;

    private SystemTrayService() {
    }

    public static SystemTrayService getInstance() {
        return INSTANCE;
    }

    /** Returns false without hiding the window if this desktop has no usable tray. */
    public boolean hide(Stage stage, Runnable quitAction) {
        if (!SystemTray.isSupported()) {
            return false;
        }
        if (trayIcon != null) {
            stage.hide();
            return true;
        }

        try {
            BufferedImage icon;
            try (var input = SystemTrayService.class.getResourceAsStream(ICON_RESOURCE)) {
                if (input == null || (icon = ImageIO.read(input)) == null) {
                    throw new IOException("Tray icon resource is unavailable");
                }
            }

            I18nManager i18n = I18nManager.getInstance();
            PopupMenu menu = new PopupMenu();
            MenuItem open = new MenuItem(i18n.getString("tray.open"));
            MenuItem quit = new MenuItem(i18n.getString("tray.quit"));
            open.addActionListener(event -> Platform.runLater(this::restore));
            quit.addActionListener(event -> Platform.runLater(() -> {
                restore();
                quitAction.run();
            }));
            menu.add(open);
            menu.add(quit);

            TrayIcon newIcon = new TrayIcon(icon, "TMT", menu);
            newIcon.setImageAutoSize(true);
            newIcon.addActionListener(event -> Platform.runLater(this::restore));
            SystemTray.getSystemTray().add(newIcon);
            trayIcon = newIcon;
            hiddenStage = stage;
            Platform.setImplicitExit(false);
            stage.hide();
            return true;
        } catch (AWTException | IOException | RuntimeException exception) {
            LogManager.logSystemWarning("Could not minimize to the system tray: " + exception.getMessage());
            dispose();
            Platform.setImplicitExit(true);
            if (!stage.isShowing()) {
                stage.show();
            }
            return false;
        }
    }

    public void restore() {
        Stage stage = hiddenStage;
        if (stage == null) {
            return;
        }
        dispose();
        stage.show();
        Platform.setImplicitExit(true);
        stage.toFront();
        stage.requestFocus();
    }

    public void dispose() {
        if (trayIcon != null) {
            SystemTray.getSystemTray().remove(trayIcon);
            trayIcon = null;
        }
        hiddenStage = null;
    }
}
