package com.bank.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.UUID;

import com.bank.Main;
import com.bank.database.CustomerDAO;
import com.bank.model.Customer;
import com.bank.model.Role;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label lblStatus;

    private final CustomerDAO customerDAO = new CustomerDAO();

    @FXML
    private void handleSignIn() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            lblStatus.setText("Username dan password wajib diisi!");
            return;
        }

        try {
            Customer customer = customerDAO.login(username, password);
            if (customer == null) {
                lblStatus.setText("Akun tidak ditemukan atau password salah!");
                passwordField.clear();
                return;
            }
            Stage stage = (Stage) usernameField.getScene().getWindow();
            Main.showDashboard(stage, customer);
        } catch (SQLException e) {
            lblStatus.setText("Gagal terhubung ke database: " + e.getMessage());
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Gagal membuka dashboard: " + e.getMessage());
            alert.setHeaderText(null);
            alert.showAndWait();
        }
    }

    // Registrasi akun baru: disimpan ke PostgreSQL (tabel person + customer) lewat CustomerDAO.
    @FXML
    private void handleSignUp() {
        TextField namaField = new TextField();
        TextField noHPField = new TextField();
        TextField alamatField = new TextField();
        TextField usernameBaruField = new TextField();
        PasswordField passwordBaruField = new PasswordField();
        Label status = new Label();
        status.getStyleClass().add("status-error");
        status.setWrapText(true);
        status.setMinHeight(Region.USE_PREF_SIZE); // supaya teks tidak terpotong "..."
        status.setMaxWidth(340);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, new Label("Nama lengkap:"), namaField);
        form.addRow(1, new Label("No. HP:"), noHPField);
        form.addRow(2, new Label("Alamat:"), alamatField);
        form.addRow(3, new Label("Username:"), usernameBaruField);
        form.addRow(4, new Label("Password:"), passwordBaruField);
        form.add(status, 0, 5, 2, 1);

        ButtonType tombolDaftar = new ButtonType("Daftar", ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Registrasi Akun");
        dialog.setHeaderText("Buat akun baru");
        dialog.initOwner(usernameField.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(tombolDaftar, ButtonType.CANCEL);

        Button submit = (Button) dialog.getDialogPane().lookupButton(tombolDaftar);
        submit.addEventFilter(ActionEvent.ACTION, event -> {
            String nama = namaField.getText().trim();
            String noHP = noHPField.getText().trim();
            String alamat = alamatField.getText().trim();
            String username = usernameBaruField.getText().trim();
            String password = passwordBaruField.getText();

            if (nama.isEmpty() || noHP.isEmpty() || alamat.isEmpty() || username.isEmpty() || password.isEmpty()) {
                status.setText("Semua data wajib diisi.");
                event.consume();
                return;
            }

            Customer customer = new Customer("CU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                    nama, noHP, alamat, username, password);
            // Registrasi publik selalu membuat akun USER; role ADMIN hanya dapat diberikan pengelola.
            customer.setRole(Role.USER);
            if (!customer.validate()) {
                String masalah = !customer.validateProfile()
                        ? "Username atau No. HP tidak valid."
                        : "Password tidak memenuhi syarat (8-20 karakter, ada huruf besar, huruf kecil, angka, dan simbol).";
                status.setText(masalah + "\n\n" + Customer.aturanValidasi());
                dialog.getDialogPane().getScene().getWindow().sizeToScene();
                event.consume();
                return;
            }

            try {
                customerDAO.insert(customer);
                usernameField.setText(username);
                passwordField.clear();
                lblStatus.setText("Registrasi berhasil. Silakan masuk dengan akun baru.");
            } catch (SQLException e) {
                status.setText("23505".equals(e.getSQLState())
                        ? "Username sudah dipakai, pilih username lain."
                        : "Gagal menyimpan akun: " + e.getMessage());
                event.consume();
            }
        });
        dialog.showAndWait();
    }
}