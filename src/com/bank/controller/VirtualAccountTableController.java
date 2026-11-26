package com.bank.controller;

import java.sql.SQLException;

import com.bank.database.CustomerDAO;
import com.bank.database.VirtualAccountDAO;
import com.bank.model.Customer;
import com.bank.model.VirtualAccount;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

public class VirtualAccountTableController {
    @FXML
    private TextField noRekeningField;
    @FXML
    private ComboBox<Customer> pemilikComboBox;
    @FXML
    private TextField saldoField;
    @FXML
    private ComboBox<String> mataUangComboBox;
    @FXML
    private TextField kodeCompanyField;
    @FXML
    private TextField merchantNameField;
    @FXML
    private TableView<VirtualAccount> virtualAccountTable;
    @FXML
    private Label lblStatus;

    private final VirtualAccountDAO dao = new VirtualAccountDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final ObservableList<VirtualAccount> data = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        mataUangComboBox.setItems(FXCollections.observableArrayList("IDR", "USD", "EUR", "SGD", "JPY"));
        mataUangComboBox.getSelectionModel().selectFirst();

        pemilikComboBox.setConverter(new StringConverter<Customer>() {
            @Override
            public String toString(Customer c) {
                return c == null ? "" : c.getNama() + " (" + c.getUsername() + ")";
            }

            @Override
            public Customer fromString(String s) {
                return null;
            }
        });
        pemilikComboBox.setOnShowing(e -> muatPemilik());
        muatPemilik();

