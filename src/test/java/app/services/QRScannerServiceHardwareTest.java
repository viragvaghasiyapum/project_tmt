package app.services;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class QRScannerServiceHardwareTest {

    static class HardwareAwareQRScannerService extends QRScannerService {
        @Override
        protected void runOnFxThread(Runnable action) {
            action.run();
        }
    }

    private static boolean hardwareTestsEnabled() {
        String flag = System.getenv("TMT_RUN_QR_HARDWARE_TESTS");
        return "true".equalsIgnoreCase(flag);
    }

    @Test
    void reports_physical_serial_ports_when_hardware_tests_enabled() {
        assumeTrue(hardwareTestsEnabled(),
                "Hardware tests disabled. Set TMT_RUN_QR_HARDWARE_TESTS=true to enable.");

        HardwareAwareQRScannerService service = new HardwareAwareQRScannerService();
        List<String> ports = service.getAvailablePorts();

        assertNotNull(ports);
        assertFalse(ports.isEmpty());
        assertNotEquals("No serial ports detected", ports.getFirst(),
                "No physical serial ports detected. Connect scanner and retry.");
    }

    @Test
    void connects_to_configured_physical_scanner_port_when_available() {
        assumeTrue(hardwareTestsEnabled(),
                "Hardware tests disabled. Set TMT_RUN_QR_HARDWARE_TESTS=true to enable.");

        String scannerPort = System.getenv("TMT_QR_PORT");
        assumeTrue(scannerPort != null && !scannerPort.trim().isEmpty(),
                "Set TMT_QR_PORT (for example COM3) to run connection test.");

        HardwareAwareQRScannerService service = new HardwareAwareQRScannerService();

        boolean connected = service.connect(scannerPort.trim());
        assertTrue(connected,
                "Could not connect to " + scannerPort + ". Verify scanner power/cable/port permissions.");
        assertTrue(service.isConnected());

        service.disconnect();
        assertFalse(service.isConnected());
    }
}
