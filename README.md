# KingView GoogleKey Biz Project

> 中文 | [English](README.en.md)

> **版权说明**：本工程仅供研究与技术交流使用，**切勿商用**；如需商用，须事先取得作者书面许可。

产线写号工具集。同一个 Maven 模块里包含 **两个独立的 JavaFX 桌面程序**，分别负责 Android 设备的 **Google Key（keybox）写入** 和 **SN / IMEI 写号与台账管理**。

- 语言 / 构建：Java 18、Maven（普通 jar，非 Spring Boot）
- UI：JavaFX 20（纯代码构建界面，无 FXML）
- 持久化：本地 H2 + OrmLite（Google Key）、MySQL + c3p0 连接池（SN/IMEI 台账）
- 与设备通信：ADB 子进程（手机）、jSerialComm 串口 AT 指令（模组）、TCP Socket（预留）

---

## 已经实现的功能（三条主线）

1. **Google Key 解析并保存，供后期导入复用（本地数据库）**

   读取 Google 下发的 `keybox.xml`，按 `<Keybox …>` 逐条切分，取出每台设备 14 位的 `DeviceID` 与密钥原文，按 deviceId 去重后写入**本地 H2 库**（`./data_key.db`，表 `googlekey`，初始 `status=0` 未使用）。之后任意时间都能按 deviceId 取出原文、重新补 XML 外壳与 PEM 换行，生成 `{deviceId}_keymaster_keybox.xml` 再 push 进设备导入；伴随 `0 未使用 / 2 已占用 / 1 已写入` 的状态流转，保证一把 key 只用在一台机器上，不会重复发放。

2. **序列号、IMEI（按生产定制）与 Google Key 的关联管理，方便产品维修与查询**

   - **Google Key 侧**：写入成功即记一条设备流水（Keybox DeviceID + SN + IMEI + 写入时间），形成"一台机器 ↔ 一把 key"的对应关系。维修重写时按 IMEI 反查该机当初用的那把 key 原样导出重写，既不消耗新 key，也不会让同一台机器的认证身份前后不一致。
   - **SN / IMEI 侧（按生产定制：KingView 整机线 + Quectel 模组线）**：目标 SN、IMEI1、IMEI2 由 Excel 批量导入 **MySQL `kv_db.device_infor`**（`type=kingview|quectel`，`status` 0 待写 / 1 已写）；写号时按 KV SN 查库做防重校验（记录数≠1 或已占用则拒绝），成功后一个事务落三笔——新增模组记录、整机记录置 `status=1` 并回填 `quectelsn`、写入 `quetkv` 的"模组 SN ↔ KingView SN"绑定。
   - **查询**：MySQL 台账支持本机 `localhost:3306` 与车间共享 `192.168.0.10:3306` 双模式，任一工位机连库即可按 SN / IMEI 查这台机器写过什么、绑了哪个模组，用于返修判断"是否重号、是否换过模组"。本地 H2 台账则支持按 SN / IMEI / DeviceID 检索、按设备导出 key、整表导出 Excel 留档。

3. **记录必要的内部测试通过标记**

   对每台设备可打"内部测试通过"标记，同时记录**测试时间**与**备注**；也可取消标记（`testPass` 归 0、时间清空、备注按需覆盖）。台账表格与导出的 Excel 里都能看到这三项，便于区分"只写了号"与"写了号且内部测试通过"，也便于售后追溯。

> **存储归属说明**：Google Key 的解析、保存与设备流水在**本地 H2 文件库** `./data_key.db`（无需安装任何数据库服务）；SN / IMEI 台账与绑定关系在 **MySQL `kv_db`**（跨工位共享）。两者物理独立——查"这台机器用的是哪把 key"看本地 H2 台账，查"这个 SN / 模组有没有被写过、绑给了谁"看 MySQL。若希望 key 台账也在多工位共享，需要另加 H2→MySQL 的同步（当前未实现，见「已知问题」）。

---

## 〇、功能能力清单（一句话版）

**Google Key 工具（高通平台，ADB 通道）**

