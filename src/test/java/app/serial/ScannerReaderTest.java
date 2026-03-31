package app.serial;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ScannerReaderTest {

    static class TestableScannerReader extends ScannerReader {
        String lastData;
        SerialPort[] ports = new SerialPort[0];
        boolean openResult;
        boolean baudSet;
        boolean listenerAdded;
        String portName = "TEST_PORT";

        @Override
        protected SerialPort[] getCommPorts() {
            return ports;
        }

        @Override
        protected void setBaudRate(SerialPort port, int baudRate) {
            baudSet = (baudRate == 9600);
        }

        @Override
        protected boolean openPort(SerialPort port) {
            return openResult;
        }

        @Override
        protected String getSystemPortName(SerialPort port) {
            return portName;
        }

        @Override
        protected void addDataListener(SerialPort port, com.fazecast.jSerialComm.SerialPortDataListener listener) {
            listenerAdded = true;
        }

        @Override
        protected void handleScannedData(String data) {
            this.lastData = data;
        }
    }

    @Test
    void startScanning_no_ports_returns_without_crashing() {
        TestableScannerReader reader = new TestableScannerReader();
        assertDoesNotThrow(reader::startScanning);
        assertFalse(reader.listenerAdded);
    }

    @Test
    void startScanning_open_failure_sets_baud_and_skips_listener() {
        TestableScannerReader reader = new TestableScannerReader();
        reader.ports = new SerialPort[] { SerialPort.getCommPort("COM_FAKE") };
        reader.openResult = false;

        assertDoesNotThrow(reader::startScanning);
        assertTrue(reader.baudSet);
        assertFalse(reader.listenerAdded);
    }

    @Test
    void startScanning_open_success_adds_listener() {
        TestableScannerReader reader = new TestableScannerReader();
        reader.ports = new SerialPort[] { SerialPort.getCommPort("COM_SIM") };
        reader.openResult = true;

        assertDoesNotThrow(reader::startScanning);
        assertTrue(reader.baudSet);
        assertTrue(reader.listenerAdded);
    }

    @Test
    void listener_factory_exposes_data_received_event_and_custom_handler() {
        TestableScannerReader reader = new TestableScannerReader();

        var listener = reader.createDataListener();
        assertEquals(SerialPort.LISTENING_EVENT_DATA_RECEIVED, listener.getListeningEvents());
        Assertions.assertNull(reader.lastData);

        SerialPort port = SerialPort.getCommPort("COM_EVENT");
        SerialPortEvent event = new SerialPortEvent(
                port,
                SerialPort.LISTENING_EVENT_DATA_RECEIVED,
                "CSV,ROW,DATA".getBytes(StandardCharsets.UTF_8)
        );
        listener.serialEvent(event);

        assertEquals("CSV,ROW,DATA", reader.lastData);
    }

    @Test
    void direct_helper_methods_execute_without_throwing() {
        ScannerReader reader = new ScannerReader();
        SerialPort port = SerialPort.getCommPort("COM_HELPER");

        assertNotNull(reader.getCommPorts());
        assertDoesNotThrow(() -> reader.setBaudRate(port, 9600));
        assertNotNull(reader.getSystemPortName(port));
        assertDoesNotThrow(() -> reader.openPort(port));
        assertDoesNotThrow(() -> reader.addDataListener(port, reader.createDataListener()));
        assertDoesNotThrow(() -> reader.handleScannedData("RAW_QR_PAYLOAD"));
    }
}
