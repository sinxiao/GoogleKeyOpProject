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

package com.example.kingview.demo;

import com.example.kingview.demo.bean.GoogleKey;
import com.example.kingview.demo.config.AppConfig;
import com.example.kingview.demo.loading.LoadingPanel;
import com.example.kingview.demo.task.CheckDeviceTask;
import com.example.kingview.demo.task.DataReceiveListener;
import com.example.kingview.demo.task.ReadIMEITask;
import com.example.kingview.demo.task.WriteGoogleKeyTask;
import com.example.kingview.demo.task.WriteGoogleKeyTask2;
import com.example.kingview.demo.utils.Utils;
import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.concurrent.WorkerStateEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

// 中文：Google Key 写入工具主窗口（660×880，纯代码搭界面）：顶部导入/初始化/检测/读参/写 key 按钮，中间 key 台账表格，底部提示与状态栏。
// EN: Main window of the Google Key writer (660x880, UI built in code): import/init/detect/read/write buttons on top, key ledger table in the middle, tip and status bar at the bottom.
public class GoogleKeyTool extends Application {
    private Button btnImportFile;
    private Button btnAdbClick;
    private Label tiplabel;
    private ExecutorService theadPool = Executors.newFixedThreadPool(12);
    private StackPane root;
    private StackPane loadingPane = null;
    private WriteGoogleKeyTask writeGoogleKeyTask = null;
    private WriteGoogleKeyTask2 writeGoogleKeyTask2;
    private TableView<GoogleKey> tableView;
    private int page = 1;
    private String imeiNow = "";
    private ReadIMEITask readIMEITask;

