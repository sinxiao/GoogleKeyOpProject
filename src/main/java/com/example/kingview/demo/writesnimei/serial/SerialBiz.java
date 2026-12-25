//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.example.kingview.demo.writesnimei.serial;

import com.example.kingview.demo.utils.Utils;
import com.fazecast.jSerialComm.SerialPort;
import java.util.List;

public class SerialBiz {
    private SerialPort serialPort;
    private DataRevceiverListener dataRevceiverListener;
    private volatile boolean exit = false;
    private SendDataModel sendDataModel = null;
    private String nowCmd;
    private Thread readThread = new Thread() {
        public void run() {
            if (SerialBiz.this.dataRevceiverListener != null && SerialBiz.this.serialPort != null) {
                int size = SerialBiz.this.serialPort.bytesAvailable();
                if (size == 0) {
                    size = 1024;
                }

                byte[] bufferRead = new byte[size];
                SerialBiz.this.dataRevceiverListener.sendLog("bytesAvailable :: " + size);
                SerialBiz.this.dataRevceiverListener.sendLog("开始接受监听...");
                int idx = 0;

                do {
                    try {
                        Thread.sleep(10L);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }

                    SerialBiz.this.dataRevceiverListener.sendLog("接受监听中" + idx);
                    SerialBiz.this.dataRevceiverListener.sendLog("exit:" + SerialBiz.this.exit);
                    ++idx;
                    int numRead = SerialBiz.this.serialPort.readBytes(bufferRead, (long)bufferRead.length);
                    if (numRead > 0) {
                        String revStr = new String(bufferRead, 0, numRead);
                        System.out.println("rev:: " + revStr);
                        if (SerialBiz.this.sendDataModel != null && SerialBiz.this.sendDataModel.cmd.equals(SerialBiz.this.nowCmd)) {
                            SerialBiz.this.sendDataModel.receiverListener.onReceivedData(revStr);
                        }

                        SerialBiz.this.dataRevceiverListener.sendLog("numRead:" + numRead);
                        SerialBiz.this.dataRevceiverListener.onDataReceiver(revStr);
                    } else {
                        SerialBiz.this.dataRevceiverListener.sendLog("numRead : 0");
                    }
                } while(!SerialBiz.this.exit);
            }

        }
    };

    public SerialBiz(SerialPort serialPort, DataRevceiverListener dataRevceiverListener) {
        this.serialPort = serialPort;
        this.dataRevceiverListener = dataRevceiverListener;
        Utils.submitThread(this.readThread);
    }

    public void addSendList(final List<String> cmds) {
        (new Thread(new Runnable() {
            public void run() {
                for(String cmd : cmds) {
                    SerialBiz.this.sendData(cmd);

                    try {
                        Thread.sleep(1100L);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }

            }
        })).start();
    }

    public void sendData(String data) {
        System.out.println("send data: " + data);
        if (data != null) {
            this.nowCmd = data;
            if (this.dataRevceiverListener != null) {
                this.dataRevceiverListener.sendLog("开始写入:" + data);
            }

            byte[] buffer = data.getBytes();
            int write = this.serialPort.writeBytes(buffer, (long)buffer.length);
            byte[] newLine = new byte[]{13, 10};
            this.serialPort.writeBytes(newLine, (long)newLine.length);
            if (this.dataRevceiverListener != null) {
                this.dataRevceiverListener.sendDataOk(write, data);
            }
        }

    }

    public void sendData(String cmd, ReceiverListener receiverListener) {
        this.sendDataModel = new SendDataModel(cmd, receiverListener);
        this.nowCmd = cmd;
        this.sendData(cmd);
    }

    public void close() {
        this.serialPort.closePort();
        this.exit = true;
        this.dataRevceiverListener.sendLog("串口已关闭！");
    }

    private static class SendDataModel {
        String cmd;
        ReceiverListener receiverListener;

        public SendDataModel(String cmd, ReceiverListener receiverListener) {
            this.cmd = cmd;
            this.receiverListener = receiverListener;
        }
    }

    public interface DataRevceiverListener {
        void onDataReceiver(String var1);

        void sendLog(String var1);

        void sendDataOk(int var1, String var2);
    }

    public interface ReceiverListener {
        void onReceivedData(String var1);
    }
}
