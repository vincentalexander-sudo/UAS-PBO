package com.bank.controller;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

import com.bank.model.Rekening;
import com.bank.model.Transaksi;
import com.bank.model.VirtualAccount;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.transform.Scale;
import javafx.stage.FileChooser;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.TextAlignment;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

// Struk bukti transfer. Ada dua tampilan:
//  - Transfer ke Rekening Bank
//  - Transfer ke Nexa Virtual Account (ada biaya admin & total bayar)
public final class StrukDialog {
    private static final String TEAL = "#2bb8b0";
    private static final String NAVY = "#0b3a5e";
    private static final String GREY = "#5c6b7a";
    private static final String LINE = "#e3e7ec";

    private StrukDialog() {
    }

    public static void tampilkan(Window owner, Transaksi t) {
        VBox root = new VBox();
        root.setStyle("-fx-background-color: white;");
        root.setPadding(new Insets(20, 24, 24, 24));
        root.setAlignment(Pos.TOP_CENTER);

        root.getChildren().add(buatLogo());
        root.getChildren().add(garisPutusPutus());
        root.getChildren().add(buatIkonCentang());

        Label judul = new Label("Transfer Berhasil");
        judul.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: " + NAVY + ";");
        VBox.setMargin(judul, new Insets(16, 0, 4, 0));

        Label tanggal = new Label(t.getTanggalWaktu());
        tanggal.setStyle("-fx-font-size: 13px; -fx-text-fill: " + GREY + ";");

        Label jumlah = new Label(uang(t.getMataUang(), t.getNominal()));
        jumlah.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: " + NAVY + ";");
        VBox.setMargin(jumlah, new Insets(8, 0, 18, 0));

        root.getChildren().addAll(judul, tanggal, jumlah);

        VBox detail = new VBox();
        detail.setFillWidth(true);
        if (t.isTransferVirtualAccount()) {
            isiStrukVirtualAccount(detail, t);
        } else {
            isiStrukRekeningBank(detail, t);
        }
        root.getChildren().add(detail);

        if (t.getPenerima() == null) {
            Label eksternal = new Label("Tujuan di luar sistem Nexa: transfer dicatat, saldo penerima tidak diperbarui.");
            eksternal.setWrapText(true);
            eksternal.setStyle("-fx-font-size: 11px; -fx-text-fill: " + GREY + ";");
            VBox.setMargin(eksternal, new Insets(10, 0, 0, 0));
            root.getChildren().add(eksternal);
        }

        Stage stage = new Stage();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Bukti Transaksi");

        // root = isi struk saja (yang disimpan jadi gambar). Tombol ada di luar root.
        Button simpan = new Button("Download Struk (PNG)");
        simpan.getStyleClass().add("btn-primary");
        simpan.setMaxWidth(Double.MAX_VALUE);
        simpan.setOnAction(e -> simpanSebagaiGambar(stage, root, t));

        Button tutup = new Button("Tutup");
        tutup.setMaxWidth(Double.MAX_VALUE);
        tutup.setOnAction(e -> stage.close());

        HBox tombol = new HBox(10, simpan, tutup);
        HBox.setHgrow(simpan, Priority.ALWAYS);
        HBox.setHgrow(tutup, Priority.ALWAYS);
        tombol.setPadding(new Insets(0, 24, 24, 24));
        tombol.setStyle("-fx-background-color: white;");

        VBox halaman = new VBox(root, tombol);
        halaman.setStyle("-fx-background-color: white;");

        ScrollPane scroll = new ScrollPane(halaman);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: white; -fx-background: white;");

        Scene scene = new Scene(scroll, 420, 720);
        java.net.URL css = StrukDialog.class.getResource("/com/bank/view/style.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setScene(scene);
        stage.showAndWait();
    }

    // ===== Download struk sebagai gambar PNG =====
    private static void simpanSebagaiGambar(Window owner, VBox struk, Transaksi t) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Simpan Struk");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Gambar PNG", "*.png"));
        String ref = t.getNoReferensi() == null ? "transaksi" : t.getNoReferensi().replaceAll("[^A-Za-z0-9_-]", "_");
        chooser.setInitialFileName("Struk-" + ref + ".png");
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }
        try {
            // Skala 2x supaya hasil tajam. Snapshot mengambil seluruh struk walau harus di-scroll.
            double skala = 2.0;
            int lebar = (int) Math.ceil(struk.getWidth() * skala);
            int tinggi = (int) Math.ceil(struk.getHeight() * skala);
            SnapshotParameters param = new SnapshotParameters();
            param.setFill(Color.WHITE);
            param.setTransform(new Scale(skala, skala));
            WritableImage gambar = new WritableImage(lebar, tinggi);
            struk.snapshot(param, gambar);

            PixelReader reader = gambar.getPixelReader();
            BufferedImage hasil = new BufferedImage(lebar, tinggi, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < tinggi; y++) {
                for (int x = 0; x < lebar; x++) {
                    hasil.setRGB(x, y, reader.getArgb(x, y));
                }
            }
            if (!javax.imageio.ImageIO.write(hasil, "png", file)) {
                throw new IOException("Format PNG tidak didukung");
            }
            Alert info = new Alert(Alert.AlertType.INFORMATION, "Struk tersimpan di:\n" + file.getAbsolutePath());
            info.initOwner(owner);
            info.setHeaderText(null);
            info.showAndWait();
        } catch (IOException | RuntimeException ex) {
            Alert gagal = new Alert(Alert.AlertType.ERROR, "Gagal menyimpan struk: " + ex.getMessage());
            gagal.initOwner(owner);
            gagal.setHeaderText(null);
            gagal.showAndWait();
        }
    }

    // ===== Struk 1: Rekening Bank =====
    private static void isiStrukRekeningBank(VBox box, Transaksi t) {
        String mataUang = t.getMataUang();
        tambahBaris(box, "Nama Penerima", upper(t.getNamaPenerima()));
        tambahBaris(box, "Rekening Tujuan", t.getNoRekeningPenerima());
        tambahBaris(box, "Bank Tujuan", upper(t.getNamaBankTujuan()));
        tambahBaris(box, "Jenis Transaksi", t.getJenisTransaksi());
        tambahBaris(box, "Mata Uang Tujuan", namaMataUang(mataUang));
        tambahBaris(box, "Dari Rekening", samarkan(rekeningPengirim(t)));
        tambahBaris(box, "Mata Uang Asal", namaMataUang(mataUang));
        tambahBaris(box, "Nominal Tujuan", uang(mataUang, t.getNominal()));
        tambahBaris(box, "Berita", t.getBerita() == null ? "" : t.getBerita());
        tambahBaris(box, "No. Referensi", t.getNoReferensi());
    }

    // ===== Struk 2: Virtual Account =====
    private static void isiStrukVirtualAccount(VBox box, Transaksi t) {
        String mataUang = t.getMataUang();
        tambahBaris(box, "No. Nexa Virtual Account", t.getNoRekeningPenerima());
        tambahBaris(box, "Nama", upper(t.getNamaPenerima()));
        tambahBaris(box, "Nama Produk", namaProduk(t));
        tambahBaris(box, "Dari Rekening", samarkan(rekeningPengirim(t)));
        tambahBaris(box, "Nominal Bayar", uang(mataUang, t.getNominal()));
        tambahBaris(box, "Biaya Admin", uang(mataUang, t.getBiayaAdmin()));
        tambahBaris(box, "Total Bayar", uang(mataUang, t.getTotalBayar()));
        tambahBaris(box, "Jenis Transaksi", t.getJenisTransaksi());
        tambahBaris(box, "No. Referensi", t.getNoReferensi());

        Label catatan = new Label("Catatan");
        catatan.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1a73b8;");
        VBox.setMargin(catatan, new Insets(14, 0, 4, 0));
        Label isi = new Label("Biaya Termasuk PPN (Bila ada)\nGrub Nexa");
        isi.setStyle("-fx-font-size: 12px; -fx-text-fill: " + GREY + ";");
        box.getChildren().addAll(catatan, isi);
    }

    private static String namaProduk(Transaksi t) {
        String merchant;
        if (t.getPenerima() instanceof VirtualAccount) {
            merchant = ((VirtualAccount) t.getPenerima()).getMerchantName();
        } else {
            merchant = t.getNamaBankTujuan();
        }
        return upper(merchant) + " TOPUP";
    }

    private static String rekeningPengirim(Transaksi t) {
        Rekening pengirim = t.getPengirim();
        return pengirim == null ? "-" : pengirim.getNoRekening();
    }

    // ===== Komponen tampilan =====
    private static void tambahBaris(VBox box, String label, String nilai) {
        Label kiri = new Label(label);
        kiri.setWrapText(true);
        kiri.setPrefWidth(140);
        kiri.setMinWidth(Region.USE_PREF_SIZE);
        kiri.setStyle("-fx-font-size: 13px; -fx-text-fill: " + GREY + ";");

        Label kanan = new Label(nilai == null ? "" : nilai);
        kanan.setWrapText(true);
        kanan.setMaxWidth(Double.MAX_VALUE);
        kanan.setAlignment(Pos.TOP_RIGHT);
        kanan.setTextAlignment(TextAlignment.RIGHT);
        kanan.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1c2b3a;");
        HBox.setHgrow(kanan, Priority.ALWAYS);

        HBox baris = new HBox(10, kiri, kanan);
        baris.setAlignment(Pos.TOP_LEFT);
        baris.setPadding(new Insets(10, 0, 10, 0));

        Region garis = new Region();
        garis.setMinHeight(1);
        garis.setPrefHeight(1);
        garis.setMaxHeight(1);
        garis.setStyle("-fx-background-color: " + LINE + ";");

        box.getChildren().addAll(baris, garis);
    }

    private static Region garisPutusPutus() {
        Region garis = new Region();
        garis.setMinHeight(1);
        garis.setPrefHeight(1);
        garis.setMaxHeight(1);
        garis.setStyle("-fx-border-color: #c3c9d2; -fx-border-style: dashed; -fx-border-width: 1 0 0 0;");
        VBox.setMargin(garis, new Insets(14, 0, 22, 0));
        return garis;
    }

    private static StackPane buatIkonCentang() {
        Circle cincin = new Circle(46, Color.WHITE);
        cincin.setStroke(Color.web(TEAL));
        cincin.setStrokeWidth(4);
        Circle isi = new Circle(37, Color.web(TEAL));
        Polyline centang = new Polyline(-17, 1, -6, 12, 17, -11);
        centang.setStroke(Color.WHITE);
        centang.setStrokeWidth(7);
        centang.setStrokeLineCap(StrokeLineCap.ROUND);
        centang.setStrokeLineJoin(StrokeLineJoin.ROUND);
        centang.setFill(null);
        StackPane ikon = new StackPane(cincin, isi, centang);
        ikon.setMaxSize(96, 96);
        return ikon;
    }

    private static HBox buatLogo() {
        HBox box = new HBox();
        box.setAlignment(Pos.CENTER);
        java.net.URL url = StrukDialog.class.getResource("/com/bank/view/nexa-logo.png");
        if (url != null) {
            ImageView logo = new ImageView(new Image(url.toExternalForm()));
            logo.setPreserveRatio(true);
            logo.setFitHeight(44);
            box.getChildren().add(logo);
        } else {
            Label teks = new Label("NEXA");
            teks.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #dc1f26;");
            box.getChildren().add(teks);
        }
        return box;
    }

    // ===== Format =====
    private static String uang(String mataUang, double nilai) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return (mataUang == null ? "IDR" : mataUang) + " " + format.format(nilai);
    }

    private static String namaMataUang(String kode) {
        if (kode == null || kode.trim().isEmpty()) {
            return "-";
        }
        try {
            return kode + " - " + Currency.getInstance(kode.trim().toUpperCase(Locale.ROOT))
                    .getDisplayName(Locale.ENGLISH);
        } catch (IllegalArgumentException e) {
            return kode;
        }
    }

    // 0987654321 -> 098 - 7** - **21
    private static String samarkan(String noRekening) {
        if (noRekening == null || noRekening.isEmpty()) {
            return "-";
        }
        int n = noRekening.length();
        if (n <= 6) {
            return noRekening;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(i < 4 || i >= n - 2 ? noRekening.charAt(i) : '*');
        }
        String m = sb.toString();
        return m.substring(0, 3) + " - " + m.substring(3, 6) + " - " + m.substring(6);
    }

    private static String upper(String s) {
        return s == null ? "-" : s.toUpperCase(Locale.ROOT);
    }
}