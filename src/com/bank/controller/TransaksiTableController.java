package com.bank.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

import com.bank.database.RekeningDAO;
import com.bank.database.TransaksiDAO;
import com.bank.model.Customer;
import com.bank.model.Role;
import com.bank.model.Rekening;
import com.bank.model.Transaksi;
import com.bank.model.VirtualAccount;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

public class TransaksiTableController {
    @FXML
    private TextField noReferensiField;
    @FXML
    private TextField tanggalWaktuField;
    @FXML
    private ComboBox<String> jenisTransaksiComboBox;
    @FXML
    private TextField nominalField;
    @FXML
    private TextField mataUangField;
    @FXML
    private TextField saldoField;
    @FXML
    private TextField beritaField;
    @FXML
    private TextField pengirimField;
    @FXML
    private TextField penerimaField;
    @FXML
    private TextField namaPenerimaField;
    @FXML
    private TextField namaBankTujuanField;
    @FXML
    private VBox historyList;
    @FXML
    private ScrollPane historyScrollPane;
    @FXML
    private Label historyCount;
    @FXML
    private Label lblStatus;

    private final RekeningDAO rekeningDAO = new RekeningDAO();
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final ObservableList<Transaksi> data = FXCollections.observableArrayList();
    // Rekening tujuan dicari dari daftar terbaru yang dimuat dari database.
    private final ObservableList<Rekening> semuaRekening = FXCollections.observableArrayList();
    private Customer customer;
    private Rekening rekeningPengirimAktif;
    private Runnable onTransferCompleted = () -> {
    };

    public void setCustomer(Customer customer) {
        this.customer = customer;
        try {
            refreshData();
            lblStatus.setText(data.size() + " data transaksi dimuat.");
        } catch (SQLException e) {
            lblStatus.setText("Gagal memuat data: " + e.getMessage());
        }
    }

    public void setOnTransferCompleted(Runnable callback) {
        onTransferCompleted = callback == null ? () -> {
        } : callback;
    }

    @FXML
    private void initialize() {
        pengirimField.setEditable(false);
        pengirimField.setPromptText("Otomatis dari akun yang login");
        mataUangField.setPromptText("Mata uang rekening pengirim");
        // Kolom saldo + penanda merah jika nominal melebihi saldo
        saldoField.setEditable(false);
        saldoField.setPromptText("Saldo rekening pengirim");
        nominalField.textProperty().addListener((obs, lama, baru) -> tandaiNominal());
        jenisTransaksiComboBox.valueProperty().addListener((obs, lama, baru) -> tandaiNominal());
        namaBankTujuanField.textProperty().addListener((obs, lama, baru) -> tandaiNominal());
        jenisTransaksiComboBox.setItems(FXCollections.observableArrayList(
                "Transfer ke Rekening Bank", "Transfer ke Nexa Virtual Account"));

        // Ganti jenis -> kosongkan isian tujuan dan sesuaikan teks bantuan
        jenisTransaksiComboBox.valueProperty().addListener((obs, lama, baru) -> {
            if (lama != null) {
                penerimaField.clear();
                namaPenerimaField.clear();
                namaBankTujuanField.clear();
            }
            sesuaikanJenis();
        });
        jenisTransaksiComboBox.getSelectionModel().selectFirst();
        sesuaikanJenis();

        isiOtomatis();
    }

    @FXML
    private void handleSubmit() {
        Transaksi transaksi = buatTransaksiDariForm();
        if (transaksi == null) {
            return;
        }

        boolean transferBerhasil;
        try {
            transferBerhasil = transaksiDAO.processTransfer(transaksi);
        } catch (SQLException e) {
            lblStatus.setText("Transfer gagal: " + pesanError("memproses transfer", e));
            showAlert(Alert.AlertType.ERROR, "Transfer Gagal", pesanError("memproses transfer", e));
            return;
        }

        if (!transferBerhasil) {
            lblStatus.setText(transaksi.getStatus());
            showAlert(Alert.AlertType.ERROR, "Transfer Gagal", transaksi.getStatus());
            return;
        }

        String peringatan = null;
        try {
            refreshData();
        } catch (SQLException e) {
            peringatan = "Transfer berhasil, tetapi riwayat gagal diperbarui: " + e.getMessage();
        }

        onTransferCompleted.run();
        clearForm();
        lblStatus.setText(peringatan != null ? peringatan
                : "Transfer " + formatNominal(transaksi) + " berhasil. No. referensi: "
                        + transaksi.getNoReferensi());

        // Tampilkan struk (rekening bank / virtual account)
        Window owner = lblStatus.getScene() == null ? null : lblStatus.getScene().getWindow();
        StrukDialog.tampilkan(owner, transaksi);
    }

