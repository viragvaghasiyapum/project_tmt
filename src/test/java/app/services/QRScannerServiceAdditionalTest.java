package app.services;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortEvent;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class QRScannerServiceAdditionalTest {

    static class TestableQRScannerService extends QRScannerService {
        SerialPort[] ports = new SerialPort[0];

        @Override
        protected void runOnFxThread(Runnable action) {
            action.run();
        }

        @Override
        protected SerialPort[] getSerialPorts() {
            return ports;
        }
    }

    @Test
    void availability_connect_disconnect_and_status_paths_work_without_hardware() {
        TestableQRScannerService service = new TestableQRScannerService();

        List<String> ports = service.getAvailablePorts();
        assertNotNull(ports);
        assertFalse(ports.isEmpty());
        assertEquals("No serial ports detected", ports.getFirst());

        var listener = service.createDataListener();
        assertEquals(SerialPort.LISTENING_EVENT_DATA_RECEIVED, listener.getListeningEvents());

        AtomicReference<String> received = new AtomicReference<>();
        service.setOnDataReceived(received::set);
        SerialPortEvent event = new SerialPortEvent(
                SerialPort.getCommPort("COM_QR"),
                SerialPort.LISTENING_EVENT_DATA_RECEIVED,
                "QR-DATA\n".getBytes(StandardCharsets.UTF_8)
        );
        listener.serialEvent(event);
        assertEquals("QR-DATA", received.get());

        boolean connected = service.connect("COM_DOES_NOT_EXIST");
        assertFalse(connected);
        assertTrue(service.statusProperty().get().contains("Port not found") || service.statusProperty().get().contains("Error"));

        assertFalse(service.isConnected());
        assertEquals("None", service.getCurrentPort());

        assertDoesNotThrow(service::disconnect);
        assertFalse(service.connectedProperty().get());
    }
}
