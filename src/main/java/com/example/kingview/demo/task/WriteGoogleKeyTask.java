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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

// 中文：第一步：初始化高通 keymaster 环境——qseecom_sample_client v smplap64 15 1 → y → reboot，把设备清到可写 key 的状态。
// EN: Step 1: initialise the Qualcomm keymaster environment — qseecom_sample_client v smplap64 15 1 -> y -> reboot, leaving the device ready to accept a key.
public class WriteGoogleKeyTask {
    private volatile BufferedWriter adbShellwriter;
    private BlockingQueue<String> cmds = new ArrayBlockingQueue(1024);
    private List<String> history = new ArrayList();
    private volatile DataReceiveListener dataReceiver = new DataReceiveListener() {
        public void receive(String data) {
        }
    };
    private Process process;
    private volatile long revDataTime = -1L;
    private StringBuilder huntStr = new StringBuilder();

    public WriteGoogleKeyTask() {
        this.adbRoot();
        Utils.submitThread(new Runnable() {
            public void run() {
                while(true) {
                    WriteGoogleKeyTask.this.sendAdbCmdShell();
                }
            }
        });
        Utils.submitThread(new Runnable() {
            public void run() {
                WriteGoogleKeyTask.this.initAdbShell();
            }
        });
    }

    // 中文：把一条命令放入待发队列（ArrayBlockingQueue(1024)），由 sendAdbCmdShell 异步消费。
    // EN: Enqueues one command into the pending queue (ArrayBlockingQueue(1024)) consumed asynchronously by sendAdbCmdShell.
    public void addShell(String cmd) {
        try {
            System.out.println("addShell :: add the cmd ::>>>>>>> " + cmd);
            this.history.add(cmd);
            this.cmds.put(cmd);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

    }

    private void sendAdbCmdShell() {
        if (this.adbShellwriter != null) {
            try {
                String str = (String)this.cmds.take();

                try {
                    this.adbShellwriter.write(str);
                    System.out.println("sendAdbCmdShell :: send the cmd ::>>>>>>> " + str);
                    this.adbShellwriter.flush();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

    }

    private List<String> adbRoot() {
        List<String> shells = new ArrayList();
        shells.add("adb");
        shells.add("root");
        return this.sendShell(shells);
    }

    private List<String> sendShell(List<String> shells) {
        List<String> results = new ArrayList();

        try {
            ProcessBuilder builder = new ProcessBuilder(shells);
            builder.redirectErrorStream(true);
            Process process = builder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

            String line;
            while((line = reader.readLine()) != null) {
                System.out.println(line);
                results.add(line);
            }

            reader.close();
            process.waitFor();
        } catch (InterruptedException | IOException e) {
            ((Exception)e).printStackTrace();
        }

        return results;
    }

    // 中文：建立常驻 shell、启动读线程与发送线程，然后按顺序下发初始化指令并等待 reboot 回显。
    // EN: Opens the persistent shell, starts the reader and sender threads, then issues the init commands in order and waits for the reboot echo.
    private void initAdbShell() {
        try {
            ProcessBuilder builder = new ProcessBuilder(new String[]{"adb", "shell"});
            builder.redirectErrorStream(true);
            this.process = builder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(this.process.getInputStream()));
            new BufferedReader(new InputStreamReader(this.process.getErrorStream()));
            this.adbShellwriter = new BufferedWriter(new OutputStreamWriter(this.process.getOutputStream()));
            ReadThread readThread = new ReadThread(reader, "message");
            readThread.start();
            ReadThread errorThread = new ReadThread(reader, "error");
            errorThread.start();
            this.history.add("adb shell");
            this.adbShellwriter.write("qseecom_sample_client v smplap64 15 1 \n");
            this.adbShellwriter.flush();
            Thread.sleep(600L);
            this.adbShellwriter.write("y\n");
            this.adbShellwriter.flush();
            Thread.sleep(600L);
            this.adbShellwriter.write("reboot\n");
            this.adbShellwriter.flush();
            this.close();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    // 中文：结束进程与线程，供界面关闭窗口时调用。
    // EN: Shuts the process and threads down; called when the window closes.
    public void close() {
        try {
            this.adbShellwriter.close();
            this.process.waitFor();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    static class ReadThread extends Thread {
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
                    System.out.println(this.name + " :: >>>>>>>>> " + line);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

        }
    }
}
