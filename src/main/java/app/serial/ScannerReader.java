package app.serial;

import com.fazecast.jSerialComm.*;

public class ScannerReader {

    public void startScanning() {
        SerialPort comPort = selectPort();
        if (comPort == null) {
            System.out.println("No serial port available for scanner.");
            return;
        }

        configurePort(comPort);
        if (!openPort(comPort)) {
            System.out.println("Failed to open scanner port.");
            return;
        }

        addDataListener(comPort, createDataListener());
    }

    protected SerialPort[] getCommPorts() {
        return SerialPort.getCommPorts();
    }

    protected SerialPort selectPort() {
        SerialPort[] ports = getCommPorts();
        if (ports == null || ports.length == 0) {
            return null;
        }
        return ports[0];
    }

    protected void configurePort(SerialPort comPort) {
        comPort.setBaudRate(9600);
    }

    protected boolean openPort(SerialPort comPort) {
        return comPort.openPort();
    }

    protected void addDataListener(SerialPort comPort, SerialPortDataListener listener) {
        comPort.addDataListener(listener);
    }

    protected SerialPortDataListener createDataListener() {
        return new SerialPortDataListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_RECEIVED;
            }

            @Override
            public void serialEvent(SerialPortEvent event) {
                handleReceivedData(new String(event.getReceivedData()));
            }
        };
    }

    protected void handleReceivedData(String data) {
        System.out.println("Received QR data: " + data);
        // parse CSV -> save to DB
    }
}