package app.services;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class QRScannerServiceTest {

    @BeforeEach
    void resetSingleton() throws Exception {
        Field instance = QRScannerService.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);
    }

    @Test
    void available_ports_includes_fallback_message_when_no_ports() {
        TestableService service = new TestableService();
        service.ports = new SerialPort[0];

        List<String> ports = service.getAvailablePorts();
        assertEquals(1, ports.size());
        assertEquals("No serial ports detected", ports.get(0));
    }

    @Test
    void connect_port_not_found_returns_false() {
        TestableService service = new TestableService();
        service.ports = new SerialPort[] { SerialPort.getCommPort("P1") };

        assertFalse(service.connect("P2"));
        assertTrue(service.statusProperty().get().contains("Port not found"));
    }

    @Test
    void connect_open_fail_returns_false() {
        TestableService service = new TestableService();
        service.ports = new SerialPort[] { SerialPort.getCommPort("P1") };
        service.openResult = false;

        assertFalse(service.connect("P1"));
        assertTrue(service.statusProperty().get().contains("Failed to open port"));
    }

    @Test
    void connect_success_sets_connected_and_listener() {
        TestableService service = new TestableService();
        service.ports = new SerialPort[] { SerialPort.getCommPort("P1") };
        service.openResult = true;

        assertTrue(service.connect("P1 - Desc"));
        assertTrue(service.connectedProperty().get());
        assertNotNull(service.capturedListener);
    }

    @Test
    void disconnect_resets_flags_and_port_state() throws Exception {
        TestableService service = new TestableService();
        service.ports = new SerialPort[] { SerialPort.getCommPort("P1") };
        service.openResult = true;
        assertTrue(service.connect("P1"));

        service.portOpen = true;
        service.disconnect();
        assertFalse(service.connectedProperty().get());
        assertFalse(service.scanningProperty().get());
        assertEquals("Disconnected", service.statusProperty().get());
        assertFalse(service.portOpen);
        assertTrue(service.removedListener);
    }

    @Test
    void handle_data_received_joins_chunks_and_notifies_listener() throws Exception {
        TestableService service = new TestableService();
        AtomicReference<String> received = new AtomicReference<>();
        service.setOnDataReceived(received::set);

        Method handle = QRScannerService.class.getDeclaredMethod("handleDataReceived", byte[].class);
        handle.setAccessible(true);
        handle.invoke(service, "HELLO".getBytes(StandardCharsets.UTF_8));
        handle.invoke(service, "-WORLD\n".getBytes(StandardCharsets.UTF_8));

        assertEquals("HELLO-WORLD", received.get());
        assertEquals("Ready", service.statusProperty().get());
        assertFalse(service.scanningProperty().get());
    }

    @Test
    void decode_data_fallback_branch_executes() throws Exception {
        TestableService service = new TestableService();
        Method decode = QRScannerService.class.getDeclaredMethod("decodeData", byte[].class);
        decode.setAccessible(true);

        String value = (String) decode.invoke(service, "abc".getBytes(StandardCharsets.UTF_8));
        assertNotNull(value);
    }

    @Test
    void create_listener_exposes_event_type_and_forwards_data() throws Exception {
        TestableService service = new TestableService();
        AtomicReference<String> received = new AtomicReference<>();
        service.setOnDataReceived(received::set);

        SerialPortDataListener listener = service.createDataListener();
        assertEquals(SerialPort.LISTENING_EVENT_DATA_RECEIVED, listener.getListeningEvents());

        listener.serialEvent(new com.fazecast.jSerialComm.SerialPortEvent(
            SerialPort.getCommPort("P1"),
            SerialPort.LISTENING_EVENT_DATA_RECEIVED,
            "DATA\n".getBytes(StandardCharsets.UTF_8)
        ));
        assertEquals("DATA", received.get());
    }

    @Test
    void connection_helpers_cover_false_paths_and_disconnect_noop() {
        TestableService service = new TestableService();
        assertFalse(service.isConnected());
        assertEquals("None", service.getCurrentPort());

        assertDoesNotThrow(service::disconnect);
        assertFalse(service.connectedProperty().get());
    }

    @Test
    void connect_disconnect_cycle_handles_existing_open_port() {
        TestableService service = new TestableService();
        service.ports = new SerialPort[] { SerialPort.getCommPort("P1"), SerialPort.getCommPort("P2") };
        service.openResult = true;

        assertTrue(service.connect("P1"));
        assertEquals("P1", service.getCurrentPort());
        assertTrue(service.connect("P2"));
        assertTrue(service.removedListener);
        assertEquals("P2", service.getCurrentPort());
    }

    private static class TestableService extends QRScannerService {
        private SerialPort[] ports = new SerialPort[0];
        private boolean openResult;
        private boolean portOpen;
        private boolean removedListener;
        private SerialPortDataListener capturedListener;
        private final AtomicInteger closeCalls = new AtomicInteger();

        @Override
        protected SerialPort[] getSerialPorts() {
            return ports;
        }

        @Override
        protected String getSystemPortName(SerialPort port) {
            return port.getSystemPortName();
        }

        @Override
        protected String getDescriptivePortName(SerialPort port) {
            return "Desc";
        }

        @Override
        protected boolean openPort(SerialPort port) {
            portOpen = openResult;
            return openResult;
        }

        @Override
        protected boolean isPortOpen(SerialPort port) {
            return portOpen;
        }

        @Override
        protected void addDataListener(SerialPort port, SerialPortDataListener listener) {
            this.capturedListener = listener;
        }

        @Override
        protected void removeDataListener(SerialPort port) {
            removedListener = true;
        }

        @Override
        protected void closePort(SerialPort port) {
            portOpen = false;
            closeCalls.incrementAndGet();
        }

        @Override
        protected void runOnFxThread(Runnable action) {
            action.run();
        }
    }
}
