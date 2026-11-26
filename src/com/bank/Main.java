package com.bank;

import java.io.IOException;

import com.bank.controller.DashboardController;
import com.bank.model.Customer;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {
    private static final String VIEW = "/com/bank/view/";

    @Override
    public void start(Stage primaryStage) throws Exception {
        showLogin(primaryStage);
    }

    // Menampilkan form login pada stage yang diberikan.
    public static void showLogin(Stage stage) throws IOException {
        Parent root = FXMLLoader.load(Main.class.getResource(VIEW + "login_form.fxml"));
        stage.setTitle("Sistem Perbankan - Login");
        stage.setScene(new Scene(root));
        stage.sizeToScene();
        stage.centerOnScreen();
        stage.show();
    }

    // Menampilkan dashboard (menu samping + tab) untuk customer yang berhasil login.
    public static void showDashboard(Stage stage, Customer customer) throws IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource(VIEW + "main_window.fxml"));
        Parent root = loader.load();
        DashboardController controller = loader.getController();
        controller.setCustomer(customer);
        stage.setTitle("Sistem Perbankan");
        stage.setScene(new Scene(root));
        stage.sizeToScene();
        stage.centerOnScreen();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
