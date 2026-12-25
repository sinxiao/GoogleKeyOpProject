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

package com.example.kingview.demo.writesnimei;

import com.example.kingview.demo.config.AppConfig;
import com.example.kingview.demo.task.SaveKvAndQuectelDeviceTask;
import com.example.kingview.demo.utils.Utils;
import com.example.kingview.demo.writesnimei.bean.DeviceInfor;
import com.example.kingview.demo.writesnimei.dao.DAOManager;
import com.example.kingview.demo.writesnimei.db.ConnectionPool;
import com.example.kingview.demo.writesnimei.serial.SerialBiz;
import com.fazecast.jSerialComm.SerialPort;
import com.google.gson.Gson;

import java.awt.Desktop;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

// 中文：SN / IMEI 写号主窗口（640×800）：串口选择与 AT 收发、读当前参数、按 KV SN 查库校验、三条写入指令、Excel 导入导出、MySQL 台账与口令清库。
// EN: Main window of the SN / IMEI writer (640x800): port selection and AT traffic, reading current values, KV SN lookup and duplicate check, the three write commands, Excel import/export, the MySQL ledger and password-gated wiping.
public class WritSnIMEIWindow extends Application {
    private Label logLabel;
    private StringBuilder logStringBuilder = new StringBuilder();
    private static final String QUERY_SN = "AT+EGMR=0,5";
    private static final String QUERY_IMEI = "AT+EGMR=0,7";
    private static final String QUERY_IMEI2 = "AT+EGMR=0,10";
    private static final String INSERT_INFOR = "insert_infor";
    private static final String INSERT_SN = "AT+EGMR=1,5,";
    private String sn;
    private String imei;
    private String imei2;
    private String snwrite;
    private String imeiwrite;
    private String imei2write;
    private int ok = 0;
    private String OperateActionNow = "";
    private SerialBiz serialBiz;
    private ScrollPane scrollPane;
    private ChoiceBox<String> stringChoiceBox;
    private volatile CheckBox checkBox;
    private boolean checkLocal = false;
    private TextField imeiNowTextField;
    private TextField imei2NowTextField;
    private int dataIdx = 0;
    private String testSn = "P1Y24JU3V0001380P";
    private String testIMEI = "869867060081744";
    private String testIME2 = "869867060081751";
    private volatile boolean show = false;
    private volatile SerialPort serialPort;
    private volatile DeviceInfor kvDeviceInfor;
    private volatile DeviceInfor quectDeviceInfor;
    private Gson gson = new Gson();
    private Label statusLable;

    public static void main(String[] args) {
        launch(args);
    }

    // 中文：统一日志出口：追加到 TextArea 并滚到底，串口收发、SQL、状态都走这里。
    // EN: Single log outlet: appends to the TextArea and scrolls to the bottom; serial traffic, SQL and status all pass through it.
    private void appendLog(final String log) {
        Platform.runLater(new Runnable() {
            public void run() {
                WritSnIMEIWindow.this.logStringBuilder.append(log).append("\n");
                WritSnIMEIWindow.this.logLabel.setText(WritSnIMEIWindow.this.logStringBuilder.toString());
                WritSnIMEIWindow.this.scrollPane.setVvalue((double) 1.0F);
            }
        });
    }

    // 中文：拼写 SN 的 AT 指令：AT+EGMR=1,5,"SN"。
    // EN: Builds the SN write command: AT+EGMR=1,5,"SN".
    private String getInsertSN(String sn) {
        return "AT+EGMR=1,5,\"" + sn + "\"";
    }

    // 中文：拼写 IMEI1 的 AT 指令：AT+EGMR=1,7,"IMEI"。
    // EN: Builds the IMEI1 write command: AT+EGMR=1,7,"IMEI".
    private String getInsertIMEI(String imei) {
        return "AT+EGMR=1,7,\"" + imei + "\"";
    }

    // 中文：拼写 IMEI2 的 AT 指令：AT+EGMR=1,10,"IMEI2"。
    // EN: Builds the IMEI2 write command: AT+EGMR=1,10,"IMEI2".
    private String getInsertIMEI2(String imei2) {
        return "AT+EGMR=1,10,\"" + imei2 + "\"";
    }

    // 中文：清空日志区。
    // EN: Clears the log area.
    private void clearLog() {
        this.logStringBuilder = new StringBuilder("");
        this.logLabel.setText(this.logStringBuilder.toString());
    }

