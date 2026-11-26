package com.bank.model;

public class VirtualAccount extends Rekening {
    private String kodeCompany;
    private String merchantName;

    public VirtualAccount(String noRekening, Customer pemilik, double saldo, String mataUang, String kodeCompany, String merchantName) {
        super(noRekening, pemilik, saldo, mataUang);
        this.kodeCompany = kodeCompany;
        this.merchantName = merchantName;
    }

    public VirtualAccount() {
        super();
    }

    public void setKodeCompany(String kodeCompany) {
        this.kodeCompany = kodeCompany;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = merchantName;
    }

    public String getKodeCompany() {
        return kodeCompany;
    }

    public String getMerchantName() {
        return merchantName;
    }

    // [UBAH] sekarang memanggil biayaAdminMerchant()
    @Override
    public double calcBiayaAdmin(double nominal) {
        return biayaAdminMerchant(merchantName);
    }

    // [BARU] Aturan biaya admin per merchant (dipakai juga untuk VA tujuan di luar sistem).
    public static double biayaAdminMerchant(String merchant) {
        if (merchant != null && (merchant.trim().equalsIgnoreCase("GOPAY") || merchant.trim().equalsIgnoreCase("SHOPEEPAY"))) {
            return 1000.0;
        }
        return 0.0;
    }
}