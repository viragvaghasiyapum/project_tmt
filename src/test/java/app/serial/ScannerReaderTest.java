package app.serial;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScannerReaderTest {

    @Test
    void startScanning_returns_without_open_when_no_ports_available() {
        TestableScannerReader reader = new TestableScannerReader();
        reader.portToUse = null;

        assertDoesNotThrow(reader::startScanning);
        assertFalse(reader.configureCalled);
        assertFalse(reader.openCalled);
        assertFalse(reader.listenerAdded);
    }

    @Test
    void startScanning_stops_when_open_port_fails() {
        TestableScannerReader reader = new TestableScannerReader();
        reader.portToUse = SerialPort.getCommPort("TEST_PORT");
        reader.openPortResult = false;

        assertDoesNotThrow(reader::startScanning);
        assertTrue(reader.configureCalled);
        assertTrue(reader.openCalled);
        assertFalse(reader.listenerAdded);
    }

    @Test
    void startScanning_adds_listener_when_port_opens() {
        TestableScannerReader reader = new TestableScannerReader();
        reader.portToUse = SerialPort.getCommPort("TEST_PORT");
        reader.openPortResult = true;

        assertDoesNotThrow(reader::startScanning);
        assertTrue(reader.configureCalled);
        assertTrue(reader.openCalled);
        assertTrue(reader.listenerAdded);
        assertNotNull(reader.capturedListener);
    }

    @Test
    void listener_forwards_received_data_to_handler() {
        TestableScannerReader reader = new TestableScannerReader();
        SerialPortDataListener listener = reader.createDataListener();

        byte[] payload = "QR-123".getBytes();
        SerialPortEvent event = new SerialPortEvent(SerialPort.getCommPort("TEST_PORT"),
            SerialPort.LISTENING_EVENT_DATA_RECEIVED, payload);

        listener.serialEvent(event);
        assertEquals("QR-123", reader.lastReceivedData);
    }

    @Test
    void selectPort_returns_first_port_when_available() {
        TestableScannerReader reader = new TestableScannerReader();
        SerialPort first = SerialPort.getCommPort("P1");
        SerialPort second = SerialPort.getCommPort("P2");
        reader.ports = new SerialPort[] { first, second };

        assertEquals(first, reader.selectPort());
    }

    @Test
    void selectPort_returns_null_for_empty_port_list() {
        TestableScannerReader reader = new TestableScannerReader();
        reader.ports = new SerialPort[0];

        assertNull(reader.selectPort());
    }

    private static class TestableScannerReader extends ScannerReader {
        private SerialPort[] ports;
        private SerialPort portToUse;
        private boolean openPortResult = true;

        private boolean configureCalled;
        private boolean openCalled;
        private boolean listenerAdded;
        private String lastReceivedData;
        private SerialPortDataListener capturedListener;

        @Override
        protected SerialPort[] getCommPorts() {
            return ports;
        }

        @Override
        protected SerialPort selectPort() {
            return portToUse != null ? portToUse : super.selectPort();
        }

        @Override
        protected void configurePort(SerialPort comPort) {
            configureCalled = true;
        }

        @Override
        protected boolean openPort(SerialPort comPort) {
            openCalled = true;
            return openPortResult;
        }

        @Override
        protected void addDataListener(SerialPort comPort, SerialPortDataListener listener) {
            listenerAdded = true;
            capturedListener = listener;
        }

        @Override
        protected void handleReceivedData(String data) {
            lastReceivedData = data;
        }
    }
}
