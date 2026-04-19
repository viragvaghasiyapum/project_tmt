package app.serial;

import com.fazecast.jSerialComm.SerialPort;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class ScannerReaderAdditionalTest {

    @Test
    void configure_port_executes_without_throwing() {
        ScannerReader reader = new ScannerReader();
        SerialPort port = SerialPort.getCommPort("P1");
        assertDoesNotThrow(() -> reader.configurePort(port));
    }

    @Test
    void handle_received_data_logs_payload() {
        ScannerReader reader = new ScannerReader();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream oldOut = System.out;
        try {
            System.setOut(new PrintStream(out));
            reader.handleReceivedData("QR-DATA");
        } finally {
            System.setOut(oldOut);
        }
        assertTrue(out.toString().contains("QR-DATA"));
    }

    @Test
    void direct_port_wrapper_methods_execute() {
        ScannerReader reader = new ScannerReader();
        SerialPort port = SerialPort.getCommPort("P2");

        assertNotNull(reader.getCommPorts());
        assertDoesNotThrow(() -> reader.openPort(port));
        assertDoesNotThrow(() -> reader.addDataListener(port, reader.createDataListener()));
    }
}