        TableColumn<VirtualAccount, Number> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getId()));
        TableColumn<VirtualAccount, String> colNo = new TableColumn<>("No. Rekening");
        colNo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNoRekening()));
        TableColumn<VirtualAccount, String> colPemilik = new TableColumn<>("Pemilik");
        colPemilik.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNamaPemilik()));
        TableColumn<VirtualAccount, Number> colSaldo = new TableColumn<>("Saldo");
        colSaldo.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getSaldo()));
        TableColumn<VirtualAccount, String> colMataUang = new TableColumn<>("Mata Uang");
        colMataUang.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMataUang()));
        TableColumn<VirtualAccount, Number> colAdmin = new TableColumn<>("Biaya Admin");
        colAdmin.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().calcBiayaAdmin(0)));
        TableColumn<VirtualAccount, String> colKodeCompany = new TableColumn<>("Kode Company");
        colKodeCompany.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getKodeCompany()));
        TableColumn<VirtualAccount, String> colMerchant = new TableColumn<>("Merchant");
        colMerchant.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMerchantName()));

        virtualAccountTable.getColumns().add(colId);
        virtualAccountTable.getColumns().add(colNo);
        virtualAccountTable.getColumns().add(colPemilik);
        virtualAccountTable.getColumns().add(colSaldo);
        virtualAccountTable.getColumns().add(colMataUang);
        virtualAccountTable.getColumns().add(colAdmin);
        virtualAccountTable.getColumns().add(colKodeCompany);
        virtualAccountTable.getColumns().add(colMerchant);
        virtualAccountTable.setItems(data);

        virtualAccountTable.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru == null) {
                return;
            }
            noRekeningField.setText(baru.getNoRekening());
            pemilikComboBox.setValue(baru.getPemilik());
            saldoField.setText(String.valueOf(baru.getSaldo()));
            mataUangComboBox.setValue(baru.getMataUang());
            kodeCompanyField.setText(baru.getKodeCompany());
            merchantNameField.setText(baru.getMerchantName());
        });

        refresh();
    }

    public void refresh() {
        try {
            data.setAll(dao.getAll());
            lblStatus.setText(data.size() + " data virtual account dimuat.");
        } catch (SQLException e) {
            lblStatus.setText("Gagal memuat data: " + e.getMessage());
        }
    }

    @FXML
    private void handleRefresh() {
        refresh();
        muatPemilik();
    }

    @FXML
    private void handleSubmit() {
        VirtualAccount rekening = buatDariForm();
        if (rekening == null) {
            return;
        }
        try {
            dao.insert(rekening);
            data.add(rekening);
            clearForm();
            lblStatus.setText("Virtual account '" + rekening.getNoRekening() + "' berhasil ditambahkan.");
        } catch (SQLException e) {
            showAlert("Error", pesanError("menyimpan data", e));
        }
    }

    @FXML
    private void handleUpdate() {
        VirtualAccount terpilih = virtualAccountTable.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            showAlert("Update", "Pilih data pada tabel terlebih dahulu!");
            return;
        }
        VirtualAccount baru = buatDariForm();
        if (baru == null) {
            return;
        }
        baru.setId(terpilih.getId());
        try {
            if (dao.update(baru)) {
                int index = data.indexOf(terpilih);
                data.set(index, baru);
                virtualAccountTable.getSelectionModel().select(index);
                lblStatus.setText("Virtual account '" + baru.getNoRekening() + "' berhasil diperbarui.");
            }
        } catch (SQLException e) {
            showAlert("Error", pesanError("memperbarui data", e));
        }
    }

    @FXML
    private void handleDelete() {
        VirtualAccount terpilih = virtualAccountTable.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            showAlert("Hapus", "Pilih data pada tabel terlebih dahulu!");
            return;
        }
        Alert konfirmasi = new Alert(Alert.AlertType.CONFIRMATION,
                "Hapus virtual account '" + terpilih.getNoRekening() + "'?", ButtonType.YES, ButtonType.NO);
        konfirmasi.setTitle("Konfirmasi Hapus");
        konfirmasi.setHeaderText(null);
        if (konfirmasi.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            if (dao.delete(terpilih.getId())) {
                data.remove(terpilih);
                clearForm();
                lblStatus.setText("Virtual account '" + terpilih.getNoRekening() + "' berhasil dihapus.");
            }
        } catch (SQLException e) {
            showAlert("Error", pesanError("menghapus data", e));
        }
    }

    private void muatPemilik() {
        Customer terpilih = pemilikComboBox.getValue();
        try {
            pemilikComboBox.setItems(FXCollections.observableArrayList(customerDAO.getAll()));
        } catch (SQLException e) {
            lblStatus.setText("Gagal memuat daftar customer: " + e.getMessage());
        }
        pemilikComboBox.setValue(terpilih);
    }

    private VirtualAccount buatDariForm() {
        String noRekening = noRekeningField.getText().trim();
        Customer pemilik = pemilikComboBox.getValue();
        String mataUang = mataUangComboBox.getValue();
        String kodeCompany = kodeCompanyField.getText().trim();
        String merchantName = merchantNameField.getText().trim();

        if (noRekening.isEmpty() || pemilik == null || mataUang == null || saldoField.getText().trim().isEmpty()
                || kodeCompany.isEmpty() || merchantName.isEmpty()) {
            showAlert("Validasi", "Semua field wajib diisi!");
            return null;
        }
        double saldo;
        try {
            saldo = Double.parseDouble(saldoField.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Validasi", "Saldo harus berupa angka!");
            return null;
        }
        if (saldo < 0) {
            showAlert("Validasi", "Saldo tidak boleh negatif!");
            return null;
        }
        return new VirtualAccount(noRekening, pemilik, saldo, mataUang, kodeCompany, merchantName);
    }

    private String pesanError(String aksi, SQLException e) {
        if ("23505".equals(e.getSQLState())) {
            return "No. rekening sudah terdaftar!";
        }
        if ("23503".equals(e.getSQLState())) {
            return "Rekening masih dipakai pada transaksi, hapus transaksinya terlebih dahulu.";
        }
        return "Gagal " + aksi + ": " + e.getMessage();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void clearForm() {
        noRekeningField.clear();
        pemilikComboBox.setValue(null);
        saldoField.clear();
        mataUangComboBox.getSelectionModel().selectFirst();
        kodeCompanyField.clear();
        merchantNameField.clear();
        virtualAccountTable.getSelectionModel().clearSelection();
    }
}
