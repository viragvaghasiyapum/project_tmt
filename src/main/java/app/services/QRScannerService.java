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
    
    private static QRScannerService instance;
    
    private SerialPort comPort;
    private final StringProperty statusProperty = new SimpleStringProperty("Disconnected");
    private final BooleanProperty connectedProperty = new SimpleBooleanProperty(false);
    private final BooleanProperty scanningProperty = new SimpleBooleanProperty(false);
    
    private Consumer<String> onDataReceived;
    private StringBuilder dataBuffer = new StringBuilder();
    
    protected QRScannerService() {}
    
    public static QRScannerService getInstance() {
        if (instance == null) {
            instance = new QRScannerService();
        }
        return instance;
    }
    
    /**
     * Get list of available COM ports
     */
    public List<String> getAvailablePorts() {
        List<String> ports = new ArrayList<>();
        SerialPort[] serialPorts = getSerialPorts();
        
        for (SerialPort port : serialPorts) {
            ports.add(getSystemPortName(port) + " - " + getDescriptivePortName(port));
        }
        
        if (ports.isEmpty()) {
            ports.add("No serial ports detected");
        }
        
        return ports;
    }
    
    /**
     * Connect to QR scanner on specified port
     */
    public boolean connect(String portName) {
        try {
            // If already connected, disconnect first
            if (comPort != null && isPortOpen(comPort)) {
                disconnect();
            }
            
            // Extract port name if formatted
            if (portName.contains(" - ")) {
                portName = portName.split(" - ")[0];
            }
            
            // Find and open port
            SerialPort[] ports = getSerialPorts();
            for (SerialPort port : ports) {
                if (getSystemPortName(port).equals(portName)) {
                    comPort = port;
                    break;
                }
            }
            
            if (comPort == null) {
                updateStatus("Port not found: " + portName);
                return false;
            }
            
            // Configure port
            setBaudRate(comPort, 9600);
            setNumDataBits(comPort, 8);
            setNumStopBits(comPort, SerialPort.ONE_STOP_BIT);
            setParity(comPort, SerialPort.NO_PARITY);
            setComPortTimeouts(comPort, SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0);
            
            // Open port
            if (!openPort(comPort)) {
                updateStatus("Failed to open port: " + portName);
                return false;
            }
            
            // Add data listener
            addDataListener(comPort, createDataListener());
            
            updateStatus("Connected to " + portName);
            connectedProperty.set(true);
            
            return true;
            
        } catch (Exception e) {
            updateStatus("Error: " + e.getMessage());
            LogManager.logSystemError("QR Scanner connection error", e);
            return false;
        }
    }
    
    /**
     * Disconnect from QR scanner
     */
    public void disconnect() {
        if (comPort != null && isPortOpen(comPort)) {
            removeDataListener(comPort);
            closePort(comPort);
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
        runOnFxThread(() -> {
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
                runOnFxThread(() -> {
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

    protected SerialPort[] getSerialPorts() {
        return SerialPort.getCommPorts();
    }

    protected String getSystemPortName(SerialPort port) {
        return port.getSystemPortName();
    }

    protected String getDescriptivePortName(SerialPort port) {
        return port.getDescriptivePortName();
    }

    protected void setBaudRate(SerialPort port, int baudRate) {
        port.setBaudRate(baudRate);
    }

    protected void setNumDataBits(SerialPort port, int bits) {
        port.setNumDataBits(bits);
    }

    protected void setNumStopBits(SerialPort port, int stopBits) {
        port.setNumStopBits(stopBits);
    }

    protected void setParity(SerialPort port, int parity) {
        port.setParity(parity);
    }

    protected void setComPortTimeouts(SerialPort port, int mode, int readTimeout, int writeTimeout) {
        port.setComPortTimeouts(mode, readTimeout, writeTimeout);
    }

    protected boolean openPort(SerialPort port) {
        return port.openPort();
    }

    protected boolean isPortOpen(SerialPort port) {
        return port.isOpen();
    }

    protected void addDataListener(SerialPort port, SerialPortDataListener listener) {
        port.addDataListener(listener);
    }

    protected void removeDataListener(SerialPort port) {
        port.removeDataListener();
    }

    protected void closePort(SerialPort port) {
        port.closePort();
    }

    protected SerialPortDataListener createDataListener() {
        return new SerialPortDataListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_RECEIVED;
            }

            @Override
            public void serialEvent(SerialPortEvent event) {
                handleDataReceived(event.getReceivedData());
            }
        };
    }

    protected void runOnFxThread(Runnable action) {
        Platform.runLater(action);
    }
    
    /**
     * Update status message
     */
    private void updateStatus(String status) {
        runOnFxThread(() -> statusProperty.set(status));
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
        return comPort != null && isPortOpen(comPort);
    }
    
    /**
     * Get current port name
     */
    public String getCurrentPort() {
        if (comPort != null && isPortOpen(comPort)) {
            return getSystemPortName(comPort);
        }
        return "None";
    }
    
    /**
     * Decode data with multiple encoding attempts
     * Tries ISO-8859-1, Windows-1252, and UTF-8 to handle special characters
     */
    private String decodeData(byte[] data) {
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

