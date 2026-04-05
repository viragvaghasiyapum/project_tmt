package app.services;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class QRScannerServiceCoverageLightTest {

    @BeforeAll
    static void initFxToolkit() throws Exception {
        try {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            latch.await(3, TimeUnit.SECONDS);
        } catch (IllegalStateException ignored) {
            // JavaFX runtime already initialized.
        }
    }

    @Test
    void singleton_ports_invalid_connect_and_disconnect_paths_work() {
        QRScannerService a = QRScannerService.getInstance();
        QRScannerService b = QRScannerService.getInstance();
        assertSame(a, b);

        List<String> ports = a.getAvailablePorts();
        assertNotNull(ports);
        assertFalse(ports.isEmpty());

        boolean connected = a.connect("PORT_THAT_DOES_NOT_EXIST");
        assertFalse(connected);

        // Allow runLater updates to settle.
        assertDoesNotThrow(() -> Thread.sleep(100));
        assertTrue(a.statusProperty().get().contains("Port not found") || a.statusProperty().get().contains("Error"));

        assertDoesNotThrow(a::disconnect);
        assertFalse(a.isConnected());
    }

    @Test
    void decode_and_handle_data_private_paths_execute() throws Exception {
        QRScannerService service = QRScannerService.getInstance();

        Method decodeData = QRScannerService.class.getDeclaredMethod("decodeData", byte[].class);
        decodeData.setAccessible(true);
        String decoded = (String) decodeData.invoke(service, "hello".getBytes(StandardCharsets.UTF_8));
        assertEquals("hello", decoded);

        AtomicReference<String> received = new AtomicReference<>();
        service.setOnDataReceived(received::set);

        Method handleDataReceived = QRScannerService.class.getDeclaredMethod("handleDataReceived", byte[].class);
        handleDataReceived.setAccessible(true);

        handleDataReceived.invoke(service, "abc".getBytes(StandardCharsets.UTF_8));
        handleDataReceived.invoke(service, "-done\n".getBytes(StandardCharsets.UTF_8));

        assertDoesNotThrow(() -> Thread.sleep(150));
        assertEquals("abc-done", received.get());
        assertEquals("Ready", service.statusProperty().get());
    }
}
