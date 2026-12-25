/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.example.kingview.demo.writesnimei.serial;

import com.example.kingview.demo.utils.Utils;
import com.fazecast.jSerialComm.SerialPort;
import java.util.List;

// 中文：串口读写引擎：读线程 10ms 轮询 bytesAvailable，收到数据先分发给"当前待应答指令"的 ReceiverListener，再整体交给 UI 日志回调；写数据自动补 CRLF。
// EN: Serial engine: a reader thread polls bytesAvailable every 10 ms, routes incoming bytes first to the ReceiverListener of the pending command and then to the UI log callback; writes get CRLF appended automatically.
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

    // 中文：批量下发一串指令：后台线程顺序取出发送，指令之间留间隔，保证模组逐条应答。
    // EN: Sends a batch of commands: a background thread takes them in order with a gap between each so the module can answer one by one.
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

    // 中文：发送一条数据（自动补 CRLF），并把实际写入字节数回报给日志。
    // EN: Sends one payload (CRLF appended) and reports the written byte count to the log.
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

    // 中文：发送一条指令并登记应答接收者：读到数据时优先按这条指令派发。
    // EN: Sends one command and registers its receiver, which gets the next incoming bytes first.
    public void sendData(String cmd, ReceiverListener receiverListener) {
        this.sendDataModel = new SendDataModel(cmd, receiverListener);
        this.nowCmd = cmd;
        this.sendData(cmd);
    }

    // 中文：停读线程并关闭串口，避免端口被占用。
    // EN: Stops the reader and closes the port so it is not left occupied.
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

    // 中文：单条指令的应答回调。
    // EN: Response callback of a single command.
    public interface ReceiverListener {
        void onReceivedData(String var1);
    }
}
