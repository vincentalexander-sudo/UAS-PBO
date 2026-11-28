package com.bank.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.bank.Main;
import com.bank.model.Customer;
import com.bank.model.Role;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

public class DashboardController {
    private static final String VIEW = "/com/bank/view/";

    @FXML
    private TabPane tabPane;
    @FXML
    private Label lblUser;
    @FXML
    private Button btnCustomer;
    @FXML
    private Button btnPerson;
    @FXML
    private Button btnRekening;

    private Customer customer;
    // Satu menu = satu tab; membuka menu yang sama hanya memilih tab yang sudah ada.
    private final Map<String, Tab> tabTerbuka = new HashMap<>();
    private RekeningMenuController rekeningController;

    public void setCustomer(Customer customer) {
        this.customer = customer;
        boolean admin = customer.getRole() == Role.ADMIN;
        lblUser.setText("Hi, " + customer.getNama() + " (" + customer.getRole() + ")");
        btnCustomer.setVisible(admin);
        btnCustomer.setManaged(admin);
        btnPerson.setVisible(admin);
        btnPerson.setManaged(admin);
        btnRekening.setVisible(admin);
        btnRekening.setManaged(admin);
        if (admin) {
            handleOpenCustomer();
        } else {
            handleOpenTransaksi();
        }
    }

    @FXML
    private void handleOpenCustomer() {
        if (!isAdmin()) {
            tampilkanError("Menu ini hanya tersedia untuk admin.");
            return;
        }
        bukaTab("Kelola Customer", "customer_table.fxml");
    }

    @FXML
    private void handleOpenPerson() {
        if (!isAdmin()) {
            tampilkanError("Menu ini hanya tersedia untuk admin.");
            return;
        }
        bukaTab("Kelola Person", "person_table.fxml");
    }

    @FXML
    private void handleOpenRekening() {
        if (!isAdmin()) {
            tampilkanError("Menu ini hanya tersedia untuk admin.");
            return;
        }
        bukaTab("Kelola Rekening", "rekening_menu.fxml");
    }

    @FXML
    private void handleOpenTransaksi() {
        bukaTab("Kelola Transaksi", "transaksi_table.fxml");
    }

    @FXML
    private void handleLogout() {
        try {
            Main.showLogin((Stage) tabPane.getScene().getWindow());
        } catch (IOException e) {
            tampilkanError("Gagal kembali ke halaman login: " + e.getMessage());
        }
    }

    private void bukaTab(String judul, String fxmlFile) {
        Tab tab = tabTerbuka.get(judul);
        if (tab == null) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource(VIEW + fxmlFile));
                Parent isi = loader.load();
                Tab tabBaru = new Tab(judul, isi);
                tab = tabBaru;
                Object controller = loader.getController();
                if (controller instanceof RekeningMenuController) {
                    rekeningController = (RekeningMenuController) controller;
                } else if (controller instanceof TransaksiTableController) {
                    TransaksiTableController transaksiController = (TransaksiTableController) controller;
                    transaksiController.setCustomer(customer);
                    transaksiController.setOnTransferCompleted(() -> {
                        if (rekeningController != null) {
                            rekeningController.refresh();
                        }
                    });
                }

                // Tanpa tombol Refresh: data dimuat ulang otomatis setiap tab dipilih kembali.
                // Pemilihan pertama dilewati karena controller sudah memuat data saat dibuat.
                Runnable muatUlang = pemuatUlang(controller);
                if (muatUlang != null) {
                    boolean[] pemilihanAwal = { true };
                    tabBaru.setOnSelectionChanged(e -> {
                        if (!tabBaru.isSelected()) {
                            return;
                        }
                        if (pemilihanAwal[0]) {
                            pemilihanAwal[0] = false;
                            return;
                        }
                        muatUlang.run();
                    });
                }

                tab.setOnClosed(e -> {
                    tabTerbuka.remove(judul);
                    if (controller == rekeningController) {
                        rekeningController = null;
                    }
                });
                tabTerbuka.put(judul, tab);
                tabPane.getTabs().add(tab);
            } catch (IOException | RuntimeException e) {
                tampilkanError("Gagal membuka '" + judul + "': " + e.getMessage());
                return;
            }
        }
        tabPane.getSelectionModel().select(tab);
    }

    private Runnable pemuatUlang(Object controller) {
        if (controller instanceof CustomerTableController) {
            return ((CustomerTableController) controller)::refresh;
        }
        if (controller instanceof PersonTableController) {
            return ((PersonTableController) controller)::refresh;
        }
        if (controller instanceof RekeningMenuController) {
            return ((RekeningMenuController) controller)::refresh;
        }
        if (controller instanceof TransaksiTableController) {
            return ((TransaksiTableController) controller)::refresh;
        }
        return null;
    }

    private boolean isAdmin() {
        return customer != null && customer.getRole() == Role.ADMIN;
    }

    private void tampilkanError(String pesan) {
        Alert alert = new Alert(Alert.AlertType.ERROR, pesan);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}