    // Teks bantuan menyesuaikan jenis transaksi (bank vs virtual account/payment).
    private void sesuaikanJenis() {
        String jenis = jenisTransaksiComboBox.getValue();
        boolean va = jenis != null && jenis.toLowerCase().contains("virtual account");
        namaBankTujuanField.setPromptText(va ? "Contoh: GOPAY, OVO, DANA" : "Contoh: MANDIRI");
        penerimaField.setPromptText(va ? "Masukkan nomor Virtual Account" : "Masukkan nomor rekening tujuan");
        namaPenerimaField.setPromptText(va ? "Masukkan nama merchant / pemilik VA" : "Masukkan nama penerima");
    }

    // Border nominal jadi merah jika nominal (+ biaya admin VA) melebihi saldo.
    private void tandaiNominal() {
        boolean melebihi = false;
        if (rekeningPengirimAktif != null) {
            try {
                BigDecimal total = new BigDecimal(nominalField.getText().trim());
                String jenis = jenisTransaksiComboBox.getValue();
                if (jenis != null && jenis.toLowerCase().contains("virtual account")) {
                    total = total.add(BigDecimal.valueOf(
                            VirtualAccount.biayaAdminMerchant(namaBankTujuanField.getText())));
                }
                melebihi = total.compareTo(BigDecimal.valueOf(rekeningPengirimAktif.getSaldo())) > 0;
            } catch (NumberFormatException e) {
                melebihi = false;
            }
        }
        nominalField.setStyle(melebihi ? "-fx-border-color: #dc1f26; -fx-border-width: 1.5;" : "");
    }

