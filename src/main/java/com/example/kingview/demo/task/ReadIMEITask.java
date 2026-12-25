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
