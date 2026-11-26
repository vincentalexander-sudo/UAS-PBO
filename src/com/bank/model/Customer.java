package com.bank.model;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Scanner;
import java.util.regex.Pattern;

import org.mindrot.jbcrypt.BCrypt;

public class Customer extends Person implements Login {
    // Username: 4-30 karakter huruf/angka/titik/underscore
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._]{4,30}$");
    // Password: 8-20 karakter, min. 1 angka, 1 huruf kecil, 1 huruf besar, 1 karakter spesial, tanpa spasi
    private static final Pattern PASSWORD_PATTERN = Pattern
            .compile("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&*()_+=\\-])(?=\\S+$).{8,20}$");
    private static final Pattern BCRYPT_HASH_PATTERN = Pattern
            .compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    private String username;
    private String password;
    private Role role = Role.USER;

    public Customer(String kode, String nama, String noHP, String alamat, String username, String password) {
        super(kode, nama, noHP, alamat);
        this.username = username;
        this.password = password;
    }

    public Customer() {
        super();
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role == null ? Role.USER : role;
    }

    // Implementasi abstract method validate() dari Person
    @Override
    public boolean validate() {
        return validateProfile()
                && getPassword() != null
                && PASSWORD_PATTERN.matcher(getPassword()).matches();
    }

    public boolean validateProfile() {
        if (getUsername() == null || getNoHP() == null) {
            return false;
        }
        return USERNAME_PATTERN.matcher(getUsername()).matches()
                && getNoHP().matches("\\d+")
                && getNoHP().length() >= 8 && getNoHP().length() <= 15;
    }

    // Pesan aturan validasi yang ditampilkan di GUI ketika validate() bernilai false
    public static String aturanValidasi() {
        return "Aturan validasi:\n"
                + "- Username: 4-30 karakter (huruf, angka, titik, underscore)\n"
                + "- Password: 8-20 karakter, minimal 1 angka, 1 huruf kecil, 1 huruf besar,\n"
                + "  1 karakter spesial (!@#$%^&*()_+=-), tanpa spasi\n"
                + "- No. HP: hanya angka, 8-15 digit";
    }

    @Override
    public void signUp() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("\n=== FORM REGISTRASI CUSTOMER ===");
        System.out.print("Masukkan Kode Customer : ");
        setKode(scanner.nextLine());
        System.out.print("Masukkan Nama Lengkap   : ");
        setNama(scanner.nextLine());
        System.out.print("Masukkan No. HP         : ");
        setNoHP(scanner.nextLine());
        System.out.print("Masukkan Alamat         : ");
        setAlamat(scanner.nextLine());
        System.out.print("Buat Username           : ");
        this.username = scanner.nextLine();
        System.out.print("Buat Password           : ");
        this.password = scanner.nextLine();

        saveAkunToFile("akun.txt");
        System.out.println("Registrasi berhasil! Akun Anda telah tersimpan di akun.txt.");
    }

    @Override
    public void signIn() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("\n=== FORM LOGIN CUSTOMER ===");
        System.out.print("Masukkan Username : ");
        String inputUser = scanner.nextLine();
        System.out.print("Masukkan Password : ");
        String inputPass = scanner.nextLine();

        if (validateLogin("akun.txt", inputUser, inputPass)) {
            System.out.println("Login berhasil! Selamat datang, " + getNama() + " (" + this.username + ").");
        } else {
            System.out.println("Akun tidak ditemukan!");
            this.username = null; // Reset penanda jika login gagal
        }
    }

    private void saveAkunToFile(String fileName) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName, true))) {
            writer.println(username + "," + BCrypt.hashpw(password, BCrypt.gensalt()) + ","
                    + getKode() + "," + getNama() + "," + getNoHP() + "," + getAlamat());
        } catch (IOException e) {
            System.out.println("Gagal menyimpan akun ke file: " + e.getMessage());
        }
    }

    private boolean validateLogin(String fileName, String user, String pass) {
        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",");
                if (data.length >= 2) {
                    String storedPassword = data[1].trim();
                    boolean passwordMatches = BCRYPT_HASH_PATTERN.matcher(storedPassword).matches()
                            ? BCrypt.checkpw(pass, storedPassword)
                            : storedPassword.equals(pass);
                    if (data[0].trim().equals(user) && passwordMatches) {
                        this.username = data[0].trim();
                        this.password = null;
                        if (data.length >= 6) {
                            setKode(data[2].trim());
                            setNama(data[3].trim());
                            setNoHP(data[4].trim());
                            setAlamat(data[5].trim());
                        }
                        return true;
                    }
                }
            }
        } catch (IOException e) {
            System.out.println("Gagal membaca file akun: " + e.getMessage());
        }
        return false;
    }
}