    // 中文：枚举系统串口："系统名 - 描述" 填入下拉框，默认选最后一个；打开失败时提示换口或装驱动。
    // EN: Enumerates serial ports as "system name - description", selects the last one by default, and hints at another port or a driver install when opening fails.
    private void bindPorts() {
        SerialPort[] ports = SerialPort.getCommPorts();
        this.appendLog("可用串口列表：" + ports.length);
        String portDefault = "";

        for (SerialPort port : ports) {
            String var10000 = port.getSystemPortName();
            String portStr = var10000 + " - " + port.getDescriptivePortName();
            this.appendLog(portStr);
            this.stringChoiceBox.getItems().add(portStr);
            portDefault = portStr;
        }

        this.stringChoiceBox.setValue(portDefault);
    }

    // 中文：搭建主界面并注册全部事件：测试数据库、导入数据库、扫描端口、读写 SN/IMEI、关闭串口、导出、清库；标题栏显示本机 IP。
    // EN: Builds the main window and wires every action: test DB, import, scan ports, read/write SN+IMEI, close port, export and wipe; the title shows the local IP.
    public void start(final Stage primaryStage) {
        Label iplabel = new Label();

        try {
            InetAddress inet4Address = Inet4Address.getLocalHost();
            String ip = inet4Address.getHostAddress();
            iplabel = new Label("IP: " + ip);
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }

        Button btnClearLog = new Button("清空Log");
        btnClearLog.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent mouseEvent) {
                WritSnIMEIWindow.this.clearLog();
            }
        });
        Button btnCloseSeria = new Button("关闭串口");
        Image image = new Image(this.getClass().getResource("/image/icon.png").toExternalForm());
        ImageView imageView = new ImageView(image);
        imageView.setFitWidth((double) 90.0F);
        imageView.setFitHeight((double) 50.0F);
        Label wid = new Label();
        wid.setPrefHeight((double) 10.0F);
        wid.setPrefWidth((double) 200.0F);
        btnCloseSeria.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent mouseEvent) {
                WritSnIMEIWindow.this.closeSerial();
            }
        });
        HBox headerBox = new HBox((double) 20.0F, new Node[]{iplabel, btnClearLog, btnCloseSeria, wid, imageView});
        Label label = new Label("Log:");
        label.setWrapText(true);
        this.logLabel = label;
        this.scrollPane = new ScrollPane();
        this.scrollPane.setContent(label);
        this.scrollPane.setFitToWidth(true);
        this.scrollPane.setPrefHeight((double) 200.0F);
        HBox hBox = new HBox((double) 20.0F);
        Button button = new Button("读取并写入SN/IMEI");
        button.setWrapText(true);
        this.stringChoiceBox = new ChoiceBox();
        this.stringChoiceBox.setPrefWidth((double) 300.0F);
        Button portButton = new Button("扫描端口");
        portButton.setPrefWidth((double) 80.0F);
        portButton.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent mouseEvent) {
                WritSnIMEIWindow.this.bindPorts();
            }
        });
        HBox portBox = new HBox((double) 10.0F, new Node[]{this.stringChoiceBox, portButton});
        button.setPrefWidth((double) 80.0F);
        button.setPrefHeight((double) 60.0F);
        hBox.getChildren().add(button);
        VBox vQuetbox = new VBox((double) 6.0F);
        Label localLabel = new Label("本设备读取信息:");
        vQuetbox.getChildren().add(localLabel);
        Label snLabel = new Label("SN:");
        final TextField snTextField = new TextField("");
        snTextField.setPrefWidth((double) 200.0F);
        snTextField.setEditable(false);
        HBox snLayout = new HBox(new Node[]{snLabel, snTextField});
        vQuetbox.getChildren().add(snLayout);
        Label imeiLabel = new Label("IMEI1:");
        final TextField imeiTextField = new TextField("");
        imeiTextField.setPrefWidth((double) 160.0F);
        imeiTextField.setEditable(false);
        HBox imeiLayout = new HBox(new Node[]{imeiLabel, imeiTextField});
        vQuetbox.getChildren().add(imeiLayout);
        Label imei2Label = new Label("IMEI2:");
        final TextField imei2TextField = new TextField("");
        imei2TextField.setPrefWidth((double) 160.0F);
        imei2TextField.setEditable(false);
        HBox imei2Layout = new HBox(new Node[]{imei2Label, imei2TextField});
        vQuetbox.getChildren().add(imei2Layout);
        hBox.getChildren().add(vQuetbox);
        VBox kvBox = new VBox((double) 6.0F);
        Label kvLabel = new Label("设备写入信息:");
        kvBox.getChildren().add(kvLabel);
        Label snkvLabel = new Label("请写入SN: ");
        snkvLabel.setTextFill(Color.RED);
        final TextField snkvTextField = new TextField("");
        snkvTextField.setPrefWidth((double) 160.0F);
        BackgroundFill backgroundFill = new BackgroundFill(Color.GREEN, CornerRadii.EMPTY, new Insets((double) 6.0F, (double) 6.0F, (double) 6.0F, (double) 6.0F));
        new Background(new BackgroundFill[]{backgroundFill});
        snkvTextField.setStyle("-fx-border-color: black; -fx-border-width: 2px; -fx-border-style: solid;");
        HBox snkvLayout = new HBox(new Node[]{snkvLabel, snkvTextField});
        kvBox.getChildren().add(snkvLayout);
        Label imeikvLabel = new Label("IMEI1:");
        final TextField imeikvTextField = new TextField("");
        imeikvTextField.setPrefWidth((double) 160.0F);
        imeikvTextField.setEditable(false);
        HBox imeikvLayout = new HBox(new Node[]{imeikvLabel, imeikvTextField});
        kvBox.getChildren().add(imeikvLayout);
        Label imei2kvLabel = new Label("IMEI2:");
        final TextField imei2kvTextField = new TextField("");
        imei2kvTextField.setPrefWidth((double) 160.0F);
        imei2kvTextField.setEditable(false);
        HBox imei2kvLayout = new HBox(new Node[]{imei2kvLabel, imei2kvTextField});
        kvBox.getChildren().add(imei2kvLayout);
        hBox.getChildren().add(kvBox);
        HBox kvHbox = new HBox((double) 20.0F);
        Button writeButton = new Button("读取当前设备信息");
        writeButton.setWrapText(true);
        writeButton.setPrefWidth((double) 80.0F);
        writeButton.setPrefHeight((double) 60.0F);
        kvHbox.getChildren().add(writeButton);
        VBox nowBox = new VBox((double) 6.0F);
        Label snNowLabel = new Label("SN:");
        final TextField snNowTextField = new TextField("");
        snNowTextField.setPrefWidth((double) 160.0F);
        snNowTextField.setEditable(false);
        HBox snNowLayout = new HBox(new Node[]{snNowLabel, snNowTextField});
        nowBox.getChildren().add(snNowLayout);
        Label imeiNowLabel = new Label("IMEI1:");
        this.imeiNowTextField = new TextField("");
        this.imeiNowTextField.setPrefWidth((double) 160.0F);
        this.imeiNowTextField.setEditable(false);
        HBox imeiNowLayout = new HBox(new Node[]{imeiNowLabel, this.imeiNowTextField});
        nowBox.getChildren().add(imeiNowLayout);
        Label imei2NowLabel = new Label("IMEI2:");
        this.imei2NowTextField = new TextField("");
        this.imei2NowTextField.setPrefWidth((double) 160.0F);
        this.imei2NowTextField.setEditable(false);
        HBox imei2NowLayout = new HBox(new Node[]{imei2NowLabel, this.imei2NowTextField});
        nowBox.getChildren().add(imei2NowLayout);
        kvHbox.getChildren().add(nowBox);
        Label divider = new Label("=======================================================");
        Label divider2 = new Label("=======================================================");
        Label divider3 = new Label("=======================================================");
        writeButton.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                WritSnIMEIWindow.this.closeSerial();
                if (WritSnIMEIWindow.this.stringChoiceBox.getItems().size() == 0) {
                    WritSnIMEIWindow.this.bindPorts();
                }

                String portStr = ((String) WritSnIMEIWindow.this.stringChoiceBox.getValue()).split("-")[0].trim();
                WritSnIMEIWindow.this.serialPort = SerialPort.getCommPort(portStr);
                WritSnIMEIWindow.this.serialPort.setComPortParameters(115200, 8, 1, 0, true);
                WritSnIMEIWindow.this.serialPort.setComPortTimeouts(1, 20000, 20000);
                if (WritSnIMEIWindow.this.serialPort.openPort()) {
                    WritSnIMEIWindow.this.serialPort.setDTR();
                    WritSnIMEIWindow.this.serialPort.setRTS();
                    WritSnIMEIWindow.this.appendLog("串口已打开");
                    WritSnIMEIWindow.this.serialBiz = new SerialBiz(WritSnIMEIWindow.this.serialPort, new SerialBiz.DataRevceiverListener() {
                        public void onDataReceiver(String data) {
                        }

                        public void sendLog(String log) {
                            WritSnIMEIWindow.this.appendLog(log);
                        }

                        public void sendDataOk(int size, String sendedData) {
                        }
                    });
                    (new Thread(new Runnable() {
                        public void run() {
                            try {
                                Thread.sleep(1000L);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }

                            WritSnIMEIWindow.this.serialBiz.sendData("AT+EGMR=0,5", new SerialBiz.ReceiverListener() {
                                public void onReceivedData(String data) {
                                    String sn = Utils.copyValueBetweenDivide(data, "\"");
                                    if (sn != "") {
                                        snNowTextField.setText(sn);
                                        WritSnIMEIWindow.this.readIMEI();
                                    }

                                }
                            });
                        }
                    })).start();
                } else {
                    WritSnIMEIWindow.this.appendLog("无法打开串口,请切换串口或安装驱动后尝试。");
                }

            }
        });
        this.statusLable = new Label("");
        this.statusLable.setFont(new Font("Arial", (double) 26.0F));
        this.statusLable.setPrefHeight((double) 100.0F);
        this.statusLable.setWrapText(true);
        Button dbImport = new Button("导入数据库");
        final PasswordField dbPwd = new PasswordField();
        dbPwd.setPrefWidth((double) 60.0F);
        dbImport.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent mouseEvent) {
                String pwd = dbPwd.getText();
                // 中文：导入口令取 pin.import 或 pin.admin（保持旧版“普通口令即可导入、提权口令另行解锁清库”的语义），未配置则直接拒绝。
                // EN: Import accepts pin.import or pin.admin, keeping the old semantics (a normal PIN imports, the privileged one unlocks wiping); nothing configured means refusal.
                if (!AppConfig.anyPinConfigured("pin.import", "pin.admin")) {
                    WritSnIMEIWindow.this.appendLog("未配置口令：请在 config/app.properties 设置 pin.import / pin.admin");
                } else if (!AppConfig.pinMatches(pwd, "pin.import", "pin.admin")) {
                    WritSnIMEIWindow.this.appendLog("密码不正确");
                } else {
                    FileChooser fileChooser = new FileChooser();
                    fileChooser.setTitle("导入EXCEL文件");
                    fileChooser.setInitialDirectory(new File(System.getProperty("user.home")));
                    File file = fileChooser.showOpenDialog(primaryStage);
                    if (file != null && file.exists()) {
                        String path = file.getAbsolutePath();
                        Workbook workbook = new XSSFWorkbook();

                        try {
                            FileInputStream inputStream = new FileInputStream(file);
                            if (path.endsWith(".xlsx")) {
                                workbook = new XSSFWorkbook(inputStream);
                            } else {
                                workbook = new HSSFWorkbook(inputStream);
                            }

                            if (WritSnIMEIWindow.this.checkLocal && WritSnIMEIWindow.this.checkBox.isSelected()) {
                                DAOManager.getDeviceInforDAO().deleteAll();
                                DAOManager.getQuetKvDAO().deleteAll();
                                WritSnIMEIWindow.this.appendLog("清除数据库数据...");
                            }

                            Sheet firstSheet = workbook.getSheetAt(0);
                            int pos = 0;

                            for (Row row : firstSheet) {
                                int cellIdx = 0;
                                DeviceInfor quectelDevice = new DeviceInfor();
                                DeviceInfor deviceInfor = new DeviceInfor();

                                for (Cell cell : row) {
                                    ++cellIdx;
                                    CellType cellType = cell.getCellType();
                                    String v = "";
                                    double number = (double) 0.0F;
                                    switch (cellType) {
                                        case STRING:
                                            v = cell.getStringCellValue();
                                            break;
                                        case NUMERIC:
                                            if (DateUtil.isCellDateFormatted(cell)) {
                                                Date var33 = cell.getDateCellValue();
                                            } else {
                                                number = cell.getNumericCellValue();
                                                v = String.format("%.0f", number);
                                            }
                                            break;
                                        case BOOLEAN:
                                            boolean bl = cell.getBooleanCellValue();
                                        case FORMULA:
                                    }

                                    System.out.println(cellIdx + " : " + v);
                                    if (v != null && v.trim() != "" && v.length() > 4) {
                                        if (cellIdx == 1) {
                                            quectelDevice.setSn(v);
                                        } else if (cellIdx == 2) {
                                            quectelDevice.setImei(v);
                                        } else if (cellIdx == 3) {
                                            quectelDevice.setImei2(v);
                                        } else if (cellIdx == 6) {
                                            deviceInfor.setImei(v);
                                        } else if (cellIdx == 7) {
                                            deviceInfor.setImei2(v);
                                        } else if (cellIdx == 5) {
                                            deviceInfor.setSn(v);
                                        }
                                    }
                                }

                                if (quectelDevice.getSn() != null && quectelDevice.getSn() != "") {
                                    deviceInfor.setQuectelsn(quectelDevice.getSn());
                                    deviceInfor.setStatus("1");
                                    quectelDevice.setType("quectel");
                                } else {
                                    deviceInfor.setStatus("0");
                                }

                                deviceInfor.setType("kingview");
                                if (deviceInfor.getSn() != "" && deviceInfor.getImei().length() == 15 && deviceInfor.getImei2().length() == 15) {
                                    ++pos;
                                    WritSnIMEIWindow.this.appendLog("导入数据：" + deviceInfor.getSn());
                                    WritSnIMEIWindow.this.appendLog("导入数据第" + pos);
                                    new SaveKvAndQuectelDeviceTask(deviceInfor, quectelDevice);
                                }
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        } finally {
                            WritSnIMEIWindow.this.appendLog("导入数据库成功");
                            if (workbook != null) {
                                try {
                                    workbook.close();
                                } catch (IOException e) {
                                    e.printStackTrace();
                                }
                            }

                        }
                    }
                }

            }
        });
        Button exportBtn = new Button("导出数据库");
        exportBtn.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent mouseEvent) {
                WritSnIMEIWindow.this.setStatus("开始导出数据到文件");
                (new Thread(new Runnable() {
                    public void run() {
                        WritSnIMEIWindow.this.exportFile();
                    }
                })).start();
            }
        });
        this.checkBox = new CheckBox("本地数据库");
        this.checkBox.setSelected(true);
        this.checkBox.setVisible(false);
        Button testDb = new Button("测试数据库");
        testDb.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent mouseEvent) {
                String pwd = dbPwd.getText();
                // 中文：提权口令 pin.admin 决定是否放出“本地数据库”勾选与清库能力。
                // EN: The privileged PIN pin.admin reveals the "local database" checkbox and the wipe capability.
                if (AppConfig.pinMatches(pwd, "pin.admin")) {
                    WritSnIMEIWindow.this.checkBox.setVisible(true);
                    WritSnIMEIWindow.this.checkLocal = true;
                } else {
                    WritSnIMEIWindow.this.checkLocal = false;
                }

                WritSnIMEIWindow.this.setStatus("loading...");
                ConnectionPool.init();
                (new Thread(new Runnable() {
                    public void run() {
                        try {
                            if (WritSnIMEIWindow.this.checkLocal) {
                                boolean select = WritSnIMEIWindow.this.checkBox.isSelected();
                                if (select) {
                                    ConnectionPool.setLocal(true);
                                } else {
                                    ConnectionPool.setLocal(false);
                                }
                            }

                            Connection connection = ConnectionPool.getConnection();
                            if (connection != null) {
                                Platform.runLater(new Runnable() {
                                    public void run() {
                                        boolean select = WritSnIMEIWindow.this.checkBox.isSelected();
                                        if (!select) {
                                            WritSnIMEIWindow.this.setStatus("远程数据库连接成功");
                                        } else {
                                            WritSnIMEIWindow.this.setStatus("数据库连接成功");
                                        }

                                        DAOManager.initFirst();
                                    }
                                });
                            } else {
                                Platform.runLater(new Runnable() {
                                    public void run() {
                                        WritSnIMEIWindow.this.setStatus("数据库连接失败：请检查 config/app.properties 中的 db.* 配置（库名 kv_db，端口 3306）");
                                    }
                                });
                            }

                            connection.close();
                        } catch (Exception e) {
                            Platform.runLater(new Runnable() {
                                public void run() {
                                    WritSnIMEIWindow.this.setStatus("数据库连接失败：请检查 config/app.properties 中的 db.* 配置（库名 kv_db，端口 3306）");
                                }
                            });
                            e.printStackTrace();
                        }

                    }
                })).start();
            }
        });
        HBox hboxDB = new HBox((double) 20.0F, new Node[]{dbImport, dbPwd, exportBtn, testDb, this.checkBox});
        button.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                WritSnIMEIWindow.this.appendLog("读取端口中...");
                WritSnIMEIWindow.this.closeSerial();
                WritSnIMEIWindow.this.setStatus("");
                WritSnIMEIWindow.this.show = false;
                if (WritSnIMEIWindow.this.stringChoiceBox.getItems().size() == 0) {
                    WritSnIMEIWindow.this.bindPorts();
                }

                if (WritSnIMEIWindow.this.stringChoiceBox.getItems().size() > 0) {
                    String portStr = ((String) WritSnIMEIWindow.this.stringChoiceBox.getValue()).split("-")[0].trim();
                    WritSnIMEIWindow.this.appendLog("连接串口: " + portStr);
                    WritSnIMEIWindow.this.serialPort = SerialPort.getCommPort(portStr);
                    snTextField.setText("");
                    imeiTextField.setText("");
                    imei2TextField.setText("");
                    imeikvTextField.setText("");
                    imei2kvTextField.setText("");
                    WritSnIMEIWindow.this.serialPort.setComPortParameters(115200, 8, 1, 0, true);
                    WritSnIMEIWindow.this.serialPort.setComPortTimeouts(1, 20000, 20000);
                    if (!WritSnIMEIWindow.this.serialPort.openPort()) {
                        WritSnIMEIWindow.this.appendLog("无法打开串口,请切换串口重试，或安装驱动后尝试。");
                        return;
                    }

                    WritSnIMEIWindow.this.serialPort.setDTR();
                    WritSnIMEIWindow.this.serialPort.setRTS();
                    WritSnIMEIWindow.this.appendLog("串口已打开");
                    final String cmd = "AT+EGMR=0,5";
                    WritSnIMEIWindow.this.serialBiz = new SerialBiz(WritSnIMEIWindow.this.serialPort, new SerialBiz.DataRevceiverListener() {
                        public void onDataReceiver(final String data) {
                            Platform.runLater(new Runnable() {
                                public void run() {
                                    WritSnIMEIWindow.this.appendLog("接受到数据:" + data);
                                }
                            });
                            if (data.contains("+EGMR:")) {
                                if (WritSnIMEIWindow.this.OperateActionNow.equals("AT+EGMR=0,5")) {
                                    WritSnIMEIWindow.this.sn = Utils.copyValueBetweenDivide(data, "\"");
                                    WritSnIMEIWindow.this.OperateActionNow = "AT+EGMR=0,7";
                                    WritSnIMEIWindow.this.serialBiz.sendData("AT+EGMR=0,7");
                                } else if (WritSnIMEIWindow.this.OperateActionNow.equals("AT+EGMR=0,7")) {
                                    WritSnIMEIWindow.this.imei = Utils.copyValueBetweenDivide(data, "\"");
                                    WritSnIMEIWindow.this.OperateActionNow = "AT+EGMR=0,10";
                                    WritSnIMEIWindow.this.serialBiz.sendData("AT+EGMR=0,10");
                                } else if (WritSnIMEIWindow.this.OperateActionNow.equals("AT+EGMR=0,10")) {
                                    WritSnIMEIWindow.this.imei2 = Utils.copyValueBetweenDivide(data, "\"");
                                    snTextField.setText(WritSnIMEIWindow.this.sn);
                                    imeiTextField.setText(WritSnIMEIWindow.this.imei);
                                    imei2TextField.setText(WritSnIMEIWindow.this.imei2);
                                    String kvsn = snkvTextField.getText().trim();

                                    try {
                                        List<DeviceInfor> deviceInfors = null;

                                        try {
                                            deviceInfors = DAOManager.getDeviceInforDAO().queryBySn(kvsn);
                                        } catch (Exception e) {
                                            e.printStackTrace();
                                        }

                                        if (deviceInfors.size() == 1) {
                                            WritSnIMEIWindow.this.kvDeviceInfor = (DeviceInfor) deviceInfors.get(0);
                                            if (!WritSnIMEIWindow.this.kvDeviceInfor.getStatus().equals("0")) {
                                                WritSnIMEIWindow.this.kvDeviceInfor = null;
                                                Platform.runLater(new Runnable() {
                                                    public void run() {
                                                        WritSnIMEIWindow.this.setStatus(false);
                                                        WritSnIMEIWindow.this.showAlertInfo("本SN号已经写入到其他设备(" + WritSnIMEIWindow.this.kvDeviceInfor.getQuectelsn() + ")，请勿重复写入。（KV SN 和 Key 状态有误）");
                                                    }
                                                });
                                            }
                                        } else {
                                            WritSnIMEIWindow.this.kvDeviceInfor = null;
                                            Platform.runLater(new Runnable() {
                                                public void run() {
                                                    WritSnIMEIWindow.this.setStatus(false);
                                                    WritSnIMEIWindow.this.showAlertInfo("无法查询到对应的SN信息");
                                                }
                                            });
                                        }
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }

                                    if (WritSnIMEIWindow.this.kvDeviceInfor != null) {
                                        snkvTextField.setText(WritSnIMEIWindow.this.kvDeviceInfor.getSn());
                                        imeikvTextField.setText(WritSnIMEIWindow.this.kvDeviceInfor.getImei());
                                        imei2kvTextField.setText(WritSnIMEIWindow.this.kvDeviceInfor.getImei2());
                                        List<String> cmds = new ArrayList();
                                        cmds.add(WritSnIMEIWindow.this.getInsertIMEI2(WritSnIMEIWindow.this.kvDeviceInfor.getImei2()));
                                        cmds.add(WritSnIMEIWindow.this.getInsertIMEI(WritSnIMEIWindow.this.kvDeviceInfor.getImei()));
                                        cmds.add(WritSnIMEIWindow.this.getInsertSN(WritSnIMEIWindow.this.kvDeviceInfor.getSn()));
                                        WritSnIMEIWindow.this.OperateActionNow = "insert_infor";
                                        WritSnIMEIWindow.this.serialBiz.addSendList(cmds);
                                    }
                                }
                            }

                            if (WritSnIMEIWindow.this.OperateActionNow.equals("insert_infor")) {
                                if (data.toLowerCase().contains("ok")) {
                                    WritSnIMEIWindow.this.ok++;
                                }

                                if (WritSnIMEIWindow.this.ok >= 3 && WritSnIMEIWindow.this.kvDeviceInfor != null) {
                                    WritSnIMEIWindow.this.quectDeviceInfor = new DeviceInfor();
                                    WritSnIMEIWindow.this.quectDeviceInfor.setSn(WritSnIMEIWindow.this.sn);
                                    WritSnIMEIWindow.this.quectDeviceInfor.setImei(WritSnIMEIWindow.this.imei);
                                    WritSnIMEIWindow.this.quectDeviceInfor.setImei2(WritSnIMEIWindow.this.imei2);
                                    WritSnIMEIWindow.this.kvDeviceInfor.setQuectelsn(WritSnIMEIWindow.this.sn);
                                    DAOManager.createSnAndJoin(WritSnIMEIWindow.this.quectDeviceInfor, WritSnIMEIWindow.this.kvDeviceInfor);
                                    WritSnIMEIWindow.this.appendLog("读写成功，并保存到数据库中。");
                                    Platform.runLater(new Runnable() {
                                        public void run() {
                                            WritSnIMEIWindow.this.setStatus(true);
                                        }
                                    });
                                } else {
                                    Platform.runLater(new Runnable() {
                                        public void run() {
                                        }
                                    });
                                }
                            }

                        }

                        public void sendLog(final String log) {
                            Platform.runLater(new Runnable() {
                                public void run() {
                                    WritSnIMEIWindow.this.appendLog(log);
                                }
                            });
                            if (log.equals("接受监听中0")) {
                                Platform.runLater(new Runnable() {
                                    public void run() {
                                        WritSnIMEIWindow.this.OperateActionNow = "AT+EGMR=0,5";
                                        WritSnIMEIWindow.this.serialBiz.sendData(cmd);
                                    }
                                });
                            }

                        }

                        public void sendDataOk(final int size, final String sendedData) {
                            Platform.runLater(new Runnable() {
                                public void run() {
                                    WritSnIMEIWindow.this.appendLog("发送 " + sendedData + "  成功." + size);
                                }
                            });
                        }
                    });
                }

            }
        });
        VBox root = new VBox((double) 20.0F, new Node[]{headerBox, this.scrollPane, divider, portBox, hBox, divider2, kvHbox, divider3, this.statusLable, hboxDB});
        root.setPadding(new Insets((double) 16.0F, (double) 16.0F, (double) 16.0F, (double) 16.0F));
        Scene scene = new Scene(root, (double) 640.0F, (double) 800.0F);
        primaryStage.setTitle("KV_SN_IMEI_TOOL_V1.0");
        primaryStage.setScene(scene);
        Image imageP = new Image(this.getClass().getResource("/image/icon.png").toExternalForm());
        primaryStage.getIcons().add(imageP);
        primaryStage.setOnCloseRequest(new EventHandler<WindowEvent>() {
            public void handle(WindowEvent windowEvent) {
                WritSnIMEIWindow.this.closeSerial();
            }
        });
        primaryStage.show();
    }

    private void readIMEI() {
        this.serialBiz.sendData("AT+EGMR=0,7", new SerialBiz.ReceiverListener() {
            public void onReceivedData(String data) {
                final String imei = Utils.copyValueBetweenDivide(data, "\"");
                if (imei != "") {
                    Platform.runLater(new Runnable() {
                        public void run() {
                            WritSnIMEIWindow.this.imeiNowTextField.setText(imei);
                        }
                    });
                    WritSnIMEIWindow.this.readIMEI2();
                }

            }
        });
    }

    private void readIMEI2() {
        this.serialBiz.sendData("AT+EGMR=0,10", new SerialBiz.ReceiverListener() {
            public void onReceivedData(String data) {
                final String imei = Utils.copyValueBetweenDivide(data, "\"");
                if (imei != "") {
                    Platform.runLater(new Runnable() {
                        public void run() {
                            WritSnIMEIWindow.this.imei2NowTextField.setText(imei);
                        }
                    });
                }

            }
        });
    }

    private void exportFile() {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("sheet1");
        Row headerItem = sheet.createRow(0);
        headerItem.createCell(0).setCellValue("Quectel");
        headerItem.createCell(1);
        headerItem.createCell(2);
        headerItem.createCell(3);
        headerItem.createCell(4).setCellValue("KingView");
        headerItem.createCell(5);
        headerItem.createCell(6);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 2));
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 4, 6));
        Row header = sheet.createRow(1);
        header.createCell(0).setCellValue("SN");
        header.createCell(1).setCellValue("IMEI");
        header.createCell(2).setCellValue("IMEI2");
        header.createCell(3).setCellValue("   ");
        header.createCell(4).setCellValue("SN");
        header.createCell(5).setCellValue("IMEI");
        header.createCell(6).setCellValue("IMEI2");

        try {
            new ArrayList();
            int page = 1;
            this.dataIdx = 2;

            List pageData;
            do {
                pageData = DAOManager.getDeviceInforDAO().queryByPage(page, 20, "kingview");

                for (Object obj : pageData) {
                    DeviceInfor device = (DeviceInfor) obj;
                    Row dataRow = sheet.createRow(this.dataIdx);
                    if (device.getQuectelsn() != null && !device.getQuectelsn().equals("")) {
                        DeviceInfor quectel = (DeviceInfor) DAOManager.getDeviceInforDAO().queryBySn(device.getQuectelsn()).get(0);
                        dataRow.createCell(0).setCellValue(quectel.getSn());
                        dataRow.createCell(1).setCellValue(quectel.getImei());
                        dataRow.createCell(2).setCellValue(quectel.getImei2());
                        dataRow.createCell(3).setCellValue("    ");
                        dataRow.createCell(4).setCellValue(device.getSn());
                        dataRow.createCell(5).setCellValue(device.getImei());
                        dataRow.createCell(6).setCellValue(device.getImei2());
                    } else {
                        dataRow.createCell(0).setCellValue("");
                        dataRow.createCell(1).setCellValue("");
                        dataRow.createCell(2).setCellValue("");
                        dataRow.createCell(3).setCellValue("    ");
                        dataRow.createCell(4).setCellValue(device.getSn());
                        dataRow.createCell(5).setCellValue(device.getImei());
                        dataRow.createCell(6).setCellValue(device.getImei2());
                    }

                    ++this.dataIdx;
                    System.out.println("dataIdx:" + this.dataIdx);
                    Platform.runLater(new Runnable() {
                        public void run() {
                            int nowIdx = WritSnIMEIWindow.this.dataIdx - 1;
                            WritSnIMEIWindow.this.setStatus("导出数据:" + nowIdx);
                        }
                    });
                }

                ++page;
            } while (pageData.size() != 0);

            for (int ii = 0; ii < 10; ++ii) {
                sheet.autoSizeColumn(ii);
            }

            try {
                final File file = new File("data.xlsx");
                FileOutputStream fileOut = new FileOutputStream(file);

                try {
                    workbook.write(fileOut);
                } catch (IOException e) {
                    e.printStackTrace();
                } finally {
                    try {
                        fileOut.flush();
                        fileOut.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }

                }

                Platform.runLater(new Runnable() {
                    public void run() {
                        int nowIdx = WritSnIMEIWindow.this.dataIdx;
                        WritSnIMEIWindow.this.setStatus("导出数据:" + nowIdx + ",\n 路径 : " + file.getAbsolutePath());

                        try {
                            File file1 = new File("data.xlsx");
                            if (file1.exists()) {
                                File pathP = new File((new File(file1.getAbsolutePath())).getParentFile().getAbsolutePath());
                                Desktop.getDesktop().open(pathP);
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }

                    }
                });
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            } finally {
                try {
                    workbook.close();
                    this.appendLog("导出数据库成功");
                } catch (IOException e) {
                    e.printStackTrace();
                }

            }
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    private void closeSerial() {
        if (this.serialBiz != null) {
            this.serialBiz.close();
            this.serialBiz = null;
        }

        if (this.serialPort != null) {
            this.serialPort.closePort();
            this.serialPort = null;
        }

    }

    private void showAlertInfo(String info) {
        final Alert alert = new Alert(AlertType.INFORMATION);
        alert.setHeaderText((String) null);
        alert.setTitle("KingView信息");
        alert.setContentText(info);
        Platform.runLater(new Runnable() {
            public void run() {
                alert.showAndWait();
            }
        });
    }

    private void showDoneInfo() {
        if (!this.show) {
            this.show = true;
            this.showAlertInfo("查询和写入SN，IMEI已完成！");
        }

    }

    private void setStatus(String infor) {
        System.out.println("infor : " + infor);
        this.statusLable.setTextFill(Color.BLACK);
        this.statusLable.setText(infor);
        this.appendLog(infor);
    }

    private void setStatus(boolean pass) {
        if (pass) {
            this.statusLable.setText("Pass");
            this.statusLable.setTextFill(Color.GREEN);
        } else {
            this.statusLable.setText("Fail");
            this.statusLable.setTextFill(Color.RED);
        }

    }
}
