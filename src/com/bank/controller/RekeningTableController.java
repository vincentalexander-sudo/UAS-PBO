package com.bank.controller;

import java.sql.SQLException;

import com.bank.database.RekeningDAO;
import com.bank.model.Rekening;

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

public class RekeningTableController {
    private static final String SEMUA_JENIS = "Semua";

    @FXML
    private ComboBox<String> jenisComboBox;
    @FXML
    private TableView<Rekening> rekeningTable;
    @FXML
    private TableColumn<Rekening, Number> colId;
    @FXML
    private TableColumn<Rekening, String> colJenis;
    @FXML
    private TableColumn<Rekening, String> colNoRekening;
    @FXML
    private TableColumn<Rekening, String> colPemilik;
    @FXML
    private TableColumn<Rekening, Number> colSaldo;
    @FXML
    private TableColumn<Rekening, String> colMataUang;
    @FXML
    private Label lblStatus;

    private final RekeningDAO rekeningDAO = new RekeningDAO();
    private final ObservableList<Rekening> data = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        jenisComboBox.setItems(FXCollections.observableArrayList(SEMUA_JENIS,
                RekeningDAO.JENIS_BANK, RekeningDAO.JENIS_VA));
        jenisComboBox.getSelectionModel().selectFirst();
        jenisComboBox.valueProperty().addListener((obs, lama, baru) -> refresh());

        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getId()));
        colJenis.setCellValueFactory(cell -> new SimpleStringProperty(RekeningDAO.jenisDari(cell.getValue())));
        colNoRekening.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getNoRekening()));
        colPemilik.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getNamaPemilik()));
        colSaldo.setCellValueFactory(cell -> new SimpleDoubleProperty(cell.getValue().getSaldo()));
        colMataUang.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getMataUang()));
        rekeningTable.setItems(data);
        refresh();
    }

    public void refresh() {
        try {
            String jenis = jenisComboBox == null ? SEMUA_JENIS : jenisComboBox.getValue();
            data.setAll(jenis == null || SEMUA_JENIS.equals(jenis)
                    ? rekeningDAO.getAll()
                    : rekeningDAO.getByJenis(jenis));
            lblStatus.setText(data.size() + " rekening dimuat.");
        } catch (SQLException e) {
            lblStatus.setText("Gagal memuat rekening.");
            showAlert("Gagal memuat rekening", e.getMessage());
        }
    }

    @FXML
    private void handleRefresh() {
        refresh();
    }

    @FXML
    private void handleDelete() {
        Rekening terpilih = rekeningTable.getSelectionModel().getSelectedItem();
        if (terpilih == null) {
            showAlert("Hapus", "Pilih rekening pada tabel terlebih dahulu.");
            return;
        }
        Alert konfirmasi = new Alert(Alert.AlertType.CONFIRMATION,
                "Hapus rekening '" + terpilih.getNoRekening() + "'?", ButtonType.YES, ButtonType.NO);
        konfirmasi.setTitle("Konfirmasi Hapus");
        konfirmasi.setHeaderText(null);
        if (konfirmasi.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            if (rekeningDAO.delete(terpilih.getId())) {
                data.remove(terpilih);
                lblStatus.setText("Rekening '" + terpilih.getNoRekening() + "' berhasil dihapus.");
            }
        } catch (SQLException e) {
            String pesan = "23503".equals(e.getSQLState())
                    ? "Rekening masih dipakai pada transaksi; hapus transaksi terkait terlebih dahulu."
                    : "Gagal menghapus rekening: " + e.getMessage();
            showAlert("Gagal menghapus rekening", pesan);
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
