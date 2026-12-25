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
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

// 中文：第二步：按 IMEI 三级退化选出 key → 生成 {deviceId}_keymaster_keybox.xml → push → LD_LIBRARY_PATH=/vendor/lib64/hw KmInstallKeybox → 按回显判定 → 成功拉起高通产测页。
// EN: Step 2: pick a key by IMEI with three-level fallback -> emit {deviceId}_keymaster_keybox.xml -> push -> LD_LIBRARY_PATH=/vendor/lib64/hw KmInstallKeybox -> judge by echo -> launch the Qualcomm factory page on success.
public class WriteGoogleKeyTask2 {
    private volatile BufferedWriter adbShellwriter;
    private BlockingQueue<String> cmds = new ArrayBlockingQueue(1024);
    private List<String> history = new ArrayList();
    private String[] names = new String[]{"Brand", "Device", "Product", "SerialNum", "Manufacturer", "Model", "Imei", "Meid", "myDeviceID"};
    private volatile DataReceiveListener doneReceive;
    private String imei;
    private String deviceID = "";
    private boolean writeOk = true;
    private volatile DataReceiveListener dataReceiver = new DataReceiveListener() {
        public void receive(String data) {
            if (data.contains("InstallKeybox Failed!")) {
                WriteGoogleKeyTask2.this.writeOk = false;
                WriteGoogleKeyTask2.this.doneReceive.receive("fail");
                Utils.googleKeywriteFail(WriteGoogleKeyTask2.this.device);
            } else if (data.contains("InstallKeybox is done!")) {
                WriteGoogleKeyTask2.this.writeOk = true;
                Utils.googleKeywriteOk(WriteGoogleKeyTask2.this.device);
                WriteGoogleKeyTask2.this.doneReceive.receive("");
            }

            if (data.contains(":")) {
                String[] spl = data.split(":");
                if (spl.length > 1) {
                    String k = spl[0].trim();
                    String v = spl[1].trim();
                    if ("Brand".equals(k)) {
                        WriteGoogleKeyTask2.this.device.brand = v;
                    } else if ("Device".equals(k)) {
                        WriteGoogleKeyTask2.this.device.device = v;
                    } else if ("Imei".equals(k)) {
                        WriteGoogleKeyTask2.this.device.imei = v;
                    } else if ("Meid".equals(k)) {
                        WriteGoogleKeyTask2.this.device.meid = k;
                    } else if ("myDeviceID".equals(k)) {
                        WriteGoogleKeyTask2.this.device.myDeviceID = v;
                    } else if ("SerialNum".equals(k)) {
                        WriteGoogleKeyTask2.this.device.serialNum = v;
                    }
                }
            }

        }
    };
    private HashSet<String> nameSet = new HashSet();
    private Device device;
    private Process process;
    private volatile long revDataTime = -1L;
    private StringBuilder huntStr = new StringBuilder();

    public Device getDevice() {
        return this.device;
    }

    public WriteGoogleKeyTask2(String imei, DataReceiveListener doneReceive) {
        this.imei = imei;
        this.doneReceive = doneReceive;

        for(String v : this.names) {
            this.nameSet.add(v);
        }

        this.device = new Device();
        Utils.submitThread(new Runnable() {
            public void run() {
                while(true) {
                    WriteGoogleKeyTask2.this.sendAdbCmdShell();
                }
            }
        });
        Utils.submitThread(new Runnable() {
            public void run() {
                WriteGoogleKeyTask2.this.adbRoot();
                WriteGoogleKeyTask2.this.initAdbShell();
            }
        });
    }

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

    // 中文：成功后调用 am start 拉起 com.qualcomm.qti.kvcittest/.GoogleKeyWriteOkActvity，让产测页显示通过。
    // EN: On success fires am start for com.qualcomm.qti.kvcittest/.GoogleKeyWriteOkActvity so the factory page shows a pass.
    private List<String> googleKeyWriteOk() {
        List<String> shells = new ArrayList();
        shells.add("adb");
        shells.add("shell");
        shells.add("am");
        shells.add("start");
        shells.add("-n");
        shells.add("com.qualcomm.qti.kvcittest/.GoogleKeyWriteOkActvity");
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

    // 中文：写 key 主流程：初始化 shell → 选 key 出文件 → 解析 deviceId → push 到 /data/keymaster_keybox.xml → 执行 KmInstallKeybox 并等 done!/Failed! 回显。
    // EN: Main write flow: open the shell -> select a key and emit the file -> derive the deviceId -> push to /data/keymaster_keybox.xml -> run KmInstallKeybox and wait for done!/Failed!.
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
            this.history.add("adb shell");
            this.adbShellwriter.write("qseecom_sample_client v smplap64 14 1\n");
            this.adbShellwriter.flush();
            Thread.sleep(600L);
            this.adbShellwriter.write("1\n");
            this.adbShellwriter.flush();
            Thread.sleep(600L);
            File file = Utils.genGoogleKeyFile(this.imei);
            String deviceId = file.getName().split("_")[0];
            this.deviceID = deviceId;
            this.device.myDeviceID = deviceId;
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
            Thread.sleep(2800L);
            System.out.println(" writeOk ========================== " + this.writeOk);
            if (this.writeOk) {
                this.googleKeyWriteOk();
            }

            this.close();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    // 中文：关闭 shell 进程、队列与线程，避免 adb 通道泄漏。
    // EN: Closes the shell process, queue and threads so the adb channel does not leak.
    public void close() {
        try {
            this.adbShellwriter.close();
            this.process.waitFor();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    // 中文：设备参数容器：Brand、Device、Product、SerialNum、Manufacturer、Model、Imei、Meid、myDeviceID，供界面拼提示语与入库。
    // EN: Device parameter holder: Brand, Device, Product, SerialNum, Manufacturer, Model, Imei, Meid and myDeviceID, used by the UI for tips and by the DB write.
    public static class Device {
        String brand;
        String device;
        String product;
        String serialNum;
        String manufacturer;
        String model;
        String imei;
        String meid;
        String myDeviceID;

        public String getBrand() {
            return this.brand;
        }

        public void setBrand(String brand) {
            this.brand = brand;
        }

        public String getDevice() {
            return this.device;
        }

        public void setDevice(String device) {
            this.device = device;
        }

        public String getProduct() {
            return this.product;
        }

        public void setProduct(String product) {
            this.product = product;
        }

        public String getSerialNum() {
            return this.serialNum;
        }

        public void setSerialNum(String serialNum) {
            this.serialNum = serialNum;
        }

        public String getManufacturer() {
            return this.manufacturer;
        }

        public void setManufacturer(String manufacturer) {
            this.manufacturer = manufacturer;
        }

        public String getModel() {
            return this.model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public String getImei() {
            return this.imei;
        }

        public void setImei(String imei) {
            this.imei = imei;
        }

        public String getMeid() {
            return this.meid;
        }

        public void setMeid(String meid) {
            this.meid = meid;
        }

        public String getMyDeviceID() {
            return this.myDeviceID;
        }

        public void setMyDeviceID(String myDeviceID) {
            this.myDeviceID = myDeviceID;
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
                    if (WriteGoogleKeyTask2.this.dataReceiver != null) {
                        WriteGoogleKeyTask2.this.dataReceiver.receive(line);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

        }
    }
}
