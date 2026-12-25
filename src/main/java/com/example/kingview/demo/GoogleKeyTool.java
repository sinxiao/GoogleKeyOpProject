//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.example.kingview.demo;

import com.example.kingview.demo.bean.GoogleKey;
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
                if (passwordField.getText().equals("666888")) {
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

    public static void start(String[] args) {
        launch(args);
    }
}
