package app.serial;

import com.fazecast.jSerialComm.*;

public class ScannerReader {

    public void startScanning() {
        SerialPort[] ports = getCommPorts();
        if (ports == null || ports.length == 0) {
            System.out.println("No serial ports available for scanning.");
            return;
        }

        SerialPort comPort = ports[0]; // choose first available port

        setBaudRate(comPort, 9600);
        if (!openPort(comPort)) {
            System.out.println("Failed to open serial port: " + getSystemPortName(comPort));
            return;
        }

        addDataListener(comPort, createDataListener());
    }

    protected SerialPort[] getCommPorts() {
        return SerialPort.getCommPorts();
    }

    protected void setBaudRate(SerialPort port, int baudRate) {
        port.setBaudRate(baudRate);
    }

    protected boolean openPort(SerialPort port) {
        return port.openPort();
    }

    protected String getSystemPortName(SerialPort port) {
        return port.getSystemPortName();
    }

    protected void addDataListener(SerialPort port, SerialPortDataListener listener) {
        port.addDataListener(listener);
    }

    protected SerialPortDataListener createDataListener() {
        return new SerialPortDataListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_RECEIVED;
            }

            @Override
            public void serialEvent(SerialPortEvent event) {
                handleScannedData(new String(event.getReceivedData()));
            }
        };
    }

    protected void handleScannedData(String data) {
        System.out.println("Received QR data: " + data);
        // parse CSV → save to DB
    }
}