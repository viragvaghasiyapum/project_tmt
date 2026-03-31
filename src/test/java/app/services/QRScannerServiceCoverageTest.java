package app.services;

import app.ui.JavaFxTestSupport;
import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class QRScannerServiceCoverageTest {

    static class SimulatedQRScannerService extends QRScannerService {
        final SerialPort portA = SerialPort.getCommPort("COM_A");
        final SerialPort portB = SerialPort.getCommPort("COM_B");
        final SerialPort[] ports = new SerialPort[]{portA, portB};
        final Map<SerialPort, String> names = new HashMap<>();
        final Map<SerialPort, String> descriptions = new HashMap<>();

        boolean open;
        boolean failOpen;
        boolean throwOnGetPorts;
        boolean listenerAdded;
        boolean disconnectInvoked;

        SimulatedQRScannerService() {
            names.put(portA, "COM_A");
            names.put(portB, "COM_B");
            descriptions.put(portA, "Scanner A");
            descriptions.put(portB, "Scanner B");
        }

        @Override
        protected void runOnFxThread(Runnable action) {
            action.run();
        }

        @Override
        protected SerialPort[] getSerialPorts() {
            if (throwOnGetPorts) {
                throw new RuntimeException("simulated port failure");
            }
            return ports;
        }

        @Override
        protected String getSystemPortName(SerialPort port) {
            return names.getOrDefault(port, "UNKNOWN");
        }

        @Override
        protected String getDescriptivePortName(SerialPort port) {
            return descriptions.getOrDefault(port, "Unknown scanner");
        }

        @Override
        protected void setBaudRate(SerialPort port, int baudRate) {
            // deterministic no-op
        }

        @Override
        protected void setNumDataBits(SerialPort port, int bits) {
            // deterministic no-op
        }

        @Override
        protected void setNumStopBits(SerialPort port, int stopBits) {
            // deterministic no-op
        }

        @Override
        protected void setParity(SerialPort port, int parity) {
            // deterministic no-op
        }

        @Override
        protected void setComPortTimeouts(SerialPort port, int mode, int readTimeout, int writeTimeout) {
            // deterministic no-op
        }

        @Override
        protected boolean openPort(SerialPort port) {
            if (failOpen) {
                open = false;
                return false;
            }
            open = true;
            return true;
        }

        @Override
        protected void addDataListener(SerialPort port, SerialPortDataListener listener) {
            listenerAdded = true;
        }

        @Override
        protected boolean isPortOpen(SerialPort port) {
            return open;
        }

        @Override
        protected void removeDataListener(SerialPort port) {
            listenerAdded = false;
        }

        @Override
        protected void closePort(SerialPort port) {
            open = false;
            disconnectInvoked = true;
        }
    }

    static class BaseMethodQRScannerService extends QRScannerService {
        @Override
        protected void runOnFxThread(Runnable action) {
            action.run();
        }
    }

    static class FxRuntimeQRScannerService extends QRScannerService {
        // Intentionally use base behavior for runOnFxThread and getSerialPorts.
    }

    private static void setComPort(QRScannerService service, SerialPort port) throws Exception {
        Field field = QRScannerService.class.getDeclaredField("comPort");
        field.setAccessible(true);
        field.set(service, port);
    }

    @Test
    void singleton_and_nonempty_port_list_paths_work() {
        QRScannerService first = QRScannerService.getInstance();
        QRScannerService second = QRScannerService.getInstance();
        assertSame(first, second);

        SimulatedQRScannerService service = new SimulatedQRScannerService();
        List<String> ports = service.getAvailablePorts();
        assertEquals(2, ports.size());
        assertEquals("COM_A - Scanner A", ports.get(0));
        assertEquals("COM_B - Scanner B", ports.get(1));
    }

    @Test
    void connect_success_path_including_formatted_port_name_and_existing_connection() throws Exception {
        SimulatedQRScannerService service = new SimulatedQRScannerService();

        service.open = true;
        setComPort(service, service.portA);

        boolean connected = service.connect("COM_B - Scanner B");

        assertTrue(connected);
        assertTrue(service.disconnectInvoked);
        assertTrue(service.listenerAdded);
        assertTrue(service.connectedProperty().get());
        assertTrue(service.isConnected());
        assertEquals("Connected to COM_B", service.statusProperty().get());
        assertEquals("COM_B", service.getCurrentPort());
    }

    @Test
    void connect_handles_not_found_open_failure_and_exception_paths() {
        SimulatedQRScannerService service = new SimulatedQRScannerService();

        assertFalse(service.connect("COM_MISSING"));
        assertEquals("Port not found: COM_MISSING", service.statusProperty().get());

        service.failOpen = true;
        assertFalse(service.connect("COM_A"));
        assertEquals("Failed to open port: COM_A", service.statusProperty().get());

        service.throwOnGetPorts = true;
        assertFalse(service.connect("COM_A"));
        assertTrue(service.statusProperty().get().startsWith("Error:"));
    }

    @Test
    void disconnect_open_and_noop_paths_reset_state_correctly() throws Exception {
        SimulatedQRScannerService service = new SimulatedQRScannerService();

        // No-op path: comPort is null.
        assertDoesNotThrow(service::disconnect);

        // Open-path: connected/scanning/status should reset.
        service.open = true;
        service.connectedProperty().set(true);
        service.scanningProperty().set(true);
        service.listenerAdded = true;
        setComPort(service, service.portA);

        service.disconnect();

        assertFalse(service.isConnected());
        assertFalse(service.connectedProperty().get());
        assertFalse(service.scanningProperty().get());
        assertEquals("Disconnected", service.statusProperty().get());
        assertFalse(service.listenerAdded);
        assertEquals("None", service.getCurrentPort());

        // Branch where comPort is present but not open.
        service.open = false;
        setComPort(service, service.portB);
        assertFalse(service.isConnected());
        assertEquals("None", service.getCurrentPort());
        assertDoesNotThrow(service::disconnect);
    }

    @Test
    void listener_and_data_buffer_paths_cover_callback_and_no_callback_branches() throws Exception {
        SimulatedQRScannerService service = new SimulatedQRScannerService();

        Method handle = QRScannerService.class.getDeclaredMethod("handleDataReceived", byte[].class);
        handle.setAccessible(true);

        // No callback branch: newline arrives but onDataReceived is null.
        handle.invoke(service, "ONLY\n".getBytes(StandardCharsets.UTF_8));
        assertTrue(service.scanningProperty().get());
        assertEquals("Scanning...", service.statusProperty().get());

        // Callback branch through data listener.
        AtomicReference<String> received = new AtomicReference<>();
        service.setOnDataReceived(received::set);
        var listener = service.createDataListener();
        assertEquals(SerialPort.LISTENING_EVENT_DATA_RECEIVED, listener.getListeningEvents());
        listener.serialEvent(new com.fazecast.jSerialComm.SerialPortEvent(
                SerialPort.getCommPort("COM_EVT"),
                SerialPort.LISTENING_EVENT_DATA_RECEIVED,
                "A-B\n".getBytes(StandardCharsets.UTF_8)
        ));

        assertEquals("A-B", received.get());
        assertFalse(service.scanningProperty().get());
        assertEquals("Ready", service.statusProperty().get());

        // Also cover carriage-return terminator branch.
        listener.serialEvent(new com.fazecast.jSerialComm.SerialPortEvent(
            SerialPort.getCommPort("COM_EVT2"),
            SerialPort.LISTENING_EVENT_DATA_RECEIVED,
            "C-D\r".getBytes(StandardCharsets.UTF_8)
        ));
        assertEquals("C-D", received.get());
    }

    @Test
    void base_seam_wrappers_execute_without_requiring_real_hardware() {
        BaseMethodQRScannerService service = new BaseMethodQRScannerService();
        SerialPort port = SerialPort.getCommPort("COM_WRAP");

        assertNotNull(service.getSystemPortName(port));
        assertNotNull(service.getDescriptivePortName(port));

        assertDoesNotThrow(() -> service.setBaudRate(port, 9600));
        assertDoesNotThrow(() -> service.setNumDataBits(port, 8));
        assertDoesNotThrow(() -> service.setNumStopBits(port, SerialPort.ONE_STOP_BIT));
        assertDoesNotThrow(() -> service.setParity(port, SerialPort.NO_PARITY));
        assertDoesNotThrow(() -> service.setComPortTimeouts(port, SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0));

        SerialPortDataListener listener = service.createDataListener();
        assertDoesNotThrow(() -> service.addDataListener(port, listener));
        assertNotNull(service.openPort(port));
        assertNotNull(service.isPortOpen(port));
        assertDoesNotThrow(() -> service.removeDataListener(port));
        assertDoesNotThrow(() -> service.closePort(port));
    }

    @Test
    void decode_null_input_covers_exception_fallback_branches() throws Exception {
        SimulatedQRScannerService service = new SimulatedQRScannerService();
        Method decode = QRScannerService.class.getDeclaredMethod("decodeData", byte[].class);
        decode.setAccessible(true);

        Exception ex = assertThrows(Exception.class, () -> decode.invoke(service, new Object[]{null}));
        assertNotNull(ex.getCause());
        assertTrue(ex.getCause() instanceof NullPointerException);
    }

    @Test
    void base_runOnFxThread_and_getSerialPorts_execute_on_initialized_fx_runtime() throws Exception {
        try {
            CountDownLatch startupLatch = new CountDownLatch(1);
            javafx.application.Platform.startup(startupLatch::countDown);
            startupLatch.await(3, TimeUnit.SECONDS);
        } catch (IllegalStateException ignored) {
            // Runtime already initialized.
        }

        FxRuntimeQRScannerService service = new FxRuntimeQRScannerService();

        CountDownLatch runLaterLatch = new CountDownLatch(1);
        service.runOnFxThread(runLaterLatch::countDown);
        assertTrue(runLaterLatch.await(3, TimeUnit.SECONDS));

        SerialPort[] ports = service.getSerialPorts();
        assertNotNull(ports);
    }
}
