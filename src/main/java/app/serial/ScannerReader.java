package app.serial;

import com.fazecast.jSerialComm.*;

public class ScannerReader {

    public void startScanning() {
        SerialPort comPort = SerialPort.getCommPorts()[0]; // choose correct port

        comPort.setBaudRate(9600);
        comPort.openPort();

        comPort.addDataListener(new SerialPortDataListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_RECEIVED;
            }

            @Override
            public void serialEvent(SerialPortEvent event) {
                String data = new String(event.getReceivedData());
                System.out.println("Received QR data: " + data);
                // parse CSV → save to DB
            }
        });
    }
}