package app.services;

import app.config.LogManager;
import com.fazecast.jSerialComm.*;
import javafx.application.Platform;
import javafx.beans.property.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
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
    
    private SerialPort comPort;
    private final StringProperty statusProperty = new SimpleStringProperty("Disconnected");
    private final BooleanProperty connectedProperty = new SimpleBooleanProperty(false);
    private final BooleanProperty scanningProperty = new SimpleBooleanProperty(false);
    
    private Consumer<String> onDataReceived;
    private StringBuilder dataBuffer = new StringBuilder();
    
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

    static boolean isPlaceholderPortLabel(String portLabel) {
        return portLabel != null && portLabel.startsWith("No serial ports detected");
    }
    
    /**
     * Connect to QR scanner on specified port
     */
    public boolean connect(String portName) {
        try {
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
                connectedProperty.set(false);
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
                connectedProperty.set(false);
                comPort = null;
                return false;
            }
            
            // Add data listener
            comPort.addDataListener(new SerialPortDataListener() {
                @Override
                public int getListeningEvents() {
                    return SerialPort.LISTENING_EVENT_DATA_RECEIVED;
                }
                
                @Override
                public void serialEvent(SerialPortEvent event) {
                    handleDataReceived(event.getReceivedData());
                }
            });
            
            updateStatus("Connected to " + portName);
            connectedProperty.set(true);
            
            return true;
            
        } catch (Exception e) {
            updateStatus("Error: " + e.getMessage());
            connectedProperty.set(false);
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
    public void disconnect() {
        if (comPort != null && comPort.isOpen()) {
            comPort.removeDataListener();
            comPort.closePort();
            comPort = null;
            
            updateStatus("Disconnected");
            connectedProperty.set(false);
            scanningProperty.set(false);
        }
    }
    
    /**
     * Handle received data from scanner
     */
    private void handleDataReceived(byte[] data) {
        Platform.runLater(() -> {
            scanningProperty.set(true);
            updateStatus("Scanning...");
        });
        
        // Try multiple encodings to handle special characters
        String receivedData = decodeData(data);
        dataBuffer.append(receivedData);
        
        // Check for end of data (newline or carriage return)
        String bufferContent = dataBuffer.toString();
        if (bufferContent.contains("\n") || bufferContent.contains("\r")) {
            // Complete data received
            String completeData = bufferContent.trim();
            dataBuffer.setLength(0); // Clear buffer
            
            // Notify listener on JavaFX thread
            if (onDataReceived != null) {
                Platform.runLater(() -> {
                    onDataReceived.accept(completeData);
                    scanningProperty.set(false);
                    updateStatus("Ready");
                });
            }
        }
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
        Platform.runLater(() -> statusProperty.set(status));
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
    
    /**
     * Check if scanner is connected
     */
    public boolean isConnected() {
        return comPort != null && comPort.isOpen();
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

