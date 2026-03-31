package app.services;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class QRScannerServiceTest {

    static class TestableQRScannerService extends QRScannerService {
        @Override
        protected void runOnFxThread(Runnable action) {
            action.run();
        }
    }

    @Test
    void decode_and_data_buffer_paths_work_without_javafx_runtime() throws Exception {
        TestableQRScannerService service = new TestableQRScannerService();

        Method decode = QRScannerService.class.getDeclaredMethod("decodeData", byte[].class);
        decode.setAccessible(true);
        String decoded = (String) decode.invoke(service, "hello".getBytes(StandardCharsets.UTF_8));
        assertEquals("hello", decoded);

        AtomicReference<String> received = new AtomicReference<>();
        service.setOnDataReceived(received::set);

        Method handle = QRScannerService.class.getDeclaredMethod("handleDataReceived", byte[].class);
        handle.setAccessible(true);

        handle.invoke(service, "part1".getBytes(StandardCharsets.UTF_8));
        assertNull(received.get());
        assertTrue(service.scanningProperty().get());

        handle.invoke(service, "-done\n".getBytes(StandardCharsets.UTF_8));
        assertEquals("part1-done", received.get());
        assertFalse(service.scanningProperty().get());
        assertEquals("Ready", service.statusProperty().get());
    }
}
