package app.services;

import app.config.LogManager;
import com.fazecast.jSerialComm.*;
import javafx.application.Platform;
import javafx.beans.property.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class QRScannerService {

    /** Result of a scanner hardware / connection check (used by UI and tests). */
    public enum ScannerConnectionState {
        /** No COM/serial ports detected on this PC. */
        NO_SERIAL_PORTS,
        /** Serial ports exist but the scanner is not connected/open. */
        NOT_CONNECTED,
        /** Requested port name was not found among available ports. */
        PORT_NOT_FOUND,
        /** Port exists but could not be opened (in use, permissions, etc.). */
        OPEN_FAILED,
        /** Scanner serial port is open and ready. */
        CONNECTED
    }

    public record ScannerConnectionInfo(
        ScannerConnectionState state,
        boolean connected,
        String message,
        List<String> availablePorts
    ) {}

    private static QRScannerService instance;
    
    private volatile SerialPort comPort;
    private final StringProperty statusProperty = new SimpleStringProperty("Disconnected");
    private final BooleanProperty connectedProperty = new SimpleBooleanProperty(false);
    private final BooleanProperty scanningProperty = new SimpleBooleanProperty(false);
    private final BooleanProperty deviceDetectedProperty = new SimpleBooleanProperty(false);
    
    private Consumer<String> onDataReceived;
    private StringBuilder dataBuffer = new StringBuilder();
    private ScheduledExecutorService portMonitor;
    private volatile String autoConnectSuppressedPort;
    private volatile String lastAutoConnectAttempt;
    
    private QRScannerService() {}
    
    public static QRScannerService getInstance() {
        if (instance == null) {
            instance = new QRScannerService();
        }
        return instance;
    }
    
    /**
     * Returns true when the OS reports at least one serial/COM port.
     */
    public boolean hasSerialPortsAvailable() {
        return SerialPort.getCommPorts().length > 0;
    }

    /**
     * Diagnose scanner connectivity for the examination office UI and automated tests.
     * Does not open a port unless already connected via {@link #connect(String)}.
     */
    public ScannerConnectionInfo getConnectionInfo() {
        List<String> ports = listRawPortEntries();
        if (ports.isEmpty()) {
            return new ScannerConnectionInfo(
                ScannerConnectionState.NO_SERIAL_PORTS,
                false,
                "No serial ports detected on this PC. Connect the QR scanner via USB and install its driver.",
                List.of()
            );
        }

        if (isConnected()) {
            return new ScannerConnectionInfo(
                ScannerConnectionState.CONNECTED,
                true,
                "Scanner connected on " + getCurrentPort(),
                ports
            );
        }

        return new ScannerConnectionInfo(
            ScannerConnectionState.NOT_CONNECTED,
            false,
            "Serial ports are available but the scanner is not connected. Select a port and connect.",
            ports
        );
    }

    /**
     * Get list of available COM ports
     */
    public List<String> getAvailablePorts() {
        List<String> ports = listRawPortEntries();

        if (ports.isEmpty()) {
            ports.add("No serial ports detected");
        }

        return ports;
    }

    private List<String> listRawPortEntries() {
        List<String> ports = new ArrayList<>();
        for (SerialPort port : SerialPort.getCommPorts()) {
            ports.add(port.getSystemPortName() + " - " + port.getDescriptivePortName());
        }
        return ports;
    }

    public static boolean isPlaceholderPortLabel(String portLabel) {
        return portLabel != null && portLabel.startsWith("No serial ports detected");
    }

    /** Starts a lightweight daemon that notices compatible devices and unplug events. */
    public synchronized void startMonitoring() {
        if (portMonitor != null && !portMonitor.isShutdown()) {
            return;
        }
        portMonitor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "tmt-qr-port-monitor");
            thread.setDaemon(true);
            return thread;
        });
        portMonitor.scheduleWithFixedDelay(this::pollPorts, 0, 2, TimeUnit.SECONDS);
    }

    public synchronized void stopMonitoring() {
        if (portMonitor != null) {
            portMonitor.shutdownNow();
            portMonitor = null;
        }
    }

    private void pollPorts() {
        try {
            SerialPort[] availablePorts = SerialPort.getCommPorts();
            setDeviceDetected(availablePorts.length > 0);

            SerialPort currentPort = comPort;
            if (currentPort != null) {
                boolean stillPresent = Arrays.stream(availablePorts)
                    .anyMatch(port -> port.getSystemPortName().equalsIgnoreCase(currentPort.getSystemPortName()));
                if (!stillPresent || !currentPort.isOpen()) {
                    handleUnexpectedDisconnect();
                }
                return;
            }

            if (availablePorts.length == 0) {
                autoConnectSuppressedPort = null;
                lastAutoConnectAttempt = null;
                updateStatus("Disconnected");
                return;
            }

            List<SerialPort> compatiblePorts = Arrays.stream(availablePorts)
                .filter(this::isLikelyScannerPort)
                .toList();
            if (compatiblePorts.size() == 1) {
                String portName = compatiblePorts.get(0).getSystemPortName();
                if (!portName.equalsIgnoreCase(autoConnectSuppressedPort)
                        && !portName.equalsIgnoreCase(lastAutoConnectAttempt)) {
                    lastAutoConnectAttempt = portName;
                    connect(portName);
                    return;
                }
            }

            updateStatus("Device detected - select Connect");
        } catch (Exception exception) {
            LogManager.logSystemWarning("Could not monitor QR scanner ports - " + exception.getMessage());
        }
    }

    private boolean isLikelyScannerPort(SerialPort port) {
        String description = (port.getDescriptivePortName() + " " + port.getPortDescription())
            .toLowerCase(Locale.ROOT);
        return description.contains("scanner")
            || description.contains("barcode")
            || description.contains("qr")
            || description.contains("usb serial")
            || description.contains("usb-to-serial")
            || description.contains("ch340")
            || description.contains("cp210")
            || description.contains("ftdi");
    }
    
    /**
     * Connect to QR scanner on specified port
     */
    public synchronized boolean connect(String portName) {
        try {
            if (isPlaceholderPortLabel(portName)) {
                updateStatus("Disconnected");
                setConnected(false);
                return false;
            }
            // If already connected, disconnect first
            if (comPort != null && comPort.isOpen()) {
                disconnect();
            }
            
            // Extract port name if formatted
            if (portName.contains(" - ")) {
                portName = portName.split(" - ")[0];
            }
            
            // Find and open port
            SerialPort[] ports = SerialPort.getCommPorts();
            for (SerialPort port : ports) {
                if (port.getSystemPortName().equals(portName)) {
                    comPort = port;
                    break;
                }
            }
            
            if (comPort == null) {
                updateStatus("Port not found: " + portName);
                setConnected(false);
                return false;
            }
            
            // Configure port
            comPort.setBaudRate(9600);
            comPort.setNumDataBits(8);
            comPort.setNumStopBits(SerialPort.ONE_STOP_BIT);
            comPort.setParity(SerialPort.NO_PARITY);
            comPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0);
            
            // Open port
            if (!comPort.openPort()) {
                updateStatus("Failed to open port: " + portName);
                setConnected(false);
                comPort = null;
                return false;
            }
            
            // Add data listener
            comPort.addDataListener(new SerialPortDataListener() {
                @Override
                public int getListeningEvents() {
                    return SerialPort.LISTENING_EVENT_DATA_RECEIVED
                        | SerialPort.LISTENING_EVENT_PORT_DISCONNECTED;
                }
                
                @Override
                public void serialEvent(SerialPortEvent event) {
                    if (event.getEventType() == SerialPort.LISTENING_EVENT_PORT_DISCONNECTED) {
                        handleUnexpectedDisconnect();
                    } else if (event.getEventType() == SerialPort.LISTENING_EVENT_DATA_RECEIVED) {
                        handleDataReceived(event.getReceivedData());
                    }
                }
            });
            
            updateStatus("Connected to " + portName);
            autoConnectSuppressedPort = null;
            lastAutoConnectAttempt = null;
            setConnected(true);
            
            return true;
            
        } catch (Exception e) {
            updateStatus("Error: " + e.getMessage());
            setConnected(false);
            LogManager.logSystemError("QR Scanner connection error", e);
            return false;
        }
    }

    /**
     * Test hook: simulates bytes received from the hardware scanner (requires JavaFX toolkit).
     */
    void processIncomingDataForTesting(byte[] data) {
        handleDataReceived(data);
    }
    
    /**
     * Disconnect from QR scanner
     */
    public synchronized void disconnect() {
        if (comPort != null) {
            autoConnectSuppressedPort = comPort.getSystemPortName();
            if (comPort.isOpen()) {
                comPort.removeDataListener();
                comPort.closePort();
            }
            comPort = null;
        }
        dataBuffer.setLength(0);
        updateStatus("Disconnected");
        setConnected(false);
        setScanning(false);
    }

    private synchronized void handleUnexpectedDisconnect() {
        if (comPort != null) {
            try {
                comPort.removeDataListener();
                if (comPort.isOpen()) {
                    comPort.closePort();
                }
            } catch (Exception exception) {
                LogManager.logSystemWarning("Could not close disconnected scanner port");
            }
        }
        comPort = null;
        dataBuffer.setLength(0);
        updateStatus("Disconnected");
        setConnected(false);
        setScanning(false);
    }
    
    /**
     * Handle received data from scanner
     */
    private void handleDataReceived(byte[] data) {
        if (data == null || data.length == 0) {
            return;
        }

        setScanning(true);
        updateStatus("Scanning...");

        List<String> completedPayloads = new ArrayList<>();
        Consumer<String> callback;
        boolean foundTerminator = false;
        synchronized (this) {
            dataBuffer.append(decodeData(data));

            int terminatorIndex;
            while ((terminatorIndex = findLineTerminator(dataBuffer)) >= 0) {
                foundTerminator = true;
                String payload = dataBuffer.substring(0, terminatorIndex).trim();

                int nextContentIndex = terminatorIndex;
                while (nextContentIndex < dataBuffer.length()) {
                    char character = dataBuffer.charAt(nextContentIndex);
                    if (character != '\r' && character != '\n') {
                        break;
                    }
                    nextContentIndex++;
                }
                dataBuffer.delete(0, nextContentIndex);

                if (!payload.isEmpty()) {
                    completedPayloads.add(payload);
                }
            }
            callback = onDataReceived;
        }

        if (foundTerminator) {
            runOnFxThread(() -> {
                if (callback != null) {
                    completedPayloads.forEach(callback);
                }
                setScanning(false);
                updateStatus("Ready");
            });
        }
    }

    private int findLineTerminator(CharSequence value) {
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character == '\r' || character == '\n') {
                return index;
            }
        }
        return -1;
    }
    
    /**
     * Set callback for when data is received
     */
    public void setOnDataReceived(Consumer<String> callback) {
        this.onDataReceived = callback;
    }
    
    /**
     * Update status message
     */
    private void updateStatus(String status) {
        runOnFxThread(() -> {
            if (!status.equals(statusProperty.get())) {
                statusProperty.set(status);
            }
        });
    }
    
    /**
     * Get connection status property (for binding to UI)
     */
    public StringProperty statusProperty() {
        return statusProperty;
    }
    
    /**
     * Get connected property (for binding to UI)
     */
    public BooleanProperty connectedProperty() {
        return connectedProperty;
    }
    
    /**
     * Get scanning property (for binding to UI)
     */
    public BooleanProperty scanningProperty() {
        return scanningProperty;
    }

    public BooleanProperty deviceDetectedProperty() {
        return deviceDetectedProperty;
    }
    
    /**
     * Check if scanner is connected
     */
    public boolean isConnected() {
        return comPort != null && comPort.isOpen();
    }

    private void setConnected(boolean connected) {
        runOnFxThread(() -> {
            if (connectedProperty.get() != connected) {
                connectedProperty.set(connected);
            }
        });
    }

    private void setScanning(boolean scanning) {
        runOnFxThread(() -> {
            if (scanningProperty.get() != scanning) {
                scanningProperty.set(scanning);
            }
        });
    }

    private void setDeviceDetected(boolean detected) {
        runOnFxThread(() -> {
            if (deviceDetectedProperty.get() != detected) {
                deviceDetectedProperty.set(detected);
            }
        });
    }

    private void runOnFxThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
    
    /**
     * Get current port name
     */
    public String getCurrentPort() {
        if (comPort != null && comPort.isOpen()) {
            return comPort.getSystemPortName();
        }
        return "None";
    }
    
    /**
     * Decode data with multiple encoding attempts
     * Tries ISO-8859-1, Windows-1252, and UTF-8 to handle special characters
     */
    String decodeData(byte[] data) {
        // Try ISO-8859-1 first (common for European characters)
        try {
            String decoded = new String(data, "ISO-8859-1");
            // Check if it contains valid characters
            if (!decoded.contains("�")) {
                return decoded;
            }
        } catch (Exception e) {
            // Fall through to next encoding
        }
        
        // Try Windows-1252 (common for Western European)
        try {
            String decoded = new String(data, "Windows-1252");
            if (!decoded.contains("�")) {
                return decoded;
            }
        } catch (Exception e) {
            // Fall through to UTF-8
        }
        
        // Default to UTF-8
        return new String(data, StandardCharsets.UTF_8);
    }
}
