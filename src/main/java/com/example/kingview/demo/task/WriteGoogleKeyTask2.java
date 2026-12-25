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

    public void close() {
        try {
            this.adbShellwriter.close();
            this.process.waitFor();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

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
