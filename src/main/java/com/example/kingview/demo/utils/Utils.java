/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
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

// 中文：Google Key 工具的公共工具类：H2（OrmLite）初始化、keybox 解析入库、按 IMEI 选 key 出文件、写成功/失败回写状态与设备流水、指令执行辅助。
// EN: Shared helpers of the Google Key tool: H2 (OrmLite) bootstrap, keybox parse+import, key selection and file emission by IMEI, status and device history write-back, and shell helpers.
public class Utils {
    private static final boolean upgrade = false;

    private static ExecutorService executor;

    // 中文：注意（已知缺陷）：这个静态块出现在 googleKeysDao / deviceDao 字段声明之前，而两个字段带 `= null` 初始化器；静态初始化按源码顺序执行，会把建好的 DAO 再清成 null，首次调用即 NPE。修法是把本块移到字段声明之后。
    // EN: Known defect: this static block sits above the googleKeysDao / deviceDao declarations, whose `= null` initialisers run afterwards and wipe the created DAOs, so the first call throws NPE. Fix: move the block below the field declarations.
    static {
        initDatabase();
    }

    // 中文：keybox 文件解析入库任务（JavaFX Task）：整文件读入 → 校验同时含 DeviceID 与 Keybox → 按 <Keybox 切分 → 取 DeviceID=" 后 14 位 → 按 deviceId 去重写入 googlekey（status=0），过程中把"序号:总数"推给进度遮罩。
    // EN: keybox import task (JavaFX Task): read the whole file -> require both DeviceID and Keybox -> split at <Keybox -> take the 14 chars after DeviceID=" -> insert into googlekey unless the deviceId exists (status=0), pushing "index:total" to the overlay.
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

    // 中文：按 deviceId 把 key 状态置 1（已写入）；写入失败/g成功判定都从这里走。
    // EN: Sets the key status to 1 (written) for a deviceId; both success paths go through here.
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

    // 中文：写 key 成功后的收尾：先把 key 置 1，再往 device 表记一条流水（deviceId / SN / IMEI / 时间）。注意 setSn 被赋了两次（第二次用 SerialNum 覆盖），属历史遗留写法。
    // EN: Post-success bookkeeping: flag the key as written, then append a device row (deviceId / SN / IMEI / time). Note setSn is called twice (the second overwrites with SerialNum), a legacy quirk.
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

    // 中文：写入失败时把 key 状态回落 0（未使用），让它还能被重新分配。
    // EN: Reverts the key to status 0 (unused) after a failed write so it can be handed out again.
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

    // 中文：按主键取一条 key，供界面回填选中行。
    // EN: Fetches one key by primary key, used by the UI to fill the selected row.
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

    // 中文：手工修改 key 状态（界面口令校验通过后调用），返回影响行数。
    // EN: Manually updates a key status after the UI password check; returns affected rows.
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

    // 中文：把 Runnable 丢进 36 线程池执行；所有 adb / 串口任务都走这里，避免阻塞 JavaFX UI 线程。
    // EN: Runs a Runnable on a 36-thread pool; every adb and serial task goes through it so the JavaFX UI thread never blocks.
    public static void submitThread(Runnable task) {
        if (executor == null)
            executor = Executors.newFixedThreadPool(36);
        executor.submit(task);
    }

    // 中文：按 deviceId 精确查询该设备对应的 key 记录。
    // EN: Looks up the key rows of one deviceId.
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

    // 中文：按状态分页查询（带 status 过滤的重载）。
    // EN: Paged query filtered by status (the overload that takes status).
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

    // 中文：不带状态过滤的分页查询；内部用 queryForAll().subList() 实现，数据量大时会整表进内存（已知问题）。
    // EN: Paged query without a status filter; implemented via queryForAll().subList(), which loads the whole table (known issue).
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

    // 中文：从 IMEI 派生 deviceId 后按 deviceId 找 status=0 的 key：15 位 IMEI 先拼成"前 8 位 + 前 8 位"，再退化为"前 8 位 + 0 + 前 8 位"。
    // EN: Derives a deviceId from the IMEI and looks up a status=0 key: a 15-digit IMEI first becomes "first 8 + first 8", then falls back to "first 8 + 0 + first 8".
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

    // 中文：兜底策略：任意取一条 status=0 的 key；池空时返回 null，由调用方处理。
    // EN: Last resort: take any status=0 key; returns null when the pool is empty, leaving the caller to react.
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

    // 中文：按 IMEI 三级退化选 key（前8+前8 → 前8+0+前8 → 任意 status=0），选中即置 status=2，并生成 {deviceId}_keymaster_keybox.xml：补 XML 外壳与 PEM 头尾换行，保证 KmInstallKeybox 能直接吃。
    // EN: Selects a key for an IMEI with three-level fallback (8+8 -> 8+0+8 -> any status=0), marks it status=2 and emits {deviceId}_keymaster_keybox.xml, wrapping the block with the XML shell and PEM line breaks so KmInstallKeybox accepts it as-is.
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

    // 中文：生成读参数用的临时 keybox 文件（同样补外壳与 PEM 换行），供读取设备参数流程 push。
    // EN: Emits the temporary keybox used by the read-parameters flow (same shell and PEM line breaks).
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

    // 中文：把 Callable 提交到 18 线程池并桥接回调：结果为 ok 走 sucess、其它走 fail。
    // EN: Submits a Callable to an 18-thread pool and bridges the result: ok goes to sucess, anything else to fail.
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

    // 中文：建立/复用 H2 连接（./data_key.db，OrmLite JdbcConnectionSource），并 createTableIfNotExists 建 googlekey、device 两张表；DAO 为 null 时可重复调用做自愈。
    // EN: Opens or reuses the H2 connection (./data_key.db via OrmLite JdbcConnectionSource) and creates the googlekey and device tables if missing; safe to call again to self-heal a null DAO.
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

    // 中文：调试辅助：执行一次 adb devices 并把输出行收集成列表返回。
    // EN: Debug helper: runs adb devices once and returns its output lines.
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

    // 中文：调试辅助：起 adb shell 写一条 ls 并打印回显，用于确认 shell 通道可用。
    // EN: Debug helper: opens adb shell, sends ls and prints the echo to prove the shell channel works.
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

    // 中文：把一段 keybox XML 字符串解析入库（与 parseGoogleKeyAndSaveTask 同规则），供非文件场景复用；不涉及进度回调。
    // EN: Parses a keybox XML string into the database with the same rules as parseGoogleKeyAndSaveTask, for non-file callers; no progress callback.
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

    // 中文：StAX 流式解析（备用）：逐事件读 Keybox → Key → PrivateKey / CertificateChain / Certificate，避免大文件全量驻留内存。注意 switch 缺 break 会穿透（已知问题），且该方法未接入主流程。
    // EN: Streaming StAX parser (spare): walks Keybox -> Key -> PrivateKey / CertificateChain / Certificate event by event so large files never sit in memory. Its switch lacks break (known issue) and it is not wired into the main flow.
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

    // 中文：把流式解析出的 Keybox 对象写入数据库（parseLargeXML 的落库出口）。
    // EN: Persists a Keybox parsed by the streaming parser (the DB outlet of parseLargeXML).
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

    // 中文：取两个分隔符之间的内容：用于从 +EGMR: "xxx" 这类回显里抠出 SN / IMEI。
    // EN: Returns the text between two delimiters, used to pull SN / IMEI out of echoes such as +EGMR: "xxx".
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
