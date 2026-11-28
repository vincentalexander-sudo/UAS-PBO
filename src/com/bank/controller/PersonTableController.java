package com.bank.controller;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.bank.database.PersonDAO;
import com.bank.model.Customer;
import com.bank.model.Person;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class PersonTableController {
    @FXML
    private TextField kodeField;
    @FXML
    private TextField namaField;
    @FXML
    private TextField noHPField;
    @FXML
    private TextField alamatField;
    @FXML
    private TableView<Person> personTable;
    @FXML
    private TableColumn<Person, Number> colId;
    @FXML
    private TableColumn<Person, String> colKode;
    @FXML
    private TableColumn<Person, String> colNama;
    @FXML
    private TableColumn<Person, String> colNoHP;
    @FXML
    private TableColumn<Person, String> colAlamat;
    @FXML
    private Label lblStatus;

    private final PersonDAO personDAO = new PersonDAO();
    private final ObservableList<Person> data = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getId()));
        colKode.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getKode()));
        colNama.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getNama()));
        colNoHP.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getNoHP()));
        colAlamat.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getAlamat()));
        personTable.setItems(data);
        personTable.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                kodeField.setText(baru.getKode());
                namaField.setText(baru.getNama());
                noHPField.setText(baru.getNoHP());
                alamatField.setText(baru.getAlamat());
            }
        });
        refresh();
    }

    public void refresh() {
        try {
            data.setAll(personDAO.getAll());
            lblStatus.setText(data.size() + " data person dimuat.");
        } catch (SQLException e) {
            lblStatus.setText("Gagal memuat person.");
            showAlert("Gagal memuat person", e.getMessage());
        }
    }

    @FXML
    private void handleSubmit() {
        Person person = buatDariForm();
        if (person == null) {
            return;
        }
        try {
            personDAO.insert(person);
            data.add(person);
            clearForm();
            lblStatus.setText("Person '" + person.getNama() + "' berhasil ditambahkan.");
        } catch (SQLException e) {
            showAlert("Gagal menyimpan person", e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        Person terpilih = personTable.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            showAlert("Update", "Pilih data person pada tabel terlebih dahulu.");
            return;
        }
        Person baru = buatDariForm();
        if (baru == null) {
            return;
        }
        baru.setId(terpilih.getId());
        try {
            if (personDAO.update(baru)) {
                int index = data.indexOf(terpilih);
                data.set(index, baru);
                personTable.getSelectionModel().select(index);
                lblStatus.setText("Person '" + baru.getNama() + "' berhasil diperbarui.");
            }
        } catch (SQLException e) {
            showAlert("Gagal memperbarui person", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        Person terpilih = personTable.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            showAlert("Hapus", "Pilih data person pada tabel terlebih dahulu.");
            return;
        }
        Alert konfirmasi = new Alert(Alert.AlertType.CONFIRMATION,
                "Hapus person '" + terpilih.getNama() + "'?", ButtonType.YES, ButtonType.NO);
        konfirmasi.setTitle("Konfirmasi Hapus");
        konfirmasi.setHeaderText(null);
        if (konfirmasi.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            if (personDAO.delete(terpilih.getId())) {
                data.remove(terpilih);
                clearForm();
                lblStatus.setText("Person '" + terpilih.getNama() + "' berhasil dihapus.");
            }
        } catch (SQLException e) {
            String pesan = "23503".equals(e.getSQLState())
                    ? "Person ini memiliki customer dengan rekening yang masih dipakai; hapus rekening dan transaksi terkait terlebih dahulu."
                    : e.getMessage();
            showAlert("Gagal menghapus person", pesan);
        }
    }

    private Person buatDariForm() {
        String kode = kodeField.getText().trim();
        String nama = namaField.getText().trim();
        String noHP = noHPField.getText().trim();
        String alamat = alamatField.getText().trim();
        // Sebutkan field mana saja yang masih kosong
        List<String> kosong = new ArrayList<>();
        if (kode.isEmpty()) {
            kosong.add("Kode");
        }
        if (nama.isEmpty()) {
            kosong.add("Nama");
        }
        if (noHP.isEmpty()) {
            kosong.add("No. HP");
        }
        if (alamat.isEmpty()) {
            kosong.add("Alamat");
        }
        if (!kosong.isEmpty()) {
            showAlert("Validasi", "Field berikut wajib diisi:\n- " + String.join("\n- ", kosong));
            return null;
        }
        return new Customer(kode, nama, noHP, alamat, null, null);
    }

    @FXML
    private void clearForm() {
        kodeField.clear();
        namaField.clear();
        noHPField.clear();
        alamatField.clear();
        personTable.getSelectionModel().clearSelection();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}