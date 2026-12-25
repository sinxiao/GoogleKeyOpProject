# KingView GoogleKey Biz Project

> English | [中文](README.md)

> **Copyright notice**: this project is provided for research and technical exchange only. **Commercial use is prohibited**; any commercial use requires prior written permission from the author.

A production-line device-provisioning toolkit. A single Maven module containing **two independent JavaFX desktop applications**: one writes **Google Key (keybox)** into Android devices, the other writes **SN / IMEI** into modules and keeps the ledger.

- Language / build: Java 18, Maven (plain jar, not Spring Boot)
- UI: JavaFX 20 (UI built entirely in code, no FXML)
- Persistence: local H2 + OrmLite (Google Key), MySQL + c3p0 pool (SN/IMEI ledger)
- Device communication: ADB child process (phone), jSerialComm serial AT commands (module), TCP socket (reserved)

---

## Features Already Implemented (three main lines)

1. **Parse and store Google Keys so they can be imported later (local database)**

   The tool reads the `keybox.xml` issued by Google, splits it at every `<Keybox …>` element, extracts each device's 14-character `DeviceID` and the key material, deduplicates by deviceId and stores the result in the **local H2 file database** (`./data_key.db`, table `googlekey`, initial `status=0` = unused). At any later time the raw block can be fetched by deviceId, re-wrapped with the XML shell and PEM line breaks, and emitted as `{deviceId}_keymaster_keybox.xml` for another push/import. The key state machine (`0` unused → `2` reserved → `1` written) guarantees one key is never handed out twice.

2. **Manage serial numbers and IMEIs (customised per production line) together with Google Keys, for repair and lookup**

   - **Google Key side**: every successful write appends a device row (Keybox DeviceID + SN + IMEI + write time), building the "one device ↔ one key" relation. During repair the same IMEI resolves to the key the device originally used and that key is exported and re-flashed verbatim — no new key is consumed and the attestation identity of the device never changes.
   - **SN / IMEI side (KingView whole-device line + Quectel module line)**: target SN, IMEI1 and IMEI2 are imported in bulk from Excel into **MySQL `kv_db.device_infor`** (`type=kingview|quectel`, `status` 0 pending / 1 written). Before writing, the KV SN is looked up to block duplicates (not exactly one row, or already occupied → refuse). On success one transaction performs three writes: insert the module row, set the whole-device row to `status=1` and backfill `quectelsn`, and insert the `quetkv` "module SN ↔ KingView SN" binding.
   - **Lookup**: the MySQL ledger runs either against `localhost:3306` or the shared workshop host `192.168.0.10:3306`, so any workstation can check by SN / IMEI what was written and which module is bound. The local H2 ledger additionally supports lookup by SN / IMEI / DeviceID, per-device key export and full-ledger Excel export.

3. **Record the internal test-pass marker**

   Each device can be marked "internal test passed", storing **test time** and **remark**; the marker can also be cleared (`testPass` back to 0, time erased, remark optionally overwritten). The table view and the exported Excel both show these three fields, separating "numbers written" from "numbers written and internally verified", and giving after-sales a traceable record.

> **Where data actually lives**: parsing, storage and the device write history of Google Keys live in the **local H2 file database** `./data_key.db` (no database server needed); the SN / IMEI ledger and bindings live in **MySQL `kv_db`** (shared across workstations). The two are physically independent — "which key does this device use" is answered by the H2 ledger, "was this SN / module written and bound to whom" by MySQL. Sharing the key ledger across workstations would require an H2→MySQL sync layer, which is not implemented yet (see Known Issues).

---

## 0. Capability Overview (one-liners)

**Google Key tool (Qualcomm platform, ADB channel)**