1. 通过 ADB 与设备通信：检测设备在线、获取 root、建立常驻 `adb shell` 通道，指令队列异步下发并实时回收回显。
2. 读取设备测试参数：借助高通 `qseecom_sample_client` 读出 Brand、Device、Product、SerialNum、Manufacturer、Model、IMEI、MEID、Android DeviceID。
3. 初始化高通 keymaster 环境（`qseecom_sample_client v smplap64 15 1`）并重启设备，为写 key 做准备。
4. 针对高通芯片写入 Google Key：push `keymaster_keybox.xml` 后用 `KmInstallKeybox` 安装进 keymaster，按 `InstallKeybox is done!/Failed!` 判定结果，成功后拉起高通产测页 `GoogleKeyWriteOkActvity`。
5. Key 池化管理：keybox 文件导入入库（按 DeviceID 一条一设备）、按 IMEI 选配未使用 key、标记占用/已写入、防止重复使用。
6. 本地台账：key 状态分页浏览、按 DeviceID 检索、口令修正状态；写成功流水（deviceId / sn / imei / 时间）入库。
7. 依赖：设备为高通平台且已开启 USB 调试、`adb root` 可用、系统内有 `KmInstallKeybox` 与 `qseecom_sample_client`；主机需装对应设备 USB 驱动与 adb 工具。

**SN / IMEI 写号工具（Quectel 模组，串口 AT 通道）**

1. 通过 USB 转串口与模组通信：枚举端口、115200-8N1 打开、置 DTR/RTS、ASCII + CRLF 收发。
2. 读取模组身份参数：SN（`AT+EGMR=0,5`）、IMEI1（`0,7`）、IMEI2（`0,10`）。
3. 写入 SN / IMEI1 / IMEI2：`AT+EGMR=1,5|1,7|1,10`，逐条下发、间隔 1.1s、累计 3 次 OK 判通过。
4. 按 KV SN 从数据库取目标参数，并做重复写入校验（已被占用则拒绝写入）。
5. 写号结果事务落库，并建立"模组 SN ↔ KingView SN"绑定关系。
6. 台账 Excel 批量导入（列位映射 Quectel / KingView 两侧）与双栏对照导出。
7. 依赖：模组支持 EGMR 系列 AT 指令、已装串口驱动（如 Quectel USB Serial 驱动）；数据库（本地或远程 MySQL）可用。

**本地存储与离线台账**

1. 本地连接池访问 MySQL：用 c3p0 连接池（maxPool 74 / min 8 / initial 6 / acquireIncrement 6 / maxStatements 240）统一管理连接，可切本地 `localhost:3306/kv_db` 与远程 `192.168.0.10:3306/kv_db`；"测试数据库"做连通性自检，成功即 `CREATE TABLE IF NOT EXISTS` 自动建表。
2. 离线管理设备序列号：连接池指向本机 MySQL 时整条写号链路不依赖外网——KingView 与模组两侧的 SN、IMEI1、IMEI2、绑定关系、写入状态全部落在本地库，支持 Excel 批量导入、按类型分页导出、口令清库重来。
3. 离线管理 Google Key：key 原文与写入流水存放在本地 H2 文件库 `./data_key.db`（OrmLite DAO + 自动建表），零外部服务依赖，单机可跑。
4. 说明：Google Key 台账走 H2 文件库，SN/IMEI 台账走 MySQL，两套存储物理上独立；MySQL 需本机已安装并启动，H2 则无需任何安装。

**通用能力**

- 多线程任务调度、导入进度遮罩可取消、操作日志自动滚动、Pass/Fail 结果着色、串口与进程资源释放。
- 单机部署：除 MySQL（仅 SN/IMEI 台账需要）外无需服务端，全部数据留在本机。

---

## 一、程序入口

| 程序 | 主类 | 窗口标题 |
| --- | --- | --- |
| Google Key 写入工具 | `com.example.kingview.demo.StartMain` → `GoogleKeyTool` | KingView GoogleKey 写入工具（660×880） |
| SN / IMEI 写号工具 | `com.example.kingview.demo.writesnimei.MainSnIMEIStart` → `WritSnIMEIWindow` | KV_SN_IMEI_TOOL_V1.0（640×800） |

