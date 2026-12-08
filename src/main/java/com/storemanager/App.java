package com.storemanager;

import com.storemanager.util.DatabaseConnection;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

public class App extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        loadCustomFonts();
        primaryStage = stage;
        applyAppIcon(primaryStage);
        showLoginView();
    }

    public static void applyAppIcon(Stage stage) {
        if (stage == null) {
            return;
        }
        try (var is = App.class.getResourceAsStream("/com/storemanager/images/app-icon.jpg")) {
            if (is != null) {
                stage.getIcons().setAll(new Image(is));
            }
        } catch (Exception ignored) {
        }
    }

    private void loadCustomFonts() {
        String[] fontFiles = {
                "BeVietnamPro-Regular.ttf",
                "BeVietnamPro-Medium.ttf",
                "BeVietnamPro-SemiBold.ttf",
                "BeVietnamPro-Bold.ttf",
                "BeVietnamPro-Italic.ttf",
                "BeVietnamPro-BoldItalic.ttf"
        };
        for (String fileName : fontFiles) {
            try (var is = App.class.getResourceAsStream("/com/storemanager/fonts/" + fileName)) {
                if (is != null) {
                    javafx.scene.text.Font.loadFont(is, 13);
                }
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void stop() {
        DatabaseConnection.getInstance().closeConnection();
    }

    public static void showLoginView() throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/storemanager/view/Login.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root, 460, 540);
        scene.getStylesheets().add(Objects.requireNonNull(
                App.class.getResource("/com/storemanager/css/styles.css")).toExternalForm());

        primaryStage.setTitle("StoreManager - Đăng nhập");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    public static void showDashboardView() throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/storemanager/view/Dashboard.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root, 1280, 760);
        scene.getStylesheets().add(Objects.requireNonNull(
                App.class.getResource("/com/storemanager/css/styles.css")).toExternalForm());

        primaryStage.setTitle("StoreManager - Hệ Thống Quản Lý Cửa Hàng");
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.setMinWidth(1080);
        primaryStage.setMinHeight(680);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