1. Communicates with the device over ADB: checks the device is online, obtains root, opens a long-lived `adb shell` pipe, and issues queued commands asynchronously while capturing all echoes in real time.
2. Reads device test parameters: via Qualcomm `qseecom_sample_client` it reads Brand, Device, Product, SerialNum, Manufacturer, Model, IMEI, MEID and Android DeviceID.
3. Initializes the Qualcomm keymaster environment (`qseecom_sample_client v smplap64 15 1`) and reboots the device, preparing it for key installation.
4. Writes Google Key for Qualcomm chips: pushes `keymaster_keybox.xml` and installs it with `KmInstallKeybox`, judges the result from `InstallKeybox is done!` / `Failed!`, and on success launches the Qualcomm factory page `GoogleKeyWriteOkActvity`.
5. Key pool management: imports keybox files into storage (one device per DeviceID), picks an unused key by IMEI, marks keys as occupied or written, and prevents reuse.
6. Local ledger: paged key list, search by DeviceID, password-protected status fixes, and a success record (deviceId / sn / imei / timestamp) written to the database.
7. Requirements: a Qualcomm device with USB debugging enabled, working `adb root`, and `KmInstallKeybox` / `qseecom_sample_client` present on the device; the host needs the matching USB driver and the adb tool.

**SN / IMEI tool (Quectel module, serial AT channel)**

1. Communicates with the module over a USB-to-serial port: enumerates ports, opens at 115200-8N1, sets DTR/RTS, sends and receives ASCII terminated with CRLF.
2. Reads module identity: SN (`AT+EGMR=0,5`), IMEI1 (`0,7`), IMEI2 (`0,10`).
3. Writes SN / IMEI1 / IMEI2: `AT+EGMR=1,5|1,7|1,10`, one command at a time with a 1.1s gap; three `OK` replies are required to pass.
4. Looks up the target parameters in the database by KV SN and rejects the write if the SN has already been used.
5. Writes the result back inside a transaction and creates the "module SN ↔ KingView SN" binding.
6. Bulk Excel import (with Quectel and KingView column mapping) and a two-pane comparison export.
7. Requirements: a module supporting the EGMR AT command set and an installed serial driver (e.g. Quectel USB Serial); a reachable MySQL database (local or remote).

**Local storage and offline ledger**

1. Local connection pool over MySQL: a c3p0 pool (maxPool 74 / min 8 / initial 6 / acquireIncrement 6 / maxStatements 240) manages all connections and can switch between local `localhost:3306/kv_db` and remote `192.168.0.10:3306/kv_db`; the "test database" button performs a connectivity check and then runs `CREATE TABLE IF NOT EXISTS` to create the schema.
2. Offline serial-number management: when the pool points at the local MySQL instance, the whole provisioning path needs no external network — SN, IMEI1, IMEI2, bindings and write status for both the KingView and module sides stay in the local database, with bulk Excel import, paged export by type, and password-protected wipe-and-reload.
3. Offline Google Key management: key material and write history live in the local H2 file database `./data_key.db` (OrmLite DAO plus auto table creation), with zero external service dependency — it runs on a single machine.
4. Note: the Google Key ledger uses H2 while the SN/IMEI ledger uses MySQL; the two stores are physically separate. MySQL must be installed and running locally, whereas H2 requires no installation at all.

**Shared capabilities**

- Multi-threaded task scheduling, a cancellable import progress overlay, auto-scrolling operation log, Pass/Fail coloring, and proper release of serial ports and child processes.
- Single-machine deployment: no server is needed apart from MySQL (only for the SN/IMEI ledger); all data stays on the local machine.

---

## 1. Entry Points

| Application | Main class | Window title |
| --- | --- | --- |
| Google Key writer | `com.example.kingview.demo.StartMain` → `GoogleKeyTool` | KingView GoogleKey 写入工具 (660×880) |
| SN / IMEI writer | `com.example.kingview.demo.writesnimei.MainSnIMEIStart` → `WritSnIMEIWindow` | KV_SN_IMEI_TOOL_V1.0 (640×800) |