    private String formatUang(String mataUang, double nilai) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return mataUang + " " + format.format(nilai);
    }

    private String formatPenerima(Transaksi transaksi) {
        return transaksi.getNamaPenerima() + " (" + transaksi.getNoRekeningPenerima() + ")";
    }

    private String formatNominal(Transaksi transaksi) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return transaksi.getMataUang() + " " + format.format(transaksi.getNominal());
    }

    private void refreshData() throws SQLException {
        semuaRekening.setAll(rekeningDAO.getAll());
        rekeningPengirimAktif = null;
        if (customer != null) {
            for (Rekening rekening : semuaRekening) {
                if (rekening.getPemilik() != null && rekening.getPemilik().getId() == customer.getId()) {
                    rekeningPengirimAktif = rekening;
                    break;
                }
            }
        }
        pengirimField.setText(rekeningPengirimAktif == null
                ? ""
                : rekeningPengirimAktif.getNoRekening() + " - " + rekeningPengirimAktif.getNamaPemilik());
        mataUangField.setText(rekeningPengirimAktif == null ? "" : rekeningPengirimAktif.getMataUang());
        // Tampilkan saldo customer
        saldoField.setText(rekeningPengirimAktif == null
                ? ""
                : formatUang(rekeningPengirimAktif.getMataUang(), rekeningPengirimAktif.getSaldo()));
        tandaiNominal();
        Integer customerId = customer != null && customer.getRole() == Role.USER
                ? customer.getId()
                : null;
        data.setAll(transaksiDAO.getAll(semuaRekening, customerId));
        tampilkanHistory();
    }

    // Dipanggil otomatis oleh dashboard setiap kali tab ini dibuka kembali.
    public void refresh() {
        try {
            refreshData();
            lblStatus.setText(data.size() + " data transaksi diperbarui.");
        } catch (SQLException e) {
            lblStatus.setText("Gagal memperbarui riwayat: " + e.getMessage());
        }
    }

    private void tampilkanHistory() {
        historyList.getChildren().clear();
        historyCount.setText(String.valueOf(data.size()));
        if (data.isEmpty()) {
            Label kosong = new Label("Belum ada transaksi. Riwayat yang berhasil dikirim akan muncul di sini.");
            kosong.getStyleClass().add("history-empty");
            kosong.setWrapText(true);
            historyList.getChildren().add(kosong);
            return;
        }

        for (Transaksi transaksi : data) {
            historyList.getChildren().add(buatHistoryCard(transaksi));
        }
        Platform.runLater(() -> historyScrollPane.setVvalue(1.0));
    }

    private VBox buatHistoryCard(Transaksi transaksi) {
        VBox card = new VBox(10);
        card.getStyleClass().add("history-card");
        card.setPadding(new Insets(14, 16, 14, 16));

        HBox heading = new HBox(10);
        heading.setAlignment(Pos.CENTER_LEFT);
        Label reference = new Label("Ref. " + transaksi.getNoReferensi());
        reference.getStyleClass().add("history-reference");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label status = new Label(transaksi.getStatus());
        status.getStyleClass().add("history-status");
        if (transaksi.getStatus() != null && transaksi.getStatus().contains("Berhasil")) {
            status.getStyleClass().add("history-status-success");
        } else {
            status.getStyleClass().add("history-status-failure");
        }
        heading.getChildren().addAll(reference, spacer, status);

        Label amount = new Label(formatNominal(transaksi));
        amount.getStyleClass().add("history-amount");

        HBox parties = new HBox(14);
        parties.setAlignment(Pos.CENTER_LEFT);
        VBox sender = buatParty("PENGIRIM",
                transaksi.getPengirim() == null ? "-" : transaksi.getPengirim().getNamaPemilik(),
                transaksi.getPengirim() == null ? "-" : transaksi.getPengirim().getNoRekening());
        VBox receiver = buatParty("PENERIMA", transaksi.getNamaPenerima(), transaksi.getNoRekeningPenerima());
        HBox.setHgrow(sender, Priority.ALWAYS);
        HBox.setHgrow(receiver, Priority.ALWAYS);
        Label arrow = new Label("→");
        arrow.getStyleClass().add("history-arrow");
        parties.getChildren().addAll(sender, arrow, receiver);

        Label date = new Label(transaksi.getTanggalWaktu());
        date.getStyleClass().add("history-detail");
        Label type = new Label(transaksi.getJenisTransaksi());
        type.getStyleClass().add("history-detail");
        type.setWrapText(true);
        String berita = transaksi.getBerita() == null || transaksi.getBerita().trim().isEmpty()
                ? "-" : transaksi.getBerita();
        Label note = new Label("Berita: " + berita);
        note.getStyleClass().add("history-detail");
        note.setWrapText(true);
        Label bank = new Label("Bank / Payment tujuan: "
                + (transaksi.getNamaBankTujuan() == null || transaksi.getNamaBankTujuan().trim().isEmpty()
                        ? "-" : transaksi.getNamaBankTujuan()));
        bank.getStyleClass().add("history-detail");
        bank.setWrapText(true);
        HBox details = new HBox(16, date, type, note, bank);
        details.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(type, Priority.ALWAYS);
        HBox.setHgrow(note, Priority.ALWAYS);

        card.getChildren().addAll(heading, amount, parties, details);
        return card;
    }

    private VBox buatParty(String caption, String name, String accountNumber) {
        VBox party = new VBox(3);
        party.getStyleClass().add("history-party");
        Label title = new Label(caption);
        title.getStyleClass().add("history-party-title");
        Label owner = new Label(name == null || name.trim().isEmpty() ? "-" : name);
        owner.getStyleClass().add("history-party-name");
        owner.setWrapText(true);
        Label account = new Label(accountNumber == null ? "-" : accountNumber);
        account.getStyleClass().add("history-party-account");
        party.getChildren().addAll(title, owner, account);
        return party;
    }

    // Membaca & memvalidasi form menjadi objek Transaksi. Null jika tidak valid.
    private Transaksi buatTransaksiDariForm() {
        String noReferensi = noReferensiField.getText().trim();
        String tanggalWaktu = tanggalWaktuField.getText().trim();
        String jenis = jenisTransaksiComboBox.getValue();
        String berita = beritaField.getText().trim();
        String noRekeningPenerima = penerimaField.getText().trim();
        String namaPenerima = namaPenerimaField.getText().trim();
        String namaBankTujuan = namaBankTujuanField.getText().trim();
        String mataUang = mataUangField.getText().trim().toUpperCase(Locale.ROOT);
        Rekening pengirim = rekeningPengirimAktif;

        if (pengirim == null) {
            showAlert("Validasi", "Akun yang login belum memiliki rekening pengirim.");
            return null;
        }
        java.util.List<String> kosong = new java.util.ArrayList<>();
        if (noReferensi.isEmpty()) kosong.add("No. Referensi");
        if (tanggalWaktu.isEmpty()) kosong.add("Tanggal / Waktu");
        if (jenis == null) kosong.add("Jenis Transaksi");
        if (nominalField.getText().trim().isEmpty()) kosong.add("Nominal");
        if (noRekeningPenerima.isEmpty()) kosong.add("Rekening Penerima");
        if (namaPenerima.isEmpty()) kosong.add("Nama Penerima");
        if (namaBankTujuan.isEmpty()) kosong.add("Bank / Payment Tujuan");
        if (mataUang.isEmpty()) kosong.add("Mata Uang");
        if (!kosong.isEmpty()) {
            showAlert("Validasi", "Field wajib belum diisi:\n- " + String.join("\n- ", kosong));
            return null;
        }
        if (namaPenerima.length() > 100) {
            showAlert("Validasi", "Nama penerima maksimal 100 karakter.");
            return null;
        }
        if (!pengirim.getMataUang().equalsIgnoreCase(mataUang)) {
            showAlert("Validasi", "Mata uang transaksi harus sama dengan mata uang rekening pengirim ("
                    + pengirim.getMataUang() + ").");
            return null;
        }

        Rekening penerima = null;
        for (Rekening rekening : semuaRekening) {
            if (rekening.getNoRekening().equals(noRekeningPenerima)) {
                penerima = rekening;
                break;
            }
        }
        if (penerima != null && pengirim.getId() == penerima.getId()) {
            showAlert("Validasi", "Rekening pengirim dan penerima tidak boleh sama!");
            return null;
        }

        double nominal;
        try {
            nominal = Double.parseDouble(nominalField.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Validasi", "Nominal harus berupa angka!");
            return null;
        }
        if (Double.isNaN(nominal) || Double.isInfinite(nominal) || nominal <= 0) {
            showAlert("Validasi", "Nominal harus berupa angka positif!");
            return null;
        }

        Transaksi transaksi = new Transaksi(noReferensi, tanggalWaktu, jenis, nominal, berita, pengirim, penerima);
        transaksi.setNoRekeningPenerima(noRekeningPenerima);
        transaksi.setNamaPenerima(namaPenerima);
        transaksi.setNamaBankTujuan(namaBankTujuan);
        transaksi.setMataUang(mataUang);

        // Transfer hanya boleh jika nominal (+ biaya admin bila ada) tidak melebihi saldo.
        BigDecimal totalBayar = BigDecimal.valueOf(nominal).add(transaksi.getBiayaAdminDecimal());
        if (totalBayar.compareTo(BigDecimal.valueOf(pengirim.getSaldo())) > 0) {
            String pesan = "Saldo tidak cukup untuk melakukan transfer.\n\n"
                    + "Saldo saat ini : " + formatUang(mataUang, pengirim.getSaldo()) + "\n"
                    + "Nominal        : " + formatUang(mataUang, nominal);
            if (transaksi.getBiayaAdmin() > 0) {
                pesan += "\nBiaya admin    : " + formatUang(mataUang, transaksi.getBiayaAdmin())
                        + "\nTotal bayar    : " + formatUang(mataUang, transaksi.getTotalBayar());
            }
            lblStatus.setText("Transfer gagal - saldo tidak cukup.");
            showAlert(Alert.AlertType.ERROR, "Saldo Tidak Cukup", pesan);
            return null;
        }
        return transaksi;
    }

    private String pesanError(String aksi, SQLException e) {
        if ("23505".equals(e.getSQLState())) {
            return "No. referensi sudah dipakai transaksi lain!";
        }
        return "Gagal " + aksi + ": " + e.getMessage();
    }

    // Mengisi no. referensi & tanggal/waktu otomatis (tetap bisa diubah manual)
    private void isiOtomatis() {
        noReferensiField.setText(UUID.randomUUID().toString().toUpperCase().replace("-", "").substring(0, 16));
        tanggalWaktuField.setText(new SimpleDateFormat("dd MMM yyyy HH:mm:ss").format(new Date()));
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void clearForm() {
        jenisTransaksiComboBox.getSelectionModel().selectFirst();
        nominalField.clear();
        beritaField.clear();
        penerimaField.clear();
        namaPenerimaField.clear();
        namaBankTujuanField.clear();
        mataUangField.setText(rekeningPengirimAktif == null ? "" : rekeningPengirimAktif.getMataUang());
        isiOtomatis();
    }
}