```bash
mvn -q clean package -DskipTests
# 生成依赖 classpath 后可直接运行
mvn -q dependency:build-classpath -Dmdep.outputFile=cp.txt
java -cp "target/classes:$(cat cp.txt)" com.example.kingview.demo.StartMain
java -cp "target/classes:$(cat cp.txt)" com.example.kingview.demo.writesnimei.MainSnIMEIStart
```

运行前置条件：JDK 18+、`adb` 已加入 PATH 且设备已开启 USB 调试（Google Key 工具）；写到串口的机器需装 USB 转串口驱动（SN/IMEI 工具）。

---

## 配置说明：口令与数据库凭据（已外置，必须读）

源码里**不再包含任何口令或数据库密码**，全部由 `AppConfig`（`config/AppConfig.java`）从 properties 读取。加载顺序（后者覆盖前者）：

1. 打包内置 `classpath:/app.properties`（`src/main/resources/app.properties`，只有非敏感默认值，敏感项留空）；
2. 运行目录下的 `config/app.properties`（真实值放这里，已写入 `.gitignore`，不进版本库）；
3. JVM 参数 `-Dkingview.config=/绝对路径/app.properties`（整份替换，便于一台机器挂多套环境）；
4. 单项覆盖：`-Dkingview.db.password=xxx` 或环境变量 `KINGVIEW_DB_PASSWORD`（键名 `.`→`_` 并大写）。

| 配置键 | 用途 | 说明 |
| --- | --- | --- |
| `pin.keyUpdate` | Google Key 台账「更新」按钮的口令 | 默认 `123456a`，建议现场更换 |
| `pin.import` | SN/IMEI 工具「导入数据库」口令 | 默认 `123456a`，建议现场更换 |
| `pin.admin` | 提权口令：解锁「本地数据库」勾选与清库 | 默认 `123456a`，**风险最高，现场务必更换** |
| `db.url` | 车间共享库地址 | `jdbc:mysql://192.168.0.10:3306/kv_db…` |
| `db.localUrl` | 本机库地址 | `jdbc:mysql://localhost:3306/kv_db…` |
| `db.username` | 数据库账号 | `root` |
| `db.password` | 车间共享库密码 | 旧值已移除，须自行填写 |
| `db.localPassword` | 本机库密码 | 旧值已移除，须自行填写 |

**未配置时的行为**（安全默认）：口令项缺失 → 对应操作直接拒绝，界面提示「未配置口令：请在 config/app.properties 设置 pin.xxx」，**不会**回落到任何内置口令；数据库密码缺失 → 连库失败并提示检查 `db.*`。

首次部署三步：

```bash
cp config/app.properties.example config/app.properties   # 1. 从模板生成（该文件不入库）
vi config/app.properties                                  # 2. 填入真实口令与库密码
java -Dkingview.config=/opt/kingview/app.properties -jar xxx.jar   # 3.（可选）指定配置位置
```

> 注意：旧版本把口令与库密码硬编码在源码中，`Initial commit`（`e46b950`）里仍保留这些历史值。若仓库曾公开，请**更换数据库密码**并按需把仓库转为私有——改代码无法删除已提交的历史。

---

## 二、功能实现清单

### A. Google Key 写入工具（ADB 通道）

面向 Qualcomm 平台：把 `keybox.xml` 里的 attestation key 安装进设备 keymaster，使设备具备 Google 认证密钥（Play Integrity / Key Attestation 可用）。

