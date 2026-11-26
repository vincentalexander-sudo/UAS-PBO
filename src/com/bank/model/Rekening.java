package com.bank.model;

// TM13 - Abstract class: biaya admin berbeda untuk tiap jenis rekening,
// sehingga calcBiayaAdmin() wajib diimplementasikan oleh child class.
public abstract class Rekening {
    private int id;
    private String noRekening;
    private Customer pemilik; // Association: setiap Rekening dimiliki tepat satu Customer
    private double saldo;
    private String mataUang;

    public Rekening(String noRekening, Customer pemilik, double saldo, String mataUang) {
        this.noRekening = noRekening;
        this.pemilik = pemilik;
        this.saldo = saldo;
        this.mataUang = mataUang;
    }

    public Rekening() {
    }

    public void setNoRekening(String noRekening) {
        this.noRekening = noRekening;
    }

    public void setPemilik(Customer pemilik) {
        this.pemilik = pemilik;
    }

    public void setSaldo(double saldo) {
        this.saldo = saldo;
    }

    public void setMataUang(String mataUang) {
        this.mataUang = mataUang;
    }

    public String getNoRekening() {
        return noRekening;
    }

    public Customer getPemilik() {
        return pemilik;
    }

    // Kemudahan akses nama pemilik lewat association
    public String getNamaPemilik() {
        return pemilik != null ? pemilik.getNama() : "-";
    }

    public double getSaldo() {
        return saldo;
    }

    public String getMataUang() {
        return mataUang;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    // Abstract method
    public abstract double calcBiayaAdmin(double nominal);
}
