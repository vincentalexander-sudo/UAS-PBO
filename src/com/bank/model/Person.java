package com.bank.model;

// TM13 - Abstract class: Person tidak boleh diinstansiasi langsung.
// Setiap child class wajib mengimplementasikan validate() sesuai aturannya sendiri.
public abstract class Person {
    private int id;
    private String kode;
    private String nama;
    private String noHP;
    private String alamat;

    public Person(String kode, String nama, String noHP, String alamat) {
        this.kode = kode;
        this.nama = nama;
        this.noHP = noHP;
        this.alamat = alamat;
    }

    public Person() {
    }

    public void setKode(String kode) {
        this.kode = kode;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public void setNoHP(String noHP) {
        this.noHP = noHP;
    }

    public void setAlamat(String alamat) {
        this.alamat = alamat;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getAlamat() {
        return alamat;
    }

    public String getKode() {
        return kode;
    }

    public String getNama() {
        return nama;
    }

    public String getNoHP() {
        return noHP;
    }

    public int getId() {
        return id;
    }

    // Abstract method
    public abstract boolean validate();
}