| # | 功能 | 实现要点 | 代码位置 |
| --- | --- | --- | --- |
| A1 | keybox 文件导入入库 | 读整个 XML，先校验必须同时含 `DeviceID` 与 `Keybox`；按 `<Keybox` 切分，取 `DeviceID="` 后 14 位作为设备号；按 deviceId 去重后写库，初始 `status=0`；进度回调 `序号:总数` | `Utils.parseGoogleKeyAndSaveTask` |
| A2 | 导入进度遮罩 | 透明模态层 + loading.gif，支持取消；解析失败时把取消按钮换成"关闭" | `loading/LoadingPanel` |
| A3 | 本地数据库自管理 | H2 文件库 `./data_key.db`，OrmLite `DaoManager` + `TableUtils.createTableIfNotExists` 自动建 `googlekey`、`device` 表；DAO 置空后自动重连（容错） | `Utils.initDatabase` |
| A4 | ADB 设备检测 | 起 `adb devices` 子进程，双线程读 stdout/stderr，1.8s 内解析到非空设备行即回调 `found`，否则回调 `empty` | `task/CheckDeviceTask` |
| A5 | 读取设备信息 / IMEI | `adb root` → 常驻 `adb shell` → `qseecom_sample_client v smplap64 14 1` → `1` → push 临时 keybox 到 `/data/keymaster_keybox.xml` → `LD_LIBRARY_PATH=/vendor/lib64/hw KmInstallKeybox …` → 解析回显中的 `Brand/Device/Imei/Meid/myDeviceID/SerialNum` 六项 | `task/ReadIMEITask` |
| A6 | 第一步：初始化设备 | `qseecom_sample_client v smplap64 15 1` → `y` → `reboot`，用于写入前清空/初始化 keymaster 环境 | `task/WriteGoogleKeyTask` |
| A7 | Key 选配策略 | 15 位 IMEI 先拼成"前 8 位 + 前 8 位"；先按该串找 `status=0` 的 key，找不到退化为"前 8 位 + 0 + 前 8 位"，再找不到就随机取一条 `status=0`；选中即置 `status=2`（已占用） | `Utils.genGoogleKeyFile` |
| A8 | 生成 keybox 文件 | 按 `{deviceId}_keymaster_keybox.xml` 输出，补 `<?xml?>` `<AndroidAttestation>` `<NumberOfKeyboxes>1</NumberOfKeyboxes>` 外壳，并给 PEM 头尾（EC/RSA PRIVATE KEY、CERTIFICATE）插入换行，保证格式合法 | `Utils.genGoogleKeyFile`、`genTempGoogleKeyFile` |
| A9 | 第二步：写入 Google Key | 起双读线程的常驻 shell → `qseecom_sample_client v smplap64 14 1` → push 文件 → `KmInstallKeybox /data/keymaster_keybox.xml {deviceId} true`；回显含 `InstallKeybox is done!` 判成功、`InstallKeybox Failed!` 判失败；成功后 `am start -n com.qualcomm.qti.kvcittest/.GoogleKeyWriteOkActvity` 拉起产测确认页 | `task/WriteGoogleKeyTask2` |
| A10 | 写入结果落库 | 成功：该 key `status=1`，并向 `device` 表记录 deviceId / sn / imei / 写入时间；失败：key 回落 `status=0`，界面提示 sn / IMEI / deviceId | `Utils.googleKeyWriteSucess`、`googleKeywriteOk`、`googleKeywriteFail` |
| A11 | 指令队列 | `ArrayBlockingQueue(1024)` 缓存待发 shell 指令，单独线程 `take()` 后写入进程 stdin 并 flush，实现异步顺序下发 | `WriteGoogleKeyTask2.sendAdbCmdShell` |
| A12 | Key 台账列表 | TableView 展示 id / deviceId / status；15 条/页上一页下一页；按 deviceId 精确搜索 | `GoogleKeyTool.searchByPage`、`Utils.searchTheGoogleKeyByPage` |
| A13 | 手工改状态 | 选中行回填 id / deviceId / status，输入口令（`config/app.properties` 的 `pin.keyUpdate`）后更新状态 | `GoogleKeyTool` 更新按钮、`Utils.updateGoogleKey` |
| A14 | 大文件流式解析（备用） | StAX `XMLStreamReader` 逐事件解析 Keybox → Key → PrivateKey / CertificateChain，避免大 XML 全量驻留内存（未接入主流程） | `Utils.parseLargeXML` |
| A15 | adb shell 手工测试 | 控制台交互式把每行输入转发进 `adb shell`，双线程回显，`exit` 退出 | `AdbTest.main11` |

**Key 状态机**：`0` 未使用 →（被选中出文件）`2` 已占用 →（写入成功）`1` 已写入；写入失败回落 `0`。

### B. SN / IMEI 写号工具（串口 AT 通道）

面向 Quectel 模组：把 KingView 的 SN / IMEI1 / IMEI2 写入模组，并维护"模组 SN ↔ KingView SN"的对应台账。

