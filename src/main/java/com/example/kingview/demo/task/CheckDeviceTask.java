package com.example.kingview.demo.task;

import com.example.kingview.demo.utils.Utils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

public class CheckDeviceTask {
    private volatile BufferedWriter adbShellwriter;
    private DataReceiveListener dataReceiveListener;
    private volatile boolean find = false;
    private volatile FindDeviceCallback findDeviceCallback;
    private StringBuilder stringBuilder = new StringBuilder();
    private Process process;

    public CheckDeviceTask(final FindDeviceCallback findDeviceCallback) {
        this.findDeviceCallback = findDeviceCallback;
        this.dataReceiveListener = new DataReceiveListener() {
            public void receive(String data) {
                CheckDeviceTask.this.stringBuilder.append(data).append("\n");
                String remain = CheckDeviceTask.this.stringBuilder.toString().replaceAll("List of devices attached", "");
                if (remain.trim().length() > 4) {
                    CheckDeviceTask.this.find = true;
                    findDeviceCallback.found(CheckDeviceTask.this.stringBuilder.toString());
                }

            }
        };
        Utils.submitThread(new Runnable() {
            public void run() {
                CheckDeviceTask.this.initAdbDevices();
            }
        });
    }

    private void initAdbDevices() {
        try {
            ProcessBuilder builder = new ProcessBuilder(new String[]{"adb", "devices"});
            builder.redirectErrorStream(true);
            this.process = builder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(this.process.getInputStream()));
            BufferedReader errorReader = new BufferedReader(new InputStreamReader(this.process.getErrorStream()));
            this.adbShellwriter = new BufferedWriter(new OutputStreamWriter(this.process.getOutputStream()));
            ReadThread readThread = new ReadThread(reader, "message");
            readThread.start();
            ReadThread errorThread = new ReadThread(errorReader, "error");
            errorThread.start();
            Thread.sleep(1800L);
            this.close();
            if (this.findDeviceCallback != null && !this.find) {
                this.findDeviceCallback.empty();
            }
        } catch (IOException e) {
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    public void close() {
        try {
            this.adbShellwriter.close();
            this.process.waitFor();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    class ReadThread extends Thread {
        private BufferedReader reader;
        private String name = "";

        public ReadThread(BufferedReader reader, String name) {
            this.reader = reader;
            this.name = name;
        }

        public void run() {
            String line = "";

            try {
                while((line = this.reader.readLine()) != null) {
                    System.out.println("name :: >>>>>>>>> " + line);
                    CheckDeviceTask.this.dataReceiveListener.receive(line);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

        }
    }

    public interface FindDeviceCallback {
        void found(String var1);

        void empty();
    }
}
