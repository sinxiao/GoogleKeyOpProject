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

package com.example.kingview.demo.task;

import com.example.kingview.demo.utils.Utils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

// 中文：读取设备测试参数：adb root → 常驻 adb shell → qseecom_sample_client v smplap64 14 1 → push 临时 keybox → KmInstallKeybox，从回显里解析 Brand/Device/Imei/Meid/myDeviceID/SerialNum。
// EN: Reads device parameters: adb root -> persistent adb shell -> qseecom_sample_client v smplap64 14 1 -> push a temp keybox -> KmInstallKeybox, then parses Brand/Device/Imei/Meid/myDeviceID/SerialNum from the echo.
public class ReadIMEITask {
    private volatile BufferedWriter adbShellwriter;
    private volatile DataReceiveListener doneReceive;
    private BlockingQueue<String> cmds = new ArrayBlockingQueue(1024);
    private volatile boolean writeOk = false;
    private WriteGoogleKeyTask2.Device device;
    private volatile DataReceiveListener dataReceiver = new DataReceiveListener() {
        public void receive(String data) {
            if (data.contains("InstallKeybox Failed!")) {
                ReadIMEITask.this.writeOk = false;
                ReadIMEITask.this.doneReceive.receive("fail");
            } else if (data.contains("InstallKeybox is done!")) {
                ReadIMEITask.this.writeOk = true;
            }

            if (data.contains(":")) {
                String[] spl = data.split(":");
                if (spl.length > 1) {
                    String k = spl[0].trim();
                    String v = spl[1].trim();
                    if ("Brand".equals(k)) {
                        ReadIMEITask.this.device.brand = v;
                    } else if ("Device".equals(k)) {
                        ReadIMEITask.this.device.device = v;
                    } else if ("Imei".equals(k)) {
                        ReadIMEITask.this.device.imei = v;
                    } else if ("Meid".equals(k)) {
                        ReadIMEITask.this.device.meid = k;
                    } else if ("myDeviceID".equals(k)) {
                        ReadIMEITask.this.device.myDeviceID = v;
                    } else if ("SerialNum".equals(k)) {
                        ReadIMEITask.this.device.serialNum = v;
                    }
                }
            }

        }
    };
    private Process process;

    public WriteGoogleKeyTask2.Device getDevice() {
        return this.device;
    }

    public ReadIMEITask(DataReceiveListener doneReceive) {
        this.doneReceive = doneReceive;
        this.device = new WriteGoogleKeyTask2.Device();
        Utils.submitThread(new Runnable() {
            // 中文：读线程体：把设备回显按行分发给解析逻辑（六项参数），同时打印到控制台便于现场排查。
            // EN: Reader body: dispatches device echo line by line to the parser (six parameters) and mirrors it to the console for on-site debugging.
            public void run() {
                while(true) {
                    ReadIMEITask.this.sendAdbCmdShell();
                }
            }
        });
        Utils.submitThread(new Runnable() {
            public void run() {
                ReadIMEITask.this.adbRoot();
                ReadIMEITask.this.initAdbShell();
            }
        });
    }

    // 中文：整个读取流程的编排：依次下发 root、qseecom 探针、push 临时文件、安装 keybox，再逐条指令等待并解析回显。
    // EN: Orchestrates the whole read: root, the qseecom probe, pushing the temp file, installing the keybox, then waiting for and parsing each echo.
    private void initAdbShell() {
        try {
            ProcessBuilder builder = new ProcessBuilder(new String[]{"adb", "shell"});
            builder.redirectErrorStream(true);
            this.process = builder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(this.process.getInputStream()));
            BufferedReader errorReader = new BufferedReader(new InputStreamReader(this.process.getErrorStream()));
            this.adbShellwriter = new BufferedWriter(new OutputStreamWriter(this.process.getOutputStream()));
            ReadThread readThread = new ReadThread(reader, "message");
            readThread.start();
            ReadThread errorThread = new ReadThread(errorReader, "error");
            errorThread.start();
            this.adbShellwriter.write("qseecom_sample_client v smplap64 14 1\n");
            this.adbShellwriter.flush();
            Thread.sleep(600L);
            this.adbShellwriter.write("1\n");
            this.adbShellwriter.flush();
            Thread.sleep(600L);
            File file = Utils.genTempGoogleKeyFile();
            String deviceId = file.getName().split("_")[0];
            String apath = file.getAbsolutePath();
            System.out.println("apath >>>> " + apath);
            String push = "adb push " + apath + " /data/keymaster_keybox.xml";
            String[] pushs = push.split(" ");
            List<String> cmds = new ArrayList();

            for(String v : pushs) {
                cmds.add(v);
            }

            this.sendShell(cmds);
            Thread.sleep(600L);
            this.adbShellwriter.write("LD_LIBRARY_PATH=/vendor/lib64/hw KmInstallKeybox /data/keymaster_keybox.xml " + deviceId + " true\n");
            this.adbShellwriter.flush();
            Thread.sleep(800L);
            System.out.println(" writeOk ========================== " + this.writeOk);
            this.close();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    // 中文：指令队列消费者：从阻塞队列 take() 一条 shell 指令写入进程 stdin 并 flush，保证下发顺序与调用顺序一致。
    // EN: Queue consumer: takes one shell command at a time from the blocking queue, writes it to stdin and flushes, keeping the order identical to the call order.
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

    // 中文：先执行 adb root 拿 root 权限；返回的命令列表会被 sendShell 串行执行。
    // EN: Runs adb root first; the returned command list is executed serially by sendShell.
    private List<String> adbRoot() {
        List<String> shells = new ArrayList();
        shells.add("adb");
        shells.add("root");
        return this.sendShell(shells);
    }

    // 中文：串行执行一组命令并收集回显；本类用它做 push / 安装等一次性动作。
    // EN: Executes a batch of commands serially and collects the echo; used here for one-shot actions such as push and install.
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

    // 中文：关闭常驻 shell 与读线程，释放 adb 进程。
    // EN: Closes the persistent shell and reader threads, releasing the adb process.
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
                    System.out.println(this.name + " :: >>>>>>>>> " + line);
                    if (ReadIMEITask.this.dataReceiver != null) {
                        ReadIMEITask.this.dataReceiver.receive(line);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

        }
    }
}