| # | 功能 | 实现要点 | 代码位置 |
| --- | --- | --- | --- |
| B1 | 串口枚举与打开 | `SerialPort.getCommPorts()` 列出"系统名 - 描述"填入下拉框，默认选最后一个；115200 / 8N1 / 无校验 / 无流控，置 DTR、RTS；打开失败给出换口或装驱动提示 | `WritSnIMEIWindow.bindPorts`、`start` |
| B2 | 串口读写引擎 | 独立读线程 10ms 轮询 `bytesAvailable`/`readBytes`，收到数据先按"当前待应答指令"分发给 `ReceiverListener`，再整体交给 UI 日志回调；写入自动补 `\r\n` 并回报写入字节数 | `serial/SerialBiz` |
| B3 | AT 指令定义 | 查询：`AT+EGMR=0,5`（SN）、`0,7`（IMEI1）、`0,10`（IMEI2）；写入：`AT+EGMR=1,5,"SN"`、`1,7,"IMEI1"`、`1,10,"IMEI2"` | `WritSnIMEIWindow` 常量与 `getInsert*` |
| B4 | 读当前设备信息 | 按 SN → IMEI → IMEI2 链式触发（`OperateActionNow` 状态机），从 `+EGMR:` 应答里按双引号截取，回填只读输入框 | 主按钮回调、`readIMEI`、`readIMEI2` |
| B5 | 目标信息查询与防重 | 用界面填写的 KV SN 查 `device_infor`：记录数≠1 提示"无法查询到对应的SN"；`status` 非 `0` 提示"本 SN 已写入到其他设备，请勿重复写入" | 主按钮回调 |
| B6 | 批量写号 | 取到目标记录后依次下发 IMEI2、IMEI1、SN 三条写入指令（每条间隔 1.1s），累计应答含 `OK` 达 3 次判通过 | `WritSnIMEIWindow` + `SerialBiz.addSendList` |
| B7 | 写号结果入库（事务） | `createSnAndJoin`：查重后插入 quectel 记录 + 原 KingView 记录置 `status=1` 并回填 `quectelsn` + 插入 `quetkv` 关联，三笔全成功才 `commit`，否则 `rollback` | `dao/DAOManager.createSnAndJoin` |
| B8 | Excel 批量导入 | POI 自适应 `.xlsx`（XSSF）/`.xls`（HSSF）；列 1/2/3 = Quectel SN/IMEI/IMEI2，列 5/6/7 = KingView SN/IMEI/IMEI2；支持字符串/数值/日期/布尔/公式单元格；入库条件：SN 非空、两个 IMEI 均 15 位；口令取 `pin.import` 或 `pin.admin` | `WritSnIMEIWindow` 导入按钮 |
| B9 | 导入任务异步化 | 每条数据交给 `SaveKvAndQuectelDeviceTask` 线程池执行：SN 不存在则新增；已存在且状态变化才补建 Quectel 关联，避免重复入库 | `task/SaveKvAndQuectelDeviceTask` |
| B10 | 一键清库 | 输入提权口令（`pin.admin`）后显示"本地数据库"勾选框，勾选时导入前 `deleteAll()` 清空 `device_infor` 与 `quetkv` | 同上 |
| B11 | Excel 导出 | XSSF 生成两段表头（第 1 行合并 A–C=Quectel、E–G=KingView，第 2 行 SN/IMEI/IMEI2），按 `type=kingview` 分页 20 条遍历、按 `quectelsn` 反查模组信息，自动列宽，输出 `data.xlsx` 并打开所在目录 | `WritSnIMEIWindow.exportFile` |
| B12 | 数据库双模式 | `ConnectionPool`（c3p0，maxPool 74 / min 8 / initial 6 / acquire 6 / maxStatements 240）可切本地 `localhost:3306/kv_db` 与远程 `192.168.0.10:3306/kv_db`；"测试数据库"按钮做连通性自检并建表 | `db/ConnectionPool`、`db/DBConfig`、`WritSnIMEIWindow` 测试按钮 |
| B13 | 台账数据访问层 | `BaseDAO<T>`（模板方法：表名 + ResultSet→实体映射）+ `DeviceInforDAO`（按 SN / SN+IMEI / 分页 / 全删）、`QuetKvDAO`（按 quetSn / kvSn / 组合 / 分页）、`UserDAO`（占位）；SQL 由 bean 的 `getXxxSQL()` 静态方法集中生成 | `writesnimei/dao/*` |
| B14 | 通用事务封装 | `TransactionManager.doInTransaction(callback)`：关自动提交 → 执行 → commit，异常 rollback 并抛出 | `dao/TransactionManager` |
| B15 | 操作日志面板 | 所有串口收发、SQL、状态都追加到可滚动 TextArea 并自动滚到底；支持清空 Log；Pass 绿色 / Fail 红色大字号状态栏；标题栏显示本机 IP | `WritSnIMEIWindow.appendLog`、`setStatus` |
| B16 | 资源释放 | "关闭串口"按钮与窗口关闭事件都会关闭 `SerialBiz` 和 `SerialPort`，避免串口占用 | `WritSnIMEIWindow.closeSerial` |
| B17 | TCP 写号服务（预留） | `ServerSocket:8888`，100 线程池，维护在线 socket 表，支持连接/断开/收发与 `exit` 断连广播 | `serial/SNIMEIServer` |

