package com.bank.model;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class Transaksi {
    private int id;
    private String noReferensi;
    private String tanggalWaktu;
    private String status;
    private String jenisTransaksi;
    private double nominal;
    private String berita;
    private Rekening pengirim;
    private Rekening penerima;
    private String noRekeningPenerima;
    private String namaPenerima;
    private String mataUang;
    private String namaBankTujuan;

    public Transaksi(String noReferensi, String tanggalWaktu, String jenisTransaksi, double nominal, String berita, Rekening pengirim, Rekening penerima) {
        this.noReferensi = noReferensi;
        this.tanggalWaktu = tanggalWaktu;
        this.status = "pending";
        this.jenisTransaksi = jenisTransaksi;
        this.nominal = nominal;
        this.berita = berita;
        this.pengirim = pengirim;
        this.penerima = penerima;
        this.noRekeningPenerima = penerima == null ? null : penerima.getNoRekening();
        this.namaPenerima = penerima == null ? null : penerima.getNamaPemilik();
        this.mataUang = pengirim == null ? null : pengirim.getMataUang();
        this.namaBankTujuan = null;
    }

    public Transaksi() {
        this.status = "pending";
    }

    public void setNoReferensi(String noReferensi) {
        this.noReferensi = noReferensi;
    }

    public void setTanggalWaktu(String tanggalWaktu) {
        this.tanggalWaktu = tanggalWaktu;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setJenisTransaksi(String jenisTransaksi) {
        this.jenisTransaksi = jenisTransaksi;
    }

    public void setNominal(double nominal) {
        this.nominal = nominal;
    }

    public void setBerita(String berita) {
        this.berita = berita;
    }

    public void setPengirim(Rekening pengirim) {
        this.pengirim = pengirim;
    }

    public void setPenerima(Rekening penerima) {
        this.penerima = penerima;
        if (penerima != null) {
            this.noRekeningPenerima = penerima.getNoRekening();
        }
    }

    public void setNoRekeningPenerima(String noRekeningPenerima) {
        this.noRekeningPenerima = noRekeningPenerima == null ? null : noRekeningPenerima.trim();
    }

    public void setNamaPenerima(String namaPenerima) {
        this.namaPenerima = namaPenerima == null ? null : namaPenerima.trim();
    }

    public void setMataUang(String mataUang) {
        this.mataUang = mataUang == null ? null : mataUang.trim().toUpperCase();
    }

    public void setNamaBankTujuan(String namaBankTujuan) {
        this.namaBankTujuan = namaBankTujuan == null ? null : namaBankTujuan.trim();
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNoReferensi() {
        return noReferensi;
    }

    public String getTanggalWaktu() {
        return tanggalWaktu;
    }

    public String getStatus() {
        return status;
    }

    public String getJenisTransaksi() {
        return jenisTransaksi;
    }

    public double getNominal() {
        return nominal;
    }

    public String getBerita() {
        return berita;
    }

    public Rekening getPengirim() {
        return pengirim;
    }

    public Rekening getPenerima() {
        return penerima;
    }

    public String getNoRekeningPenerima() {
        return penerima == null ? noRekeningPenerima : penerima.getNoRekening();
    }

    public String getNamaPenerima() {
        if (penerima != null) {
            return penerima.getNamaPemilik();
        }
        return namaPenerima;
    }

    public String getMataUang() {
        return mataUang == null && pengirim != null ? pengirim.getMataUang() : mataUang;
    }

    public String getNamaBankTujuan() {
        return namaBankTujuan;
    }

    public int getId() {
        return id;
    }

    // [BARU] ---------------------------------------------------------------
    public boolean isTransferVirtualAccount() {
        return jenisTransaksi != null && jenisTransaksi.toLowerCase().contains("virtual account");
    }

    // Biaya admin hanya untuk transfer Virtual Account (sesuai struk), bank-ke-bank tanpa biaya.
    public double getBiayaAdmin() {
        if (!isTransferVirtualAccount()) {
            return 0.0;
        }
        if (penerima instanceof VirtualAccount) {
            return penerima.calcBiayaAdmin(nominal);
        }
        return VirtualAccount.biayaAdminMerchant(namaBankTujuan);
    }

    public BigDecimal getBiayaAdminDecimal() {
        return BigDecimal.valueOf(getBiayaAdmin()).setScale(2, RoundingMode.HALF_UP);
    }

    public double getTotalBayar() {
        return nominal + getBiayaAdmin();
    }
    // ----------------------------------------------------------------------

    public boolean processTransfer() {
        if (pengirim == null || getNoRekeningPenerima() == null || getNoRekeningPenerima().trim().isEmpty()) {
            status = "Transfer Gagal - Rekening Tidak Valid";
            return false;
        }
        if (namaBankTujuan == null || namaBankTujuan.trim().isEmpty()) {
            status = "Transfer Gagal - Nama Bank Tujuan Wajib Diisi";
            return false;
        }
        if (getNoRekeningPenerima().length() > 30) {
            status = "Transfer Gagal - Nomor Rekening Maksimal 30 Karakter";
            return false;
        }
        BigDecimal saldoPenerima = penerima == null ? null : BigDecimal.valueOf(penerima.getSaldo());
        return processTransfer(BigDecimal.valueOf(pengirim.getSaldo()), saldoPenerima);
    }

    public boolean processTransfer(BigDecimal saldoPengirim, BigDecimal saldoPenerima) {
        if (pengirim == null || getNoRekeningPenerima() == null || getNoRekeningPenerima().trim().isEmpty()) {
            status = "Transfer Gagal - Rekening Tidak Valid";
            return false;
        }
        if (namaBankTujuan == null || namaBankTujuan.trim().isEmpty()) {
            status = "Transfer Gagal - Nama Bank Tujuan Wajib Diisi";
            return false;
        }
        if (getNoRekeningPenerima().length() > 30) {
            status = "Transfer Gagal - Nomor Rekening Maksimal 30 Karakter";
            return false;
        }
        if (penerima != null && pengirim.getId() == penerima.getId()) {
            status = "Transfer Gagal - Rekening Sama";
            return false;
        }
        if (Double.isNaN(nominal) || Double.isInfinite(nominal) || nominal <= 0) {
            status = "Transfer Gagal - Nominal Tidak Valid";
            return false;
        }

        BigDecimal jumlah;
        try {
            jumlah = BigDecimal.valueOf(nominal).setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            status = "Transfer Gagal - Nominal Maksimal 2 Desimal";
            return false;
        }

        // [UBAH] Saldo harus cukup untuk nominal + biaya admin (jika ada).
        BigDecimal totalBayar = jumlah.add(getBiayaAdminDecimal());
        if (saldoPengirim == null || saldoPengirim.compareTo(totalBayar) < 0
                || (penerima != null && saldoPenerima == null)) {
            status = "Transfer Gagal - Saldo Tidak Cukup";
            return false;
        }

        // [UBAH] pengirim dikurangi total (nominal + admin), penerima tetap +nominal
        pengirim.setSaldo(saldoPengirim.subtract(totalBayar).doubleValue());
        if (penerima != null) {
            penerima.setSaldo(saldoPenerima.add(jumlah).doubleValue());
        }
        status = "Transfer Berhasil";
        return true;
    }

    public void saveToFile(String fileName) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName, true))) {
            writer.println("=========================================");
            writer.println("STATUS TRANSAKSI: " + status);
            writer.println("No. Referensi   : " + noReferensi);
            writer.println("Tanggal / Waktu : " + tanggalWaktu);
            writer.println("Jenis Transaksi : " + jenisTransaksi);
            writer.println("Nominal         : " + (getMataUang() != null ? getMataUang() : "IDR") + " " + String.format("%,.2f", nominal));
            writer.println("Berita          : " + berita);
            writer.println("Pengirim        : " + (pengirim != null ? pengirim.getNamaPemilik() + " (" + pengirim.getNoRekening() + ")" : "-"));
            writer.println("Penerima        : " + (penerima != null
                    ? penerima.getNamaPemilik() + " (" + penerima.getNoRekening() + ")"
                    : getNamaPenerima() + " (" + getNoRekeningPenerima() + ")"));
            writer.println("Nama Bank Tujuan: " + (namaBankTujuan == null ? "-" : namaBankTujuan));
            writer.println("=========================================\n");
            System.out.println("Data transaksi berhasil disimpan ke file: " + fileName);
        } catch (IOException e) {
            System.out.println(" Gagal menyimpan data transaksi: " + e.getMessage());
        }
    }

    public void readFromFile(String fileName) {
        System.out.println("\n=== Riwayat Transaksi ===");
        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }
        } catch (IOException e) {
            System.out.println("Gagal membaca file transaksi: " + e.getMessage());
        }
    }
}