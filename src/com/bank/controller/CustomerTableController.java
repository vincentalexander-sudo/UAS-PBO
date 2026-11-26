package com.bank.controller;

import java.sql.SQLException;

import com.bank.database.CustomerDAO;
import com.bank.model.Customer;
import com.bank.model.Role;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

public class CustomerTableController {
    @FXML
    private TextField kodeField;
    @FXML
    private TextField namaField;
    @FXML
    private TextField noHPField;
    @FXML
    private TextField alamatField;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private ComboBox<Role> roleComboBox;
    @FXML
    private TableView<Customer> customerTable;
    @FXML
    private Label lblStatus;

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final ObservableList<Customer> data = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        TableColumn<Customer, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Customer, String> colKode = new TableColumn<>("Kode");
        colKode.setCellValueFactory(new PropertyValueFactory<>("kode"));
        TableColumn<Customer, String> colNama = new TableColumn<>("Nama");
        colNama.setCellValueFactory(new PropertyValueFactory<>("nama"));
        TableColumn<Customer, String> colNoHP = new TableColumn<>("No. HP");
        colNoHP.setCellValueFactory(new PropertyValueFactory<>("noHP"));
        TableColumn<Customer, String> colAlamat = new TableColumn<>("Alamat");
        colAlamat.setCellValueFactory(new PropertyValueFactory<>("alamat"));
        TableColumn<Customer, String> colUsername = new TableColumn<>("Username");
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        TableColumn<Customer, Role> colRole = new TableColumn<>("Role");
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));

        customerTable.getColumns().addAll(colId, colKode, colNama, colNoHP, colAlamat, colUsername, colRole);
        customerTable.setItems(data);
        roleComboBox.setItems(FXCollections.observableArrayList(Role.values()));
        roleComboBox.getSelectionModel().select(Role.USER);

        // Klik baris -> isi form
        customerTable.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                kodeField.setText(baru.getKode());
                namaField.setText(baru.getNama());
                noHPField.setText(baru.getNoHP());
                alamatField.setText(baru.getAlamat());
                usernameField.setText(baru.getUsername());
                roleComboBox.setValue(baru.getRole());
                passwordField.clear();
            }
        });

        // Muat data dari database lewat DAO
        try {
            data.setAll(customerDAO.getAll());
            lblStatus.setText(data.size() + " data customer dimuat.");
        } catch (SQLException e) {
            lblStatus.setText("Gagal memuat data: " + e.getMessage());
        }
    }

    @FXML
    private void handleRefresh() {
        try {
            data.setAll(customerDAO.getAll());
            lblStatus.setText(data.size() + " data customer diperbarui.");
        } catch (SQLException e) {
            lblStatus.setText("Gagal memperbarui data customer: " + e.getMessage());
        }
    }

    @FXML
    private void handleSubmit() {
        Customer customer = buatCustomerDariForm(true);
        if (customer == null) {
            return;
        }
        customer.setRole(roleComboBox.getValue());

        try {
            customerDAO.insert(customer);
            data.add(customer);
            clearForm();
            lblStatus.setText("Customer '" + customer.getNama() + "' berhasil ditambahkan.");
        } catch (SQLException e) {
            showAlert("Error", pesanError("menyimpan data", e));
        }
    }

    @FXML
    private void handleUpdate() {
        Customer terpilih = customerTable.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            showAlert("Update", "Pilih data pada tabel terlebih dahulu!");
            return;
        }

        Customer baru = buatCustomerDariForm(false);
        if (baru == null) {
            return;
        }
        baru.setId(terpilih.getId());
        baru.setRole(roleComboBox.getValue());

        try {
            if (customerDAO.update(baru)) {
                int index = data.indexOf(terpilih);
                data.set(index, baru);
                customerTable.getSelectionModel().select(index);
                lblStatus.setText("Customer '" + baru.getNama() + "' berhasil diperbarui.");
            }
        } catch (SQLException e) {
            showAlert("Error", pesanError("memperbarui data", e));
        }
    }

    @FXML
    private void handleDelete() {
        Customer terpilih = customerTable.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            showAlert("Hapus", "Pilih data pada tabel terlebih dahulu!");
            return;
        }

        Alert konfirmasi = new Alert(Alert.AlertType.CONFIRMATION,
                "Hapus customer '" + terpilih.getNama() + "'?", ButtonType.YES, ButtonType.NO);
        konfirmasi.setTitle("Konfirmasi Hapus");
        konfirmasi.setHeaderText(null);
        if (konfirmasi.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }

        try {
            if (customerDAO.delete(terpilih.getId())) {
                data.remove(terpilih);
                clearForm();
                lblStatus.setText("Customer '" + terpilih.getNama() + "' berhasil dihapus.");
            }
        } catch (SQLException e) {
            showAlert("Error", pesanError("menghapus data", e));
        }
    }

    // Membaca form, lalu memvalidasi lewat Customer.validate() (abstract method dari Person).
    private Customer buatCustomerDariForm(boolean passwordWajib) {
        String kode = kodeField.getText().trim();
        String nama = namaField.getText().trim();
        String noHP = noHPField.getText().trim();
        String alamat = alamatField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (roleComboBox.getValue() == null) {
            showAlert("Validasi", "Pilih role customer.");
            return null;
        }
        if (kode.isEmpty() || nama.isEmpty() || noHP.isEmpty() || alamat.isEmpty()
                || username.isEmpty() || (passwordWajib && password.isEmpty())) {
            showAlert("Validasi", passwordWajib
                    ? "Semua field wajib diisi!"
                    : "Kode, nama, no. HP, alamat, dan username wajib diisi; password boleh kosong jika tidak diubah.");
            return null;
        }

        Customer customer = new Customer(kode, nama, noHP, alamat, username,
                password.isEmpty() ? null : password);
        boolean valid = (passwordWajib || !password.isEmpty())
                ? customer.validate()
                : customer.validateProfile();
        if (!valid) {
            String aturan = Customer.aturanValidasi();
            if (!passwordWajib) {
                aturan = aturan.replace("- Password:", "- Password (jika diubah):");
            }
            showAlert("Validasi", aturan);
            return null;
        }
        return customer;
    }

    private String pesanError(String aksi, SQLException e) {
        if ("23505".equals(e.getSQLState())) {
            return "Username sudah dipakai customer lain!";
        }
        if ("23503".equals(e.getSQLState())) {
            return "Customer masih memiliki rekening, hapus rekeningnya terlebih dahulu.";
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
        kodeField.clear();
        namaField.clear();
        noHPField.clear();
        alamatField.clear();
        usernameField.clear();
        passwordField.clear();
        roleComboBox.getSelectionModel().select(Role.USER);
        customerTable.getSelectionModel().clearSelection();
    }
}