### C. 公共能力

| # | 功能 | 代码位置 |
| --- | --- | --- |
| C1 | 线程池统一调度 | `Utils.submitThread`（36 线程）、`summitCallable`（18 线程，带成功/失败回调） |
| C2 | 子进程命令执行 + 回显收集 | 各 Task 内的 `sendShell(List<String>)`，`redirectErrorStream(true)` 统一读流 |
| C3 | 双引号间取值 | `Utils.copyValueBetweenDivide`，用于从 `+EGMR: "xxx"` 提取 SN/IMEI |
| C4 | 时间格式化 | `DBConfig.fomateDateStr`，`yyyy-MM-dd HH:mm:ss:SSS` |

### D. 设备台账（维修查询 / 内部测试标记）

把"一台机器 ↔ 一把 key"落成可检索、可标记、可导出的台账，服务于售后返修与产线自检留痕。

| # | 功能 | 实现要点 | 代码位置 |
| --- | --- | --- | --- |
| D1 | 台账检索 | 关键词为空 → 按 id 倒序返回全部；非空 → 对 `sn` / `imei` / `deviceId` 三字段做精确匹配（`eq` + `or`），一次填任一串号即可定位 | `Utils.searchDevices` |
| D2 | 内部测试通过标记 | `pass=1` 写当前时间到 `testDate`、`pass=0` 清空；`remark` 仅在非 null 时覆盖（传 null 保留原值）；返回影响行数 | `Utils.markTestPass` |
| D3 | 台账表幂等升级 | 启动时对 `device` 表执行 `ALTER TABLE … ADD COLUMN IF NOT EXISTS` 补 `testPass / testDate / remark`，老库无需手工迁移；单列失败不阻断后续 | `Utils.upgradeDeviceTable` |
| D4 | 维修复用同一把 key | 按 IMEI 取最近一条写入记录，反查其 deviceId 对应的 key 重新出文件，**只读不改状态**；查不到再回落常规选配逻辑 | `Utils.reuseKeyFileForDevice`、`genGoogleKeyFile` |
| D5 | 按设备导出 key | 按 deviceId 精确取 key，复用 XML 外壳 + PEM 换行逻辑输出 `{deviceId}_keymaster_keybox.xml`，不改状态 | `Utils.exportKeyFileForDevice` |
| D6 | 台账导出 Excel | POI XSSF，10 列：序号 / Keybox DeviceID / SN / IMEI / IMEI2 / 写入时间 / Key 状态 / 内部测试 / 测试时间 / 备注，自动列宽 | `Utils.exportLedgerExcel` |
| D7 | 台账 UI 区 | 查询框（SN/IMEI/DeviceID）+ `TableView<Device>`（id/deviceId/sn/imei/testPass/写入时间/备注）+ 动作行（标记通过 / 取消标记 / 备注 / 导出该设备 Key / 导出台账）；根节点改为 `ScrollPane` 以容纳新增高度 | `GoogleKeyTool` 设备台账区、`refreshDeviceTable` |
| D8 | key 池耗尽保护 | 无 `status=0` 的 key 时返回 null，写 key 任务据此判失败并提示"请先导入更多 key"，不再抛空指针 | `Utils.genGoogleKeyFile`、`WriteGoogleKeyTask2` |