```bash
mvn -q clean package -DskipTests
# build the dependency classpath, then run directly
mvn -q dependency:build-classpath -Dmdep.outputFile=cp.txt
java -cp "target/classes:$(cat cp.txt)" com.example.kingview.demo.StartMain
java -cp "target/classes:$(cat cp.txt)" com.example.kingview.demo.writesnimei.MainSnIMEIStart
```

Prerequisites: JDK 18+, `adb` on PATH with USB debugging enabled on the device (Google Key tool); a USB-to-serial driver installed on the machine doing the writing (SN/IMEI tool).

---

## Configuration: PINs and Database Credentials (externalised, please read)

The source no longer contains any PIN or database password; everything is read by `AppConfig` (`config/AppConfig.java`) from properties files. Load order (later wins):

1. packaged `classpath:/app.properties` (`src/main/resources/app.properties`, non-sensitive defaults only, secrets empty);
2. `config/app.properties` in the working directory (real values live here, already in `.gitignore`, never committed);
3. JVM flag `-Dkingview.config=/abs/path/app.properties` (replaces the whole file set, handy for several environments on one machine);
4. per-key override: `-Dkingview.db.password=xxx` or env `KINGVIEW_DB_PASSWORD` (dots to underscores, upper case).

| Key | Purpose | Note |
| --- | --- | --- |
| `pin.keyUpdate` | PIN of the Google Key ledger "update" button | defaults to `123456a`, change it on site |
| `pin.import` | PIN of "import database" in the SN/IMEI tool | defaults to `123456a`, change it on site |
| `pin.admin` | privileged PIN: reveals the "local database" checkbox and the wipe action | defaults to `123456a`, **highest risk — always change it on site** |
| `db.url` | shared workshop database URL | `jdbc:mysql://192.168.0.10:3306/kv_db…` |
| `db.localUrl` | local database URL | `jdbc:mysql://localhost:3306/kv_db…` |
| `db.username` | database user | `root` |
| `db.password` | shared workshop password | old value removed — fill in yourself |
| `db.localPassword` | local database password | old value removed — fill in yourself |

**Behaviour when unconfigured** (secure by default): a missing PIN makes the action fail with "未配置口令：请在 config/app.properties 设置 pin.xxx"; it **never** falls back to a built-in PIN. A missing password makes the connection fail with a hint to check `db.*`.

Three steps for a fresh deployment:

```bash
cp config/app.properties.example config/app.properties   # 1. create from the template (never committed)
vi config/app.properties                                  # 2. fill in real PINs and DB passwords
java -Dkingview.config=/opt/kingview/app.properties -jar xxx.jar   # 3. (optional) point at a specific file
```

> Caveat: older versions hard-coded these values, so `Initial commit` (`e46b950`) still carries them. If the repository has ever been public, **rotate the database password** and consider making the repository private — editing code cannot erase history.

---

## 2. Implemented Features

### A. Google Key writer (ADB channel)

Targets the Qualcomm platform: installs the attestation keys from `keybox.xml` into the device keymaster so the device carries a Google-certified key (Play Integrity / Key Attestation work).