    // 中文：构建窗口、图标与全部控件，并注册每个按钮的事件回调；所有耗时动作都丢进 Utils 的线程池执行，避免卡住 UI 线程。
    // EN: Builds the window, icon and every control, then registers each button callback; all slow work is pushed to the Utils thread pools so the UI thread never blocks.
    public void start(final Stage stage) throws Exception {
        stage.setTitle("KingView GoogleKey 写入工具");
        VBox vbox = new VBox((double)20.0F);
        vbox.setPadding(new Insets((double)10.0F));
        HBox box = new HBox((double)20.0F);
        box.setPadding(new Insets((double)10.0F));
        this.btnImportFile = new Button("导入文件&写入数据库");
        this.btnImportFile.setVisible(false);
        VBox adbBox = new VBox((double)20.0F);
        adbBox.setPadding(new Insets((double)10.0F));
        this.btnAdbClick = new Button("Google Key初始化设备(第一步，等待设备重启)");
        this.btnAdbClick.setFont(new Font((double)26.0F));
        adbBox.getChildren().add(this.btnAdbClick);
        Button btnTestClick = new Button("写入GoogleKey到设备（第二步）");
        btnTestClick.setFont(new Font((double)26.0F));
        adbBox.getChildren().add(btnTestClick);
        btnTestClick.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                GoogleKeyTool.this.updateIMEIIntoGoogkey(GoogleKeyTool.this.imeiNow);
            }
        });
        this.btnImportFile.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent mouseEvent) {
                FileChooser fileChooser = new FileChooser();
                fileChooser.setTitle("选择Google key文件");
                fileChooser.setInitialDirectory(new File(System.getProperty("user.home")));
                File file = fileChooser.showOpenDialog(stage);
                if (file != null && file.exists()) {
                    final LoadingPanel loading = new LoadingPanel(stage);
                    loading.show();
                    Task<Void> task = Utils.parseGoogleKeyAndSaveTask(loading, file);
                    loading.setTask(task);
                    task.setOnSucceeded(new EventHandler<WorkerStateEvent>() {
                        public void handle(WorkerStateEvent event) {
                            loading.closeStage();
                        }
                    });
                    task.setOnFailed(new EventHandler<WorkerStateEvent>() {
                        public void handle(WorkerStateEvent event) {
                            loading.closeStage();
                        }
                    });
                    task.setOnCancelled(new EventHandler<WorkerStateEvent>() {
                        public void handle(WorkerStateEvent event) {
                            GoogleKeyTool.this.theadPool.shutdownNow();
                            GoogleKeyTool.this.theadPool = null;
                        }
                    });
                    if (GoogleKeyTool.this.theadPool == null) {
                        GoogleKeyTool.this.theadPool = Executors.newFixedThreadPool(12);
                    }

                    GoogleKeyTool.this.theadPool.submit(task);
                }

            }
        });
        this.btnAdbClick.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                List<String> result = Utils.executeAdbShell();
                String vv = "";

                for(String v : result) {
                    vv = vv + v + "\n";
                }

                System.out.println("vv >> " + vv);
                GoogleKeyTool.this.tiplabel.setText(vv);
                GoogleKeyTool.this.readIMEITask = new ReadIMEITask(new DataReceiveListener() {
                    public void receive(String data) {
                        final String imei = GoogleKeyTool.this.readIMEITask.getDevice().getImei();
                        System.out.println("get the imei >>> " + imei);
                        GoogleKeyTool.this.imeiNow = imei;
                        Platform.runLater(new Runnable() {
                            public void run() {
                                GoogleKeyTool.this.tiplabel.setText("获取IMEI：" + imei);
                            }
                        });
                        GoogleKeyTool.this.writeGoogleKeyTask = new WriteGoogleKeyTask();
                    }
                });
            }
        });
        box.getChildren().add(this.btnImportFile);
        vbox.getChildren().add(box);
        Button btnCheckDevice = new Button("检测设备");
        btnCheckDevice.setFont(new Font((double)26.0F));
        vbox.getChildren().add(btnCheckDevice);
        Button btnIMEITest = new Button("获取IMEI");
        btnIMEITest.setVisible(false);
        vbox.getChildren().add(btnIMEITest);
        final Label label = new Label("");
        vbox.getChildren().add(label);
        btnIMEITest.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                GoogleKeyTool.this.readIMEITask = new ReadIMEITask(new DataReceiveListener() {
                    public void receive(String data) {
                        final String imei = GoogleKeyTool.this.readIMEITask.getDevice().getImei();
                        GoogleKeyTool.this.imeiNow = imei;
                        System.out.println("get the imei >>> " + imei);
                        Platform.runLater(new Runnable() {
                            public void run() {
                                label.setText("get IMEI:: " + imei);
                            }
                        });
                    }
                });
            }
        });
        btnCheckDevice.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                new CheckDeviceTask(new CheckDeviceTask.FindDeviceCallback() {
                    public void found(final String data) {
                        Platform.runLater(new Runnable() {
                            public void run() {
                                label.setText(data);
                            }
                        });
                    }

                    public void empty() {
                        Platform.runLater(new Runnable() {
                            public void run() {
                                label.setText("没有找到设备");
                            }
                        });
                    }
                });
            }
        });
        vbox.getChildren().add(adbBox);
        HBox tipbox = new HBox((double)20.0F);
        tipbox.setPadding(new Insets((double)10.0F));
        this.tiplabel = new Label();
        this.tiplabel.setMinWidth((double)500.0F);
        this.tiplabel.setMinHeight((double)180.0F);
        this.tiplabel.setWrapText(true);
        this.tiplabel.setFont(new Font((double)28.0F));
        this.tiplabel.setTextAlignment(TextAlignment.LEFT);
        tipbox.getChildren().add(this.tiplabel);
        vbox.getChildren().add(tipbox);
        HBox inputPanel = new HBox((double)20.0F);
        Label label1 = new Label("DeviceID:");
        final TextField deviceIdTextField = new TextField();
        deviceIdTextField.setPrefWidth((double)130.0F);
        Button button = new Button("查找");
        button.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                final ObservableList<GoogleKey> data = FXCollections.observableArrayList();
                final String v = deviceIdTextField.getText();
                System.out.println("search : " + v);
                if (v.trim().equals("")) {
                    GoogleKeyTool.this.page = 1;
                    GoogleKeyTool.this.searchByPage();
                } else {
                    Platform.runLater(new Runnable() {
                        public void run() {
                            try {
                                if (Utils.googleKeysDao == null) {
//                                    Utils.initDatabase();
                                }

                                List<GoogleKey> keys = Utils.searchTheGoogleKeyByDeviceId(v);
                                if (keys != null) {
                                    System.out.println("search keys is not null,size: " + keys.size());
                                    data.addAll(keys);
                                    GoogleKeyTool.this.tableView.setItems(data);
                                } else {
                                    System.out.println("search keys is null ");
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }

                        }
                    });
                }

            }
        });
        Button next = new Button("下一页");
        next.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                GoogleKeyTool.this.page++;
                GoogleKeyTool.this.searchByPage();
            }
        });
        Button pre = new Button("上一页");
        pre.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                GoogleKeyTool.this.page--;
                if (GoogleKeyTool.this.page < 0) {
                    GoogleKeyTool.this.page = 1;
                }

                GoogleKeyTool.this.searchByPage();
            }
        });
        inputPanel.getChildren().add(label1);
        inputPanel.getChildren().add(deviceIdTextField);
        inputPanel.getChildren().add(button);
        inputPanel.getChildren().add(pre);
        inputPanel.getChildren().add(next);
        vbox.getChildren().add(inputPanel);
        new HBox((double)20.0F);
        TableColumn<GoogleKey, Integer> idCol = new TableColumn("id");
        idCol.setCellValueFactory(new PropertyValueFactory("id"));
        idCol.setPrefWidth((double)80.0F);
        TableColumn<GoogleKey, String> deviceIdCol = new TableColumn("deviceId");
        deviceIdCol.setCellValueFactory(new PropertyValueFactory("deviceId"));
        deviceIdCol.setPrefWidth((double)120.0F);
        TableColumn<GoogleKey, Integer> statusCol = new TableColumn("status");
        statusCol.setCellValueFactory(new PropertyValueFactory("status"));
        statusCol.setPrefWidth((double)80.0F);
        this.tableView = new TableView();
        this.tableView.getColumns().addAll(new TableColumn[]{idCol, deviceIdCol, statusCol});
        this.tableView.setPrefHeight((double)386.0F);
        vbox.getChildren().add(this.tableView);
        HBox dataDetial = new HBox((double)20.0F);
        final Label idLabel = new Label();
        final TextField deviceIdLabel = new TextField();
        deviceIdLabel.setPrefWidth((double)120.0F);
        deviceIdLabel.setEditable(false);
        final TextField statusField = new TextField();
        statusField.setPrefWidth((double)40.0F);
        Button update = new Button("更新");
        final Label updateTiplabel = new Label();
        final PasswordField passwordField = new PasswordField();
        passwordField.setPrefWidth((double)100.0F);
        update.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                // 中文：口令已外置到 config/app.properties 的 pin.keyUpdate，源码不再保留任何内置口令。
                // EN: The PIN now comes from pin.keyUpdate in config/app.properties; no built-in PIN remains in source.
                if (!AppConfig.isConfigured("pin.keyUpdate")) {
                    updateTiplabel.setText("未配置口令：请在 config/app.properties 设置 pin.keyUpdate");
                } else if (AppConfig.pinMatches(passwordField.getText(), "pin.keyUpdate")) {
                    String id = idLabel.getText();
                    String status = statusField.getText();
                    int v = Utils.updateGoogleKey(Integer.parseInt(id), Integer.parseInt(status));
                    if (v > 0) {
                        updateTiplabel.setText("更新成功");
                        GoogleKeyTool.this.searchByPage();
                    } else {
                        updateTiplabel.setText("更新失败");
                    }
                } else {
                    updateTiplabel.setText("密码不正确");
                }

            }
        });
        this.tableView.getSelectionModel().selectedItemProperty().addListener(new ChangeListener<GoogleKey>() {
            public void changed(ObservableValue<? extends GoogleKey> observable, GoogleKey oldValue, GoogleKey newValue) {
                if (newValue != null) {
                    idLabel.setText("" + newValue.getId());
                    deviceIdLabel.setText(newValue.getDeviceId());
                    statusField.setText("" + newValue.getStatus());
                }

            }
        });
        this.tableView.getSelectionModel().selectedItemProperty().addListener(new InvalidationListener() {
            public void invalidated(Observable observable) {
            }
        });
        dataDetial.getChildren().addAll(new Node[]{idLabel, deviceIdLabel, statusField, update, passwordField, updateTiplabel});
        vbox.getChildren().add(dataDetial);
        this.root = new StackPane();
        this.root.getChildren().add(vbox);
        Scene scene = new Scene(this.root, (double)660.0F, (double)880.0F);
        Image image = new Image(this.getClass().getResource("/image/icon.png").toExternalForm());
        stage.getIcons().add(image);
        stage.setScene(scene);
        stage.show();
    }

    // 中文：台账分页刷新：每页 15 条，通过 Utils.searchTheGoogleKeyByPage 取当前页数据后整体替换 TableView 的 items。
    // EN: Refreshes one ledger page (15 rows) through Utils.searchTheGoogleKeyByPage and replaces the TableView items wholesale.
    private void searchByPage() {
        if (this.page <= 0) {
            this.page = 1;
        }

        final ObservableList<GoogleKey> data = FXCollections.observableArrayList();
        Platform.runLater(new Runnable() {
            public void run() {
                try {
                    if (Utils.googleKeysDao == null) {
                        Utils.initDatabase();
                    }

                    List<GoogleKey> keys = Utils.searchTheGoogleKeyByPage(GoogleKeyTool.this.page, 15L);
                    if (keys != null) {
                        System.out.println("search keys is not null,size: " + keys.size());
                        data.addAll(keys);
                        GoogleKeyTool.this.tableView.setItems(data);
                    } else {
                        System.out.println("search keys is null ");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

            }
        });
    }

    // 中文：创建第二步写 key 任务并挂回调：回调文本含 fail 判失败，否则判成功，用读到的 SN / IMEI / deviceId 拼出提示语。
    // EN: Creates the step-2 write task with a callback: text containing fail means failure, anything else success; the tip is built from the SN / IMEI / deviceId read back from the device.
    private void updateIMEIIntoGoogkey(String imei) {
        this.writeGoogleKeyTask2 = new WriteGoogleKeyTask2(imei, new DataReceiveListener() {
            public void receive(String data) {
                if (data.contains("fail")) {
                    Platform.runLater(new Runnable() {
                        public void run() {
                            WriteGoogleKeyTask2.Device device = GoogleKeyTool.this.writeGoogleKeyTask2.getDevice();
                            String sn = device.getSerialNum();
                            String imei = device.getImei();
                            String deviceID = device.getMyDeviceID();
                            GoogleKeyTool.this.tiplabel.setText("写入失败. sn: " + sn + " ,IMEI:  " + imei + " ,deviceId: " + deviceID);
                        }
                    });
                } else {
                    Platform.runLater(new Runnable() {
                        public void run() {
                            WriteGoogleKeyTask2.Device device = GoogleKeyTool.this.writeGoogleKeyTask2.getDevice();
                            String sn = device.getSerialNum();
                            String imei = device.getImei();
                            String deviceID = device.getMyDeviceID();
                            GoogleKeyTool.this.tiplabel.setText("写入成功. sn: " + sn + " ,IMEI:  " + imei + " ,deviceId: " + deviceID);
                        }
                    });
                }

            }
        });
    }

    // 中文：JavaFX 标准入口封装，供 StartMain 调用。
    // EN: Thin wrapper around the JavaFX launcher, called by StartMain.
    public static void start(String[] args) {
        launch(args);
    }
}
