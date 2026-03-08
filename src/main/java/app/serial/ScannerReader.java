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
                // TODO: Implement data parsing and saving to DB
                // String data = new String(event.getReceivedData());
                // parse CSV → save to DB
            }
        });
    }
}