| # | Feature | Implementation notes | Code |
| --- | --- | --- | --- |
| A1 | Import keybox file into the database | Reads the whole XML, first validating that it contains both `DeviceID` and `Keybox`; splits on `<Keybox`, takes the 14 characters after `DeviceID="` as the device id; deduplicates by deviceId before inserting with the initial `status=0`; reports progress as `index:total` | `Utils.parseGoogleKeyAndSaveTask` |
| A2 | Import progress overlay | Transparent modal layer with loading.gif and a cancel button; on a failed parse the cancel button turns into "Close" | `loading/LoadingPanel` |
| A3 | Self-managed local database | H2 file database `./data_key.db`; OrmLite `DaoManager` + `TableUtils.createTableIfNotExists` create the `googlekey` and `device` tables; a nulled DAO reconnects automatically | `Utils.initDatabase` |
| A4 | ADB device detection | Spawns `adb devices`, two threads read stdout/stderr, and any non-empty device line within 1.8s triggers the `found` callback, otherwise `empty` | `task/CheckDeviceTask` |
| A5 | Read device info / IMEI | `adb root` → long-lived `adb shell` → `qseecom_sample_client v smplap64 14 1` → `1` → push a temporary keybox to `/data/keymaster_keybox.xml` → `LD_LIBRARY_PATH=/vendor/lib64/hw KmInstallKeybox …` → parse `Brand/Device/Imei/Meid/myDeviceID/SerialNum` from the echo | `task/ReadIMEITask` |
| A6 | Step 1: initialize the device | `qseecom_sample_client v smplap64 15 1` → `y` → `reboot`, clearing/initializing keymaster before the write | `task/WriteGoogleKeyTask` |
| A7 | Key selection strategy | A 15-digit IMEI is first expanded to "first 8 digits + first 8 digits"; look for a `status=0` key matching that string, fall back to "first 8 + 0 + first 8", and finally pick any `status=0` key at random; the chosen key is set to `status=2` (occupied) | `Utils.genGoogleKeyFile` |
| A8 | Generate the keybox file | Writes `{deviceId}_keymaster_keybox.xml` wrapped in `<?xml?>` / `<AndroidAttestation>` / `<NumberOfKeyboxes>1</NumberOfKeyboxes>`, inserting newlines around PEM headers and footers (EC/RSA PRIVATE KEY, CERTIFICATE) to keep the format valid | `Utils.genGoogleKeyFile`, `genTempGoogleKeyFile` |
| A9 | Step 2: write Google Key | Long-lived shell with two reader threads → `qseecom_sample_client v smplap64 14 1` → push the file → `KmInstallKeybox /data/keymaster_keybox.xml {deviceId} true`; `InstallKeybox is done!` means success, `InstallKeybox Failed!` means failure; on success runs `am start -n com.qualcomm.qti.kvcittest/.GoogleKeyWriteOkActvity` to open the factory confirmation page | `task/WriteGoogleKeyTask2` |
| A10 | Persist the result | Success: the key becomes `status=1` and a row (deviceId / sn / imei / timestamp) is appended to `device`; failure: the key reverts to `status=0` and the UI shows sn / IMEI / deviceId | `Utils.googleKeyWriteSucess`, `googleKeywriteOk`, `googleKeywriteFail` |
| A11 | Command queue | An `ArrayBlockingQueue(1024)` buffers pending shell commands; a dedicated thread `take()`s each one, writes it to the process stdin and flushes, giving asynchronous in-order dispatch | `WriteGoogleKeyTask2.sendAdbCmdShell` |
| A12 | Key ledger list | TableView of id / deviceId / status, 15 rows per page with previous/next, plus an exact search by deviceId | `GoogleKeyTool.searchByPage`, `Utils.searchTheGoogleKeyByPage` |
| A13 | Manual status fix | The selected row fills id / deviceId / status; entering the PIN (`pin.keyUpdate` in `config/app.properties`) updates the status | `GoogleKeyTool` update button, `Utils.updateGoogleKey` |
| A14 | Streaming parse for large files (spare) | StAX `XMLStreamReader` walks Keybox → Key → PrivateKey / CertificateChain event by event, avoiding a full in-memory XML (not wired into the main flow) | `Utils.parseLargeXML` |
| A15 | Manual adb shell | Console loop forwarding each input line into `adb shell` with two echo threads; `exit` quits | `AdbTest.main11` |

**Key state machine**: `0` unused → (selected and exported) `2` occupied → (written) `1` written; a failed write reverts to `0`.

### B. SN / IMEI writer (serial AT channel)

Targets Quectel modules: writes the KingView SN / IMEI1 / IMEI2 into the module and maintains the "module SN ↔ KingView SN" ledger.

