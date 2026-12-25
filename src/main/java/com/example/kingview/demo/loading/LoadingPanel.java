
package com.example.kingview.demo.loading;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class LoadingPanel {
    protected Stage stage;
    protected StackPane root;
    protected Label messageLb;
    private Button closeBtn;
    private Task<Void> task;
    private Button cancelBtn;

    public void setTask(Task<Void> task) {
        this.task = task;
    }

    public LoadingPanel(Stage owner) {
        ImageView loadingView = new ImageView(new Image(this.getClass().getResourceAsStream("/image/loading.gif")));
        this.messageLb = new Label("请耐心等待...");
        this.messageLb.setFont(Font.font((double)20.0F));
        this.cancelBtn = new Button("取 消");
        this.cancelBtn.setPrefHeight((double)30.0F);
        this.cancelBtn.setPrefWidth((double)80.0F);
        this.cancelBtn.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                if (LoadingPanel.this.task != null) {
                    LoadingPanel.this.task.cancel();
                }

                LoadingPanel.this.closeStage();
            }
        });
        this.cancelBtn.setDisable(false);
        this.cancelBtn.setVisible(false);
        this.closeBtn = new Button("关 闭");
        this.closeBtn.setPrefHeight((double)30.0F);
        this.closeBtn.setPrefWidth((double)80.0F);
        this.closeBtn.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent event) {
                LoadingPanel.this.closeStage();
            }
        });
        this.closeBtn.setDisable(false);
        this.closeBtn.setVisible(false);
        VBox vBox = new VBox();
        vBox.setAlignment(Pos.CENTER);
        vBox.getChildren().addAll(new Node[]{this.messageLb, this.cancelBtn, this.closeBtn});
        this.root = new StackPane();
        this.root.setMouseTransparent(false);
        this.root.setPrefSize(owner.getWidth(), owner.getHeight());
        this.root.setBackground(new Background(new BackgroundFill[]{new BackgroundFill(Color.rgb(0, 0, 0, (double)0.5F), (CornerRadii)null, (Insets)null)}));
        this.root.getChildren().addAll(new Node[]{loadingView, vBox});
        Scene scene = new Scene(this.root);
        scene.setFill(Color.TRANSPARENT);
        this.stage = new Stage();
        this.stage.setScene(scene);
        this.stage.setResizable(false);
        this.stage.initOwner(owner);
        this.stage.initStyle(StageStyle.TRANSPARENT);
        this.stage.initModality(Modality.APPLICATION_MODAL);
        this.stage.getIcons().addAll(owner.getIcons());
        this.stage.setX(owner.getX());
        this.stage.setY(owner.getY());
        this.stage.setHeight(owner.getHeight());
        this.stage.setWidth(owner.getWidth());
    }

    public void showClose() {
        Platform.runLater(new Runnable() {
            public void run() {
                LoadingPanel.this.root.getChildren().remove(0);
                LoadingPanel.this.closeBtn.setVisible(true);
            }
        });
    }

    public void showMessage(String message) {
        Platform.runLater(() -> this.messageLb.setText(message));
    }

    public void show() {
        Platform.runLater(() -> this.stage.show());
    }

    public void closeStage() {
        Platform.runLater(() -> this.stage.close());
    }
}