---

## 三、数据库设计

### 1. 本地 H2（Google Key 工具，`./data_key.db`）

| 表 | 字段 | 说明 |
| --- | --- | --- |
| `googlekey` | `id`(PK)、`deviceId`、`keyStr`(width 20000)、`status` | keyStr 为单条 `<Keybox …>` 原文；status 0/1/2 |
| `device` | `id`(PK)、`deviceId`、`sn`、`imei`、`imei2`、`initDate`、`testPass`、`testDate`、`remark` | 写入成功的设备流水，兼作维修台账：`deviceId` 关联所用 key，`testPass` 1 内部测试通过 / 0 未通过（默认 0），`testDate` 标记时间，`remark` 备注；后三列由启动时的 `ALTER TABLE` 幂等补齐 |

### 2. MySQL（SN/IMEI 工具，库名 `kv_db`）

| 表 | 关键字段 | 说明 |
| --- | --- | --- |
| `device_infor` | `id`、`sn`、`imei`、`imei2`、`meid`、`status`、`type`、`quectelsn`、`createTime`、`updateTime` | `type`：`kingview` / `quectel`；`status`：`0` 待写、`1` 已写；`quectelsn` 存已绑定的模组 SN |
| `quetkv` | `id`、`quetSn`、`kvSn`、`createTime` | 模组 SN ↔ KingView SN 绑定关系 |
| `users` | `id`、`name`、`email` | 仅示例/占位，主流程未使用 |

两张业务表都在程序启动/测试连接时 `CREATE TABLE IF NOT EXISTS` 自动创建。

---

## 四、关键业务流程

**Google Key 写入（每条设备）**

1. `导入文件&写入数据库`：选 keybox.xml → 切分入库（status=0）
2. `Google Key初始化设备(第一步)`：`adb root` + `qseecom_sample_client … 15 1` + `y` → 设备重启
3. `检测设备` → `获取IMEI`（可选，脚本里第一步已顺带读 IMEI）
4. `写入GoogleKey到设备（第二步）`：按 IMEI 选 key 出文件 → push → `KmInstallKeybox` → 判 `InstallKeybox is done!`
5. 成功：key 置 1、写 `device` 流水、拉起产测页；失败：key 回落 0 并提示
6. 台账核对：列表翻页 / 按 deviceId 搜 / 口令（`pin.keyUpdate`）改状态
7. 维修与自检：在"设备台账"区按 SN 或 IMEI 查到那台机器 → 打"内部测试通过"标记并写备注（可取消）→ 需要重写时用"导出该设备 Key"或直接再走第二步（同 IMEI 会自动复用原 key）→ 按需导出台账 Excel 留档

**SN / IMEI 写号（每条模组）**

1. `测试数据库`：连通本地或远程 `kv_db` 并建表
2. `导入数据库`（可选）：Excel → `device_infor`（KingView 侧 status=0，Quectel 侧 type=quectel）
3. `扫描端口` 选串口；在"请写入SN"里填 KV SN
4. `读取并写入SN/IMEI`：读当前 SN→IMEI1→IMEI2 → 查库校验（存在且未被占用）→ 下发 3 条写入 → 3 次 OK → Pass → 事务写库
5. `导出数据库`：导出 Quectel / KingView 两栏对照的 `data.xlsx`

---

## 五、代码结构与已知问题

```
src/main/java/com/example/kingview/demo/
├── StartMain.java                 # Google Key 工具入口
├── GoogleKeyTool.java             # Google Key 主窗口
├── AdbTest.java                   # adb shell 手工测试
├── bean/                          # H2 实体（GoogleKey、Device）
├── loading/LoadingPanel.java      # 导入进度遮罩
├── task/                          # ADB 任务：检测 / 读 IMEI / 初始化 / 写 key / 存台账
├── utils/Utils.java               # H2 初始化、解析入库、选 key、出文件、状态回写
└── writesnimei/
    ├── MainSnIMEIStart.java       # SN/IMEI 工具入口
    ├── WritSnIMEIWindow.java      # SN/IMEI 主窗口（串口 + Excel + 台账）
    ├── WriteSnIMEIUtils.java      # 残留工具类（方法体为空，含旧 MySQL 直连）
    ├── bean/  dao/  db/           # 实体、DAO、c3p0 连接池与配置
    └── serial/                    # SerialBiz 串口引擎、SNIMEIServer TCP 服务
```