| # | Feature | Implementation notes | Code |
| --- | --- | --- | --- |
| B1 | Serial port enumeration and opening | `SerialPort.getCommPorts()` lists "system name - description" into a combo box (last one preselected); 115200 / 8N1 / no parity / no flow control with DTR and RTS asserted; on failure it hints to switch ports or install a driver | `WritSnIMEIWindow.bindPorts`, `start` |
| B2 | Serial read/write engine | A dedicated reader polls `bytesAvailable`/`readBytes` every 10ms; incoming data is first dispatched to the pending command's `ReceiverListener`, then forwarded to the UI log callback; writes append `\r\n` and report the byte count | `serial/SerialBiz` |
| B3 | AT command set | Queries: `AT+EGMR=0,5` (SN), `0,7` (IMEI1), `0,10` (IMEI2); writes: `AT+EGMR=1,5,"SN"`, `1,7,"IMEI1"`, `1,10,"IMEI2"` | `WritSnIMEIWindow` constants and `getInsert*` |
| B4 | Read current device info | Chained SN → IMEI → IMEI2 triggering via the `OperateActionNow` state machine; values are extracted from the `+EGMR:` reply between double quotes and filled into read-only fields | main button handler, `readIMEI`, `readIMEI2` |
| B5 | Target lookup and duplicate guard | Queries `device_infor` by the KV SN typed in the UI: a row count other than 1 shows "no matching SN"; a `status` other than `0` shows "this SN was already written to another device, do not rewrite" | main button handler |
| B6 | Batch write | With the target record loaded it sends IMEI2, IMEI1 and SN writes in sequence (1.1s apart); three `OK` replies mark the run as passed | `WritSnIMEIWindow` + `SerialBiz.addSendList` |
| B7 | Transactional result write-back | `createSnAndJoin`: after a duplicate check it inserts the quectel row, sets the original KingView row to `status=1` and fills `quectelsn`, and inserts the `quetkv` link; all three must succeed to `commit`, otherwise `rollback` | `dao/DAOManager.createSnAndJoin` |
| B8 | Bulk Excel import | POI auto-detects `.xlsx` (XSSF) / `.xls` (HSSF); columns 1/2/3 = Quectel SN/IMEI/IMEI2, columns 5/6/7 = KingView SN/IMEI/IMEI2; handles string, numeric, date, boolean and formula cells; import requires a non-empty SN and two 15-digit IMEIs; PIN comes from `pin.import` or `pin.admin` | import button in `WritSnIMEIWindow` |
| B9 | Asynchronous import tasks | Each row is handed to `SaveKvAndQuectelDeviceTask` on the thread pool: insert when the SN is new, and only create the Quectel link when an existing row's status changed, avoiding duplicates | `task/SaveKvAndQuectelDeviceTask` |
| B10 | One-click wipe | After entering the privileged PIN (`pin.admin`) a "local database" checkbox appears; when ticked, `deleteAll()` clears `device_infor` and `quetkv` before importing | same as above |
| B11 | Excel export | XSSF builds a two-tier header (row 1 merges A–C as Quectel and E–G as KingView, row 2 holds SN/IMEI/IMEI2), walks `type=kingview` rows 20 at a time, resolves module info by `quectelsn`, auto-sizes columns, writes `data.xlsx` and opens its folder | `WritSnIMEIWindow.exportFile` |
| B12 | Dual database mode | `ConnectionPool` (c3p0, maxPool 74 / min 8 / initial 6 / acquire 6 / maxStatements 240) switches between local `localhost:3306/kv_db` and remote `192.168.0.10:3306/kv_db`; the "test database" button runs a connectivity check and creates tables | `db/ConnectionPool`, `db/DBConfig`, test button |
| B13 | Ledger data access layer | `BaseDAO<T>` (template methods: table name + ResultSet→entity mapping) plus `DeviceInforDAO` (by SN, by SN+IMEI, paged, delete-all), `QuetKvDAO` (by quetSn, kvSn, both, paged) and `UserDAO` (placeholder); SQL is generated centrally by static `getXxxSQL()` methods on the beans | `writesnimei/dao/*` |
| B14 | Generic transaction helper | `TransactionManager.doInTransaction(callback)`: disable auto-commit → run → commit, rolling back and rethrowing on error | `dao/TransactionManager` |
| B15 | Operation log panel | Every serial exchange, SQL statement and status message is appended to a scrollable text area that follows the tail; a clear-log button; a large Pass (green) / Fail (red) status line; the local IP shown in the header | `WritSnIMEIWindow.appendLog`, `setStatus` |
| B16 | Resource release | Both the "close serial port" button and the window-close handler shut down `SerialBiz` and the `SerialPort` so the port is never left occupied | `WritSnIMEIWindow.closeSerial` |
| B17 | TCP writing service (reserved) | `ServerSocket:8888` with a 100-thread pool, tracks connected sockets, supports connect/disconnect/send/receive and `exit` broadcast | `serial/SNIMEIServer` |

