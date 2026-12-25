/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.task;

import com.example.kingview.demo.utils.Utils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

// 中文：设备在线检测：起 adb devices 子进程，1.8 秒内解析到非空设备行即回调 found，超时/为空回调 empty。
// EN: Device presence check: runs adb devices, reports found as soon as a non-empty device line shows up within 1.8 s, otherwise reports empty.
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
            // 中文：读线程体：命中到含设备序列号的行即触发 found 回调，否则等超时由定时器判 empty。
            // EN: Reader body: a line carrying a device serial triggers the found callback; otherwise the timer reports empty on timeout.
            public void run() {
                CheckDeviceTask.this.initAdbDevices();
            }
        });
    }

    // 中文：真正拉起子进程并按 1.8 秒窗口判定结果；两个读线程分别消费 stdout 与 stderr。
    // EN: Spawns the process and applies the 1.8 s window; two reader threads drain stdout and stderr separately.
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

    // 中文：结束子进程并关闭输入流，避免残留 adb 进程。
    // EN: Terminates the process and closes the streams so no stray adb process is left behind.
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
