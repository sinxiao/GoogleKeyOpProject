package com.example.kingview.demo.utils;

import com.example.kingview.demo.bean.Device;
import com.example.kingview.demo.bean.GoogleKey;
import com.example.kingview.demo.loading.LoadingPanel;
import com.example.kingview.demo.task.WriteGoogleKeyTask2;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.jdbc.JdbcConnectionSource;
import com.j256.ormlite.support.ConnectionSource;
import com.j256.ormlite.table.TableUtils;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javafx.concurrent.Task;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamReader;

public class Utils {
    private static final boolean upgrade = false;

    private static ExecutorService executor;

    static {
        initDatabase();
    }

    public static Task<Void> parseGoogleKeyAndSaveTask(final LoadingPanel loading, final File file) {
        return new Task<Void>() {
            protected Void call() throws Exception {
                if (file.canRead())
                    try {
                        BufferedReader reader = new BufferedReader(new FileReader(file));
                        try {
                            StringBuilder stringBuilder = new StringBuilder();
                            String line = "";
                            do {
                                line = reader.readLine();
                                if (line == null)
                                    continue;
                                stringBuilder.append(line);
                            } while (line != null);
                            String xml = stringBuilder.toString();
                            boolean check = (xml.contains("DeviceID") && xml.contains("Keybox"));
                            if (!check) {
                                updateMessage("");
                                showCloseBtn();
                                return null;
                            }
                            String[] keys = xml.split("<Keybox");
                            int total = keys.length - 1;
                            int index = 0;
                            System.out.println(" the length >>>>>> " + keys.length);
                            for (String v : keys) {
                                if (isCancelled())
                                    break;
                                if (v.contains("DeviceID")) {
                                    index++;
                                    String dStr = "DeviceID=\"";
                                    int start = v.indexOf(dStr);
                                    String deviceId = v.substring(start + dStr.length(), start + dStr.length() + 14);
                                    String vv = "<Keybox" + v;
                                    GoogleKey googleKey = new GoogleKey();
                                    if (Utils.googleKeysDao == null)
                                        Utils.initDatabase();
                                    int id = 0;
                                    try {
                                        id = Utils.googleKeysDao.queryForAll().size() + 1;
                                    } catch (SQLException e) {
                                        e.printStackTrace();
                                    }
                                    googleKey.setId(Integer.valueOf(id));
                                    googleKey.setKeyStr(vv);
                                    googleKey.setStatus(0);
                                    googleKey.setDeviceId(deviceId);
                                    System.out.println("deviceId >>> " + deviceId);
                                    System.out.println("key >>> " + vv);
                                    HashMap<String, Object> map = new HashMap<>();
                                    try {
                                        map.put("deviceId", deviceId);
                                        List<GoogleKey> skeys = Utils.googleKeysDao.queryForFieldValues(map);
                                        if (skeys.size() == 0) {
                                            Utils.googleKeysDao.create(googleKey);
                                            System.out.println("key create ok");
                                        } else {
                                            System.out.println("========  find same deviceKeys ID .. ");
                                        }
                                    } catch (SQLException e) {
                                        e.printStackTrace();
                                        Utils.googleKeysDao = null;
                                        Utils.initDatabase();
                                        if (isCancelled())
                                            break;
                                    }
                                    updateMessage("" + index + ":" + total);
                                }
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    } catch (FileNotFoundException e) {
                        e.printStackTrace();
                    }
                return null;
            }

            private void showCloseBtn() {
                loading.showClose();
            }

            protected void updateMessage(String message) {
                loading.showMessage(message);
            }
        };
    }

    public static void googleKeyWriteSucess(String myDeviceID) {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put("deviceId", myDeviceID);
        try {
            if (googleKeysDao == null)
                initDatabase();
            List<GoogleKey> list = googleKeysDao.queryForFieldValues(filter);
            GoogleKey googleKey = list.stream().findFirst().get();
            googleKey.setStatus(1);
            googleKeysDao.update(googleKey);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void googleKeywriteOk(WriteGoogleKeyTask2.Device device) {
        googleKeyWriteSucess(device.getMyDeviceID());
        Device deviceKey = new Device();
        deviceKey.setDeviceId(device.getMyDeviceID());
        deviceKey.setImei(device.getImei());
        deviceKey.setSn(device.getImei());
        deviceKey.setSn(device.getSerialNum());
        deviceKey.setInitDate((new Date()).toString());
        try {
            int id = 0;
            try {
                id = deviceDao.queryForAll().size() + 1;
            } catch (SQLException e) {
                e.printStackTrace();
            }
            deviceKey.setId(Integer.valueOf(id));
            deviceDao.create(deviceKey);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void googleKeywriteFail(WriteGoogleKeyTask2.Device device) {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put("deviceId", device.getMyDeviceID());
        try {
            if (googleKeysDao == null)
                initDatabase();
            List<GoogleKey> list = googleKeysDao.queryForFieldValues(filter);
            GoogleKey googleKey = list.stream().findFirst().get();
            googleKey.setStatus(0);
            googleKeysDao.update(googleKey);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static GoogleKey findGoogkeyById(int id) {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put("id", Integer.valueOf(id));
        try {
            if (googleKeysDao == null)
                initDatabase();
            List<GoogleKey> list = googleKeysDao.queryForFieldValues(filter);
            if (list.size() > 0)
                return list.get(0);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static int updateGoogleKey(int id, int status) {
        GoogleKey googleKey = findGoogkeyById(id);
        if (googleKey != null) {
            googleKey.setStatus(status);
            try {
                int bl = googleKeysDao.update(googleKey);
                System.out.println("update is  :: " + bl);
                return bl;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static void submitThread(Runnable task) {
        if (executor == null)
            executor = Executors.newFixedThreadPool(36);
        executor.submit(task);
    }

    public static List<GoogleKey> searchTheGoogleKeyByDeviceId(String deviceId) {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put("deviceId", deviceId);
        try {
            List<GoogleKey> keys = googleKeysDao.queryForFieldValues(filter);
            return keys;
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static List<GoogleKey> searchTheGoogleKeyByPage(int page, long count, int status) {
        if (googleKeysDao == null)
            initDatabase();
        long start = (page - 1) * count;
        List<GoogleKey> googleKeys = new ArrayList<>();
        try {
            googleKeys = googleKeysDao.queryBuilder().limit(Long.valueOf(start)).offset(Long.valueOf(count)).where().eq("status", Integer.valueOf(status)).query();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return googleKeys;
    }

    public static List<GoogleKey> searchTheGoogleKeyByPage(int page, long count) {
        if (googleKeysDao == null)
            initDatabase();
        long start = (page - 1) * count;
        List<GoogleKey> googleKeys = new ArrayList<>();
        try {
            System.out.println("start: " + start);
            System.out.println("count: " + count);
            googleKeys = googleKeysDao.queryForAll().subList((int)start, (int)(start + count));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return googleKeys;
    }

    private static GoogleKey getGoogleKeyByIMEI(String imei) {
        try {
            HashMap<String, Object> filter = new HashMap<>();
            filter.put("status", Integer.valueOf(0));
            filter.put("deviceId", imei);
            if (googleKeysDao == null)
                initDatabase();
            List<GoogleKey> keys = googleKeysDao.queryForFieldValues(filter);
            GoogleKey key = null;
            System.out.println("the keys size :: " + keys.size());
            if (keys.size() > 0)
                key = keys.stream().findFirst().get();
            return key;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static GoogleKey getGoogleKeyRandom() {
        try {
            HashMap<String, Object> filter = new HashMap<>();
            filter.put("status", Integer.valueOf(0));
            if (googleKeysDao == null)
                initDatabase();
            List<GoogleKey> keys = googleKeysDao.queryForFieldValues(filter);
            GoogleKey key = null;
            System.out.println("the keys size :: " + keys.size());
            if (keys.size() > 0)
                key = keys.stream().findFirst().get();
            return key;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static File genGoogleKeyFile(String imei) {
        String old = imei;
        if (imei.length() == 15)
            imei = imei.substring(0, 8) + imei.substring(0, 8);
        try {
            GoogleKey key = getGoogleKeyByIMEI(imei);
            if (key == null)
                imei = old.substring(0, 8) + "0" + old.substring(0, 8);
            key = getGoogleKeyByIMEI(imei);
            if (key == null)
                key = getGoogleKeyRandom();
            key.setStatus(2);
            googleKeysDao.update(key);
            try {
                File file = new File(key.getDeviceId() + "_keymaster_keybox.xml");
                FileWriter writer = new FileWriter(file);
                writer.write("<?xml version=\"1.0\"?>\n");
                writer.write("<AndroidAttestation>\n");
                writer.write("<NumberOfKeyboxes>1</NumberOfKeyboxes>\n");
                String keyStr = key.getKeyStr().replaceAll("-----BEGIN EC PRIVATE KEY-----", "\n-----BEGIN EC PRIVATE KEY-----\n");
                keyStr = keyStr.replaceAll("-----END EC PRIVATE KEY-----", "\n-----END EC PRIVATE KEY-----\n");
                keyStr = keyStr.replaceAll("-----BEGIN CERTIFICATE-----", "\n-----BEGIN CERTIFICATE-----\n");
                keyStr = keyStr.replaceAll("-----END CERTIFICATE-----", "\n-----END CERTIFICATE-----\n");
                keyStr = keyStr.replaceAll("-----BEGIN RSA PRIVATE KEY-----", "\n-----BEGIN RSA PRIVATE KEY-----\n");
                keyStr = keyStr.replaceAll("-----END RSA PRIVATE KEY-----", "\n-----END RSA PRIVATE KEY-----\n");
                writer.write(keyStr + "\n");
                writer.write("</AndroidAttestation>\n");
                writer.flush();
                writer.close();
                return file;
            } catch (IOException e) {
                e.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static File genTempGoogleKeyFile() {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put("status", Integer.valueOf(0));
        try {
            if (googleKeysDao == null)
                initDatabase();
            List<GoogleKey> keys = googleKeysDao.queryForFieldValues(filter);
            GoogleKey key = keys.stream().findFirst().get();
            try {
                File file = new File(key.getDeviceId() + "_keymaster_keybox.xml");
                FileWriter writer = new FileWriter(file);
                writer.write("<?xml version=\"1.0\"?>\n");
                writer.write("<AndroidAttestation>\n");
                writer.write("<NumberOfKeyboxes>1</NumberOfKeyboxes>\n");
                String keyStr = key.getKeyStr().replaceAll("-----BEGIN EC PRIVATE KEY-----", "\n-----BEGIN EC PRIVATE KEY-----\n");
                keyStr = keyStr.replaceAll("-----END EC PRIVATE KEY-----", "\n-----END EC PRIVATE KEY-----\n");
                keyStr = keyStr.replaceAll("-----BEGIN CERTIFICATE-----", "\n-----BEGIN CERTIFICATE-----\n");
                keyStr = keyStr.replaceAll("-----END CERTIFICATE-----", "\n-----END CERTIFICATE-----\n");
                keyStr = keyStr.replaceAll("-----BEGIN RSA PRIVATE KEY-----", "\n-----BEGIN RSA PRIVATE KEY-----\n");
                keyStr = keyStr.replaceAll("-----END RSA PRIVATE KEY-----", "\n-----END RSA PRIVATE KEY-----\n");
                writer.write(keyStr + "\n");
                writer.write("</AndroidAttestation>\n");
                writer.flush();
                writer.close();
                return file;
            } catch (IOException e) {
                e.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static void summitCallable(Callable<String> background, Result result) {
        if (executor == null)
            executor = Executors.newFixedThreadPool(18);
        Future<String> future = executor.submit(background);
        try {
            if (((String)future.get()).equals("0")) {
                result.sucess("");
            } else {
                result.fail("");
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        } catch (ExecutionException e) {
            e.printStackTrace();
        }
    }

    public static volatile Dao<GoogleKey, Integer> googleKeysDao = null;

    public static volatile Dao<Device, Integer> deviceDao = null;

    private static JdbcConnectionSource jdbcConnectionSource;

    public static void initDatabase() {
        try {
            if (googleKeysDao == null || deviceDao == null) {
                String currentClassPath = (new File("")).getAbsolutePath();
                System.out.println("currentClassPath =======>>>>   " + currentClassPath);
                String databaseUrl = "jdbc:h2:" + currentClassPath + "/data_key.db";
                System.out.println(" databaseUrl =======>>>>   " + databaseUrl);
                try {
                    jdbcConnectionSource = new JdbcConnectionSource(databaseUrl);
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (googleKeysDao == null) {
                try {
                    googleKeysDao = DaoManager.createDao((ConnectionSource)jdbcConnectionSource, GoogleKey.class);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                TableUtils.createTableIfNotExists((ConnectionSource)jdbcConnectionSource, GoogleKey.class);
                googleKeysDao = DaoManager.createDao((ConnectionSource)jdbcConnectionSource, GoogleKey.class);
            }
            if (deviceDao == null) {
                try {
                    deviceDao = DaoManager.createDao((ConnectionSource)jdbcConnectionSource, Device.class);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                TableUtils.createTableIfNotExists((ConnectionSource)jdbcConnectionSource, Device.class);
                deviceDao = DaoManager.createDao((ConnectionSource)jdbcConnectionSource, Device.class);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public static List<String> executeAdbShell() {
        ProcessBuilder processBuilder = new ProcessBuilder(new String[0]);
        List<String> command = Arrays.asList(new String[] { "adb", "devices" });
        processBuilder.command(command);
        List<String> result = new ArrayList<>();
        try {
            Process process = processBuilder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
                String rstr = line;
                result.add(rstr);
            }
            int exitCode = process.waitFor();
            if (exitCode == 0) {
                System.out.println("ADB command executed successfully.");
                result.add("ADB command executed successfully.");
            } else {
                System.out.println("ADB command failed with exit code: " + exitCode);
                result.add("ADB command failed with exit code: " + exitCode);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    public static void writeGoogleKey() {
        try {
            ProcessBuilder builder = new ProcessBuilder(new String[] { "adb", "shell" });
            builder.redirectErrorStream(true);
            Process process = builder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
            writer.write("ls\n");
            writer.flush();
            String line;
            while ((line = reader.readLine()) != null)
                System.out.println(line);
            writer.close();
            reader.close();
            process.waitFor();
        } catch (IOException|InterruptedException e) {
            e.printStackTrace();
        }
    }

    public static void parseToKey(String xml) {
        String[] keys = xml.split("<Keybox");
        System.out.println(" the length >>>>>> " + keys.length);
        for (String v : keys) {
            if (v.contains("DeviceID")) {
                String dStr = "DeviceID=\"";
                int start = v.indexOf(dStr);
                String deviceId = v.substring(start + dStr.length(), start + dStr.length() + 14);
                String vv = "<Keybox" + v;
                GoogleKey googleKey = new GoogleKey();
                if (googleKeysDao == null)
                    initDatabase();
                int id = 0;
                try {
                    id = googleKeysDao.queryForAll().size() + 1;
                } catch (SQLException e) {
                    e.printStackTrace();
                }
                googleKey.setId(Integer.valueOf(id));
                googleKey.setKeyStr(vv);
                googleKey.setStatus(0);
                googleKey.setDeviceId(deviceId);
                System.out.println("deviceId >>> " + deviceId);
                System.out.println("key >>> " + vv);
                HashMap<String, Object> map = new HashMap<>();
                try {
                    map.put("deviceId", deviceId);
                    List<GoogleKey> skeys = googleKeysDao.queryForFieldValues(map);
                    if (skeys.size() == 0) {
                        googleKeysDao.create(googleKey);
                        System.out.println("key create ok");
                    } else {
                        System.out.println("========  find same deviceKeys ID .. ");
                    }
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public static void parseLargeXML(String filePath) throws Exception {
        XMLInputFactory factory = XMLInputFactory.newInstance();
        XMLStreamReader reader = factory.createXMLStreamReader(new BufferedInputStream(new FileInputStream(filePath)));
        Keybox currentKeybox = null;
        Key currentKey = null;
        StringBuilder currentPrivateKey = null;
        List<String> currentCertificates = null;
        StringBuilder currentCertificate = null;
        while (reader.hasNext()) {
            String elementName, endElementName;
            int event = reader.next();
            switch (event) {
                case 1:
                    elementName = reader.getLocalName();
                    switch (elementName) {
                        case "Keybox":
                            currentKeybox = new Keybox();
                            currentKeybox.setDeviceId(reader.getAttributeValue(null, "DeviceID"));
                        case "Key":
                            currentKey = new Key();
                            currentKey.setAlgorithm(reader.getAttributeValue(null, "algorithm"));
                        case "PrivateKey":
                            currentPrivateKey = new StringBuilder();
                        case "CertificateChain":
                            currentCertificates = new ArrayList<>();
                        case "Certificate":
                            currentCertificate = new StringBuilder();
                    }
                case 4:
                    if (currentPrivateKey != null) {
                        currentPrivateKey.append(reader.getText());
                        continue;
                    }
                    if (currentCertificate != null)
                        currentCertificate.append(reader.getText());
                case 2:
                    endElementName = reader.getLocalName();
                    switch (endElementName) {
                        case "Keybox":
                            processKeybox(currentKeybox);
                            currentKeybox = null;
                        case "Key":
                            currentKey.setPrivateKey(currentPrivateKey.toString().trim());
                            currentKey.setCertificates(currentCertificates);
                            currentKeybox.addKey(currentKey);
                            currentKey = null;
                            currentPrivateKey = null;
                            currentCertificates = null;
                        case "Certificate":
                            currentCertificates.add(currentCertificate.toString().trim());
                            currentCertificate = null;
                    }
            }
        }
        reader.close();
    }

    private static void processKeybox(Keybox keybox) {
        System.out.println("Device ID: " + keybox.getDeviceId());
        for (Key key : keybox.getKeys()) {
            System.out.println("Algorithm: " + key.getAlgorithm());
            System.out.println("Private Key: " + key.getPrivateKey().substring(0, 50) + "...");
            System.out.println("Certificates: " + key.getCertificates().size());
        }
    }

    public static interface Result {
        void sucess(String param1String);

        void fail(String param1String);
    }

    static class Keybox {
        private String deviceId;

        private List<Utils.Key> keys = new ArrayList<>();

        public void addKey(Utils.Key key) {
            this.keys.add(key);
        }

        public String getDeviceId() {
            return this.deviceId;
        }

        public void setDeviceId(String deviceId) {
            this.deviceId = deviceId;
        }

        public List<Utils.Key> getKeys() {
            return this.keys;
        }
    }

    static class Key {
        private String algorithm;

        private String privateKey;

        private List<String> certificates;

        public String getAlgorithm() {
            return this.algorithm;
        }

        public void setAlgorithm(String algorithm) {
            this.algorithm = algorithm;
        }

        public String getPrivateKey() {
            return this.privateKey;
        }

        public void setPrivateKey(String privateKey) {
            this.privateKey = privateKey;
        }

        public List<String> getCertificates() {
            return this.certificates;
        }

        public void setCertificates(List<String> certificates) {
            this.certificates = certificates;
        }
    }

    public static String copyValueBetweenDivide(String all, String divide) {
        int start = all.indexOf(divide) + 1;
        int end = all.indexOf(divide, start);
        if (end > start) {
            String extracted = all.substring(start, end);
            System.out.println(extracted);
            return extracted;
        }
        return "";
    }
}