### C. Shared building blocks

| # | Feature | Code |
| --- | --- | --- |
| C1 | Central thread pools | `Utils.submitThread` (36 threads), `summitCallable` (18 threads with success/failure callbacks) |
| C2 | Child-process execution and echo capture | `sendShell(List<String>)` in each task, with `redirectErrorStream(true)` to merge the streams |
| C3 | Extract value between quotes | `Utils.copyValueBetweenDivide`, used to pull SN/IMEI out of `+EGMR: "xxx"` |
| C4 | Timestamp formatting | `DBConfig.fomateDateStr`, `yyyy-MM-dd HH:mm:ss:SSS` |

### D. Device ledger (repair lookup / internal test marker)

Turns the "one device ↔ one key" relation into a searchable, markable, exportable ledger for after-sales repair and line self-checks.

| # | Feature | Implementation | Code |
| --- | --- | --- | --- |
| D1 | Ledger search | Empty keyword → all rows ordered by id descending; otherwise exact match (`eq` + `or`) on `sn` / `imei` / `deviceId`, so either identifier locates the device | `Utils.searchDevices` |
| D2 | Internal test marker | `pass=1` stamps the current time into `testDate`; `pass=0` clears it; `remark` is overwritten only when non-null; returns affected rows | `Utils.markTestPass` |
| D3 | Idempotent table upgrade | At startup `ALTER TABLE … ADD COLUMN IF NOT EXISTS` adds `testPass / testDate / remark` to `device`, so old databases need no manual migration; a failing column does not abort the rest | `Utils.upgradeDeviceTable` |
| D4 | Key reuse for repair | Resolves the latest write row for an IMEI, looks up the key of that deviceId and re-emits the file — **read-only, status untouched**; falls back to normal key selection when absent | `Utils.reuseKeyFileForDevice`, `genGoogleKeyFile` |
| D5 | Per-device key export | Fetches the key by deviceId and writes `{deviceId}_keymaster_keybox.xml` reusing the XML shell + PEM line-break logic, status untouched | `Utils.exportKeyFileForDevice` |
| D6 | Ledger Excel export | POI XSSF, 10 columns: No. / Keybox DeviceID / SN / IMEI / IMEI2 / write time / key status / internal test / test time / remark, with auto-sized columns | `Utils.exportLedgerExcel` |
| D7 | Ledger UI block | Search box (SN/IMEI/DeviceID) + `TableView<Device>` (id/deviceId/sn/imei/testPass/write time/remark) + action row (mark pass / clear marker / remark / export key / export ledger); the root node became a `ScrollPane` to host the extra height | `GoogleKeyTool` ledger block, `refreshDeviceTable` |
| D8 | Key-pool exhaustion guard | Returns null when no `status=0` key is left; the write task then fails with "import more keys" instead of throwing a NullPointerException | `Utils.genGoogleKeyFile`, `WriteGoogleKeyTask2` |

