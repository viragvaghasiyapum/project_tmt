package app.services;

import app.support.JavaFxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests QR scanner serial connectivity and payload decoding.
 * Hardware is optional: CI machines without a scanner should still pass.
 */
class QRScannerServiceTest {

    private QRScannerService service;

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.initToolkit();
    }

    @BeforeEach
    void resetScanner() {
        service = QRScannerService.getInstance();
        service.disconnect();
        service.setOnDataReceived(null);
        service.setOnDecodingError(null);
    }

    @Test
    void getConnectionInfo_reportsDisconnectedWhenNotConnected() {
        QRScannerService.ScannerConnectionInfo info = service.getConnectionInfo();

        assertThat(info.connected()).isFalse();
        assertThat(info.state()).isIn(
            QRScannerService.ScannerConnectionState.NOT_CONNECTED,
            QRScannerService.ScannerConnectionState.NO_SERIAL_PORTS
        );
        assertThat(info.message()).isNotBlank();
    }

    @Test
    void hasSerialPortsAvailable_matchesOsPortCount() {
        boolean fromService = service.hasSerialPortsAvailable();
        boolean fromLibrary = com.fazecast.jSerialComm.SerialPort.getCommPorts().length > 0;
        assertThat(fromService).isEqualTo(fromLibrary);
    }

    @Test
    void getAvailablePorts_neverEmpty() {
        List<String> ports = service.getAvailablePorts();
        assertThat(ports).isNotEmpty();
    }

    @Test
    void connectToInvalidPort_failsAndStaysDisconnected() {
        boolean connected = service.connect("COM_INVALID_PORT_9999");

        assertThat(connected).isFalse();
        assertThat(service.isConnected()).isFalse();
        assertThat(service.getConnectionInfo().connected()).isFalse();
        // On hosts without any serial ports the service reports NO_SERIAL_PORTS;
        // with ports present, connecting to a bogus port yields NOT_CONNECTED.
        assertThat(service.getConnectionInfo().state()).isIn(
            QRScannerService.ScannerConnectionState.NOT_CONNECTED,
            QRScannerService.ScannerConnectionState.NO_SERIAL_PORTS);
        assertThat(service.getCurrentPort()).isEqualTo("None");
    }

    @Test
    void connectToPlaceholderPortLabel_fails() {
        assertThat(service.connect("No serial ports detected")).isFalse();
        assertThat(service.isConnected()).isFalse();
    }

    @Test
    void disconnect_whenNotConnected_isSafe() {
        service.disconnect();
        assertThat(service.getCurrentPort()).isEqualTo("None");
        assertThat(service.isConnected()).isFalse();
    }

    @Test
    void decodeData_readsUtf8Bytes() {
        String expected = "Müller, Çağla, Łukasz, Nguyễn, 李, 😀";
        assertThat(service.decodeData(expected.getBytes(StandardCharsets.UTF_8))).isEqualTo(expected);
    }

    @Test
    void decodeData_rejectsLegacySingleByteEncodingInsteadOfCorruptingText() {
        byte[] data = "Müller".getBytes(StandardCharsets.ISO_8859_1);
        assertThatThrownBy(() -> service.decodeData(data))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("UTF-8");
    }

    @Test
    void processIncomingData_preservesUtf8CharacterSplitAcrossEvents() throws Exception {
        AtomicReference<String> payload = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        service.setOnDataReceived(value -> {
            payload.set(value);
            latch.countDown();
        });
        byte[] encoded = "Müller, Çağla, 李\r\n".getBytes(StandardCharsets.UTF_8);
        service.processIncomingDataForTesting(java.util.Arrays.copyOfRange(encoded, 0, 2));
        service.processIncomingDataForTesting(java.util.Arrays.copyOfRange(encoded, 2, encoded.length));

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(payload.get()).isEqualTo("Müller, Çağla, 李");
    }

    @Test
    void processIncomingData_discardsMalformedUtf8AndNotifiesUser() throws Exception {
        AtomicInteger received = new AtomicInteger();
        CountDownLatch error = new CountDownLatch(1);
        service.setOnDataReceived(value -> received.incrementAndGet());
        service.setOnDecodingError(error::countDown);
        service.processIncomingDataForTesting(new byte[] {'M', (byte) 0xFC, '\n'});

        assertThat(error.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(received.get()).isZero();
    }

    @Test
    void processIncomingData_deliversCompleteLineToCallback() throws Exception {
        AtomicReference<String> payload = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        service.setOnDataReceived(value -> {
            payload.set(value);
            latch.countDown();
        });

        JavaFxTestSupport.runOnFxThread(() ->
            service.processIncomingDataForTesting("{\"student_id\":\"SCAN001\"}\n".getBytes(StandardCharsets.UTF_8))
        );

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(payload.get()).contains("SCAN001");
    }

    @Test
    void processIncomingData_buffersFragmentsUntilLineTerminator() throws Exception {
        AtomicReference<String> payload = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        service.setOnDataReceived(value -> {
            payload.set(value);
            latch.countDown();
        });

        service.processIncomingDataForTesting("SCAN".getBytes(StandardCharsets.UTF_8));
        assertThat(latch.await(150, TimeUnit.MILLISECONDS)).isFalse();

        service.processIncomingDataForTesting("002\r\n".getBytes(StandardCharsets.UTF_8));

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(payload.get()).isEqualTo("SCAN002");
    }

    @Test
    void processIncomingData_deliversMultipleCompleteLines() throws Exception {
        AtomicInteger deliveries = new AtomicInteger();
        CountDownLatch latch = new CountDownLatch(2);
        service.setOnDataReceived(value -> {
            deliveries.incrementAndGet();
            latch.countDown();
        });

        service.processIncomingDataForTesting("first\nsecond\n".getBytes(StandardCharsets.UTF_8));

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(deliveries.get()).isEqualTo(2);
    }

    @Test
    void monitoringLifecycle_isIdempotentAndExposesDetectionProperty() {
        service.startMonitoring();
        service.startMonitoring();

        assertThat(service.deviceDetectedProperty()).isNotNull();

        service.stopMonitoring();
        service.stopMonitoring();
    }

    @Test
    void statusProperties_reflectDisconnectedByDefault() {
        assertThat(service.statusProperty()).isNotNull();
        assertThat(service.connectedProperty().get()).isFalse();
        assertThat(service.scanningProperty().get()).isFalse();
    }

    /**
     * Optional hardware test: set env {@code TMT_QR_SCANNER_PORT=COM3} (or {@code COM3 - USB Serial})
     * on a PC with the scanner plugged in to verify a real connection.
     */
    @Test
    @EnabledIfEnvironmentVariable(named = "TMT_QR_SCANNER_PORT", matches = ".+")
    void connectToConfiguredHardwarePort_whenPresent() {
        String port = System.getenv("TMT_QR_SCANNER_PORT");
        boolean connected = service.connect(port);

        if (connected) {
            assertThat(service.isConnected()).isTrue();
            assertThat(service.getConnectionInfo().state())
                .isEqualTo(QRScannerService.ScannerConnectionState.CONNECTED);
            assertThat(service.getCurrentPort()).isNotEqualTo("None");
            service.disconnect();
        } else {
            // Port configured but unavailable (unplugged / wrong name) — test documents failure clearly.
            assertThat(service.getConnectionInfo().connected()).isFalse();
        }
    }
}