**已知问题（改造前需注意）**

1. **缺 MySQL 驱动依赖**：`pom.xml` 未声明 `mysql-connector-java`，但 `ConnectionPool` 使用 `com.mysql.cj.jdbc.Driver`，需补 `com.mysql:mysql-connector-j` 才能跑通 SN/IMEI 工具的数据库功能。
2. ~~口令与数据库密码硬编码~~ **已修复**：口令与库密码已全部外置到 `config/app.properties`（见「配置说明」一节），源码中不再出现；但 `Initial commit` 的历史里仍有旧值，若仓库曾公开须更换数据库密码。
3. **SQL 字符串拼接**：所有 DAO 都用字符串拼 SQL，未参数化，存在注入与引号截断风险。
4. **疑似 NPE**：`WritSnIMEIWindow` 中把 `kvDeviceInfor` 置 `null` 后仍在提示语里调用 `getQuectelsn()`。
5. **字段赋值错误**：`ReadIMEITask`/`WriteGoogleKeyTask2` 里 `meid` 被赋成了键名 `"Meid"` 而非值。
6. **分页大表全量加载**：`Utils.searchTheGoogleKeyByPage` 用 `queryForAll().subList()`，数据量大时会全表进内存。
7. **`DeviceInforDAO.queryByPage(page,count)`（无 type 重载）** 循环前未 `rs.next()`，可能抛异常或漏首行。
8. **StAX 解析未加 `break`**：`Utils.parseLargeXML` 的 `switch` 存在穿透，且该方法未接入主流程。
9. **重复代码多**：`ReadIMEITask` 与 `WriteGoogleKeyTask2` 的 shell 通道、读线程、`sendShell` 几乎完全复制；两个 `QueryBySn` 重载亦重复。
10. **无自动化测试**：`src/test` 为空，`SNIMEIServer`、`WriteSnIMEIUtils`、`UserDAO` 属于未接入的半成品。
11. **反编译代码特征**：多数文件头带 "recreated from a .class file by IntelliJ IDEA" 注释，变量名与结构为反编译结果，可读性可进一步整理。
12. **key 台账只在工位本地**：`device` 台账存在本机 H2 文件库，MySQL 里没有 key 与 deviceId 的对应关系；要做到"任意一台电脑查某台机器用的哪把 key"，需补一层 H2→MySQL 同步。
13. **依赖版本必须对齐**：`Utils` 的 Excel 导出依赖 POI 5.2.3 + `xmlbeans 5.2.0`；classpath 里混入 POI 4.0.1 或 xmlbeans 3.0.2 会报 `NoSuchMethodError: XmlOptions.put` / `NoClassDefFoundError: DocumentFactory`。
14. **新列的迁移方式**：`testPass / testDate / remark` 靠运行时 `ALTER TABLE … ADD COLUMN IF NOT EXISTS` 补齐（H2 语法）；若把库换成 MySQL 需自备等价迁移脚本（MySQL 不支持列级 `IF NOT EXISTS`）。

---

## 版权与授权

**版权所有，作者保留一切权利。**

- 本工程**仅供研究与技术交流**使用，包括阅读源码、本地学习验证与内部技术讨论。
- **切勿商用**：不得将本工程或其衍生代码、二进制产物用于任何商业产品、商业服务、对外交付项目或收费场景。
- **商用需要许可**：确需商业使用（含内部生产环境的正式部署、二次开发后对外提供、集成进商业产品等），须事先取得**作者书面许可**，并就授权范围、期限与费用另行约定。
- 源码中出现的第三方组件（JavaFX、H2/OrmLite、c3p0、MySQL Connector/J、Apache POI、jSerialComm、adb 等）仍适用其各自的许可证，本说明不改变、也不替代这些许可证的要求。
- 源码文件头部已内置同一份中英双文的版权头注释；如再分发源码，请保留该注释与本节说明。