---

## 3. Database Design

### 3.1 Local H2 (Google Key tool, `./data_key.db`)

| Table | Columns | Notes |
| --- | --- | --- |
| `googlekey` | `id` (PK), `deviceId`, `keyStr` (width 20000), `status` | keyStr holds the raw `<Keybox …>` block; status is 0/1/2 |
| `device` | `id` (PK), `deviceId`, `sn`, `imei`, `imei2`, `initDate`, `testPass`, `testDate`, `remark` | History of successful writes, doubling as the repair ledger: `deviceId` links to the key used, `testPass` 1 = internal test passed / 0 = not (default 0), `testDate` when it was marked, `remark` free text; the last three columns are added idempotently by `ALTER TABLE` at startup |

### 3.2 MySQL (SN/IMEI tool, database `kv_db`)

| Table | Key columns | Notes |
| --- | --- | --- |
| `device_infor` | `id`, `sn`, `imei`, `imei2`, `meid`, `status`, `type`, `quectelsn`, `createTime`, `updateTime` | `type`: `kingview` / `quectel`; `status`: `0` pending, `1` written; `quectelsn` stores the bound module SN |
| `quetkv` | `id`, `quetSn`, `kvSn`, `createTime` | Module SN ↔ KingView SN binding |
| `users` | `id`, `name`, `email` | Sample/placeholder only, unused by the main flow |

Both business tables are created automatically with `CREATE TABLE IF NOT EXISTS` at startup or when the connection is tested.

---

## 4. Key Workflows

**Google Key write (per device)**

1. `导入文件&写入数据库` — pick keybox.xml → split and store (status=0)
2. `Google Key初始化设备(第一步)` — `adb root` + `qseecom_sample_client … 15 1` + `y` → device reboots
3. `检测设备` → `获取IMEI` (optional; step 1 already reads the IMEI)
4. `写入GoogleKey到设备（第二步）` — select a key by IMEI and export the file → push → `KmInstallKeybox` → check `InstallKeybox is done!`
5. Success: key set to 1, `device` history row written, factory page launched; failure: key reverts to 0 with a message
6. Ledger check: page through the list / search by deviceId / fix status with the PIN (`pin.keyUpdate`)
7. Repair and self-check: in the "device ledger" block find the device by SN or IMEI → mark "internal test passed" and add a remark (clearable) → to re-flash, use "export this device's key" or simply run step 2 again (the same IMEI reuses the original key) → export the ledger to Excel for the record

**SN / IMEI write (per module)**

1. `测试数据库` — connect to local or remote `kv_db` and create tables
2. `导入数据库` (optional) — Excel → `device_infor` (KingView side status=0, Quectel side type=quectel)
3. `扫描端口` to pick the serial port; type the KV SN into the "请写入SN" field
4. `读取并写入SN/IMEI` — read current SN→IMEI1→IMEI2 → verify against the database (exists and unused) → send the three writes → three OKs → Pass → transactional write-back
5. `导出数据库` — export the Quectel / KingView two-pane `data.xlsx`

---

## 5. Code Layout and Known Issues

```
src/main/java/com/example/kingview/demo/
├── StartMain.java                 # Google Key tool entry point
├── GoogleKeyTool.java             # Google Key main window
├── AdbTest.java                   # manual adb shell test
├── bean/                          # H2 entities (GoogleKey, Device)
├── loading/LoadingPanel.java      # import progress overlay
├── task/                          # ADB tasks: detect / read IMEI / init / write key / save ledger
├── utils/Utils.java               # H2 init, parse+import, key selection, file export, status write-back
└── writesnimei/
    ├── MainSnIMEIStart.java       # SN/IMEI tool entry point
    ├── WritSnIMEIWindow.java      # SN/IMEI main window (serial + Excel + ledger)
    ├── WriteSnIMEIUtils.java      # leftover utility (empty methods, legacy MySQL direct connect)
    ├── bean/  dao/  db/           # entities, DAOs, c3p0 pool and config
    └── serial/                    # SerialBiz serial engine, SNIMEIServer TCP service
```

**Known issues (check before refactoring)**

1. **Missing MySQL driver dependency**: `pom.xml` does not declare a MySQL connector, yet `ConnectionPool` loads `com.mysql.cj.jdbc.Driver`; add `com.mysql:mysql-connector-j` or the SN/IMEI database features cannot run.
2. ~~Hard-coded PINs and database passwords~~ **fixed**: every PIN and DB password now lives in `config/app.properties` (see the Configuration section) and none appear in the source; the old values remain in the `Initial commit` history, so rotate the database password if the repository was ever public.
3. **String-concatenated SQL**: every DAO builds SQL by concatenation with no parameter binding, which risks injection and quote breakage.
4. **Probable NPE**: `WritSnIMEIWindow` nulls `kvDeviceInfor` and then still calls `getQuectelsn()` in the message.
5. **Wrong field assignment**: in `ReadIMEITask` / `WriteGoogleKeyTask2` the `meid` field receives the key name `"Meid"` instead of the value.
6. **Full-table paging**: `Utils.searchTheGoogleKeyByPage` uses `queryForAll().subList()`, loading the entire table into memory.
7. **`DeviceInforDAO.queryByPage(page,count)`** (the overload without `type`) never calls `rs.next()` before the loop, which can throw or skip the first row.
8. **Missing `break` in StAX parsing**: the `switch` in `Utils.parseLargeXML` falls through, and the method is not wired into the main flow.
9. **Duplicated code**: the shell channel, reader threads and `sendShell` in `ReadIMEITask` and `WriteGoogleKeyTask2` are near copies of each other; the two `queryBySn` overloads are duplicated as well.
10. **No automated tests**: `src/test` is empty, and `SNIMEIServer`, `WriteSnIMEIUtils` and `UserDAO` are unfinished pieces not connected to the UI.
11. **Decompiled sources**: most files carry a "recreated from a .class file by IntelliJ IDEA" header and use decompiler-generated names, so readability can still be improved.
12. **Key ledger is workstation-local**: the `device` ledger lives in the local H2 file database and MySQL holds no key↔deviceId relation; querying "which key does this device use" from another PC needs an H2→MySQL sync layer.
13. **Dependency versions must line up**: Excel export depends on POI 5.2.3 + `xmlbeans 5.2.0`; mixing in POI 4.0.1 or xmlbeans 3.0.2 triggers `NoSuchMethodError: XmlOptions.put` / `NoClassDefFoundError: DocumentFactory`.
14. **How the new columns are migrated**: `testPass / testDate / remark` are added at runtime with `ALTER TABLE … ADD COLUMN IF NOT EXISTS` (H2 syntax); moving the ledger to MySQL requires an equivalent migration script, since MySQL has no column-level `IF NOT EXISTS`.

---

## Copyright and Licensing

**All rights reserved by the author.**

- This project is provided for **research and technical exchange only**, i.e. reading the source, local study/verification and internal technical discussion.
- **Commercial use is prohibited**: neither this project nor derived code or binaries may be used in any commercial product, commercial service, customer delivery or paid engagement.
- **A licence is required for commercial use**: any commercial usage (production deployment, redistribution after modification, embedding into a commercial product, etc.) needs **prior written permission from the author**, with scope, term and fees agreed separately.
- Third-party components used here (JavaFX, H2/OrmLite, c3p0, MySQL Connector/J, Apache POI, jSerialComm, adb, …) remain under their own licences; this notice neither changes nor replaces them.
- Every source file already carries the same bilingual copyright header; keep both the header and this section when redistributing the source.

