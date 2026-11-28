package com.bank.database;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.bank.model.Customer;
import com.bank.model.Person;
import com.bank.model.Role;

import org.mindrot.jbcrypt.BCrypt;
public class CustomerDAO {
    private static final String SELECT_BASE = "SELECT p.id, p.kode, p.nama, p.no_hp, p.alamat, "
            + "c.username, c.role FROM person p JOIN customer c ON c.customer_id = p.id";
    private static final String SELECT_LOGIN = "SELECT p.id, p.kode, p.nama, p.no_hp, p.alamat, "
            + "c.username, c.password, c.role FROM person p JOIN customer c ON c.customer_id = p.id "
            + "WHERE c.username = ?";

    public List<Customer> getAll() throws SQLException {
        List<Customer> hasil = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " ORDER BY p.id");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(mapRow(rs, "id"));
            }
        }
        return hasil;
    }

    // Person yang sudah ada di tabel person tetapi belum punya akun di tabel customer.
    public List<Person> getPersonTanpaAkun() throws SQLException {
        List<Person> hasil = new ArrayList<>();
        String sql = "SELECT p.id, p.kode, p.nama, p.no_hp, p.alamat FROM person p "
                + "WHERE NOT EXISTS (SELECT 1 FROM customer c WHERE c.customer_id = p.id) ORDER BY p.id";
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Customer c = new Customer(rs.getString("kode"), rs.getString("nama"),
                        rs.getString("no_hp"), rs.getString("alamat"), null, null);
                c.setId(rs.getInt("id"));
                hasil.add(c);
            }
        }
        return hasil;
    }

    // Mengembalikan Customer yang cocok, atau null jika username/password salah.
    public Customer login(String username, String password) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SELECT_LOGIN)) {
            ps.setString(1, username);
            String storedPassword;
            Customer customer;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                storedPassword = rs.getString("password");
                boolean legacyPassword = !isBcryptHash(storedPassword);
                boolean passwordMatches = legacyPassword
                        ? MessageDigest.isEqual(password.getBytes(StandardCharsets.UTF_8),
                                storedPassword.getBytes(StandardCharsets.UTF_8))
                        : BCrypt.checkpw(password, storedPassword);
                if (!passwordMatches) {
                    return null;
                }

                customer = mapRow(rs, "id");
            }

            if (!isBcryptHash(storedPassword)) {
                String sql = "UPDATE customer SET password = ? WHERE customer_id = ? AND password = ?";
                try (PreparedStatement update = conn.prepareStatement(sql)) {
                    update.setString(1, BCrypt.hashpw(password, BCrypt.gensalt()));
                    update.setInt(2, customer.getId());
                    update.setString(3, storedPassword);
                    update.executeUpdate();
                }
            }
            return customer;
        }
    }

    // INSERT ke person (parent) lalu customer (child) dengan id yang sama.
    public void insert(Customer customer) throws SQLException {
        String sqlPerson = "INSERT INTO person (kode, nama, no_hp, alamat) VALUES (?, ?, ?, ?) RETURNING id";
        String sqlCustomer = "INSERT INTO customer (customer_id, username, password, role) VALUES (?, ?, ?, ?)";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sqlPerson)) {
                    ps.setString(1, customer.getKode());
                    ps.setString(2, customer.getNama());
                    ps.setString(3, customer.getNoHP());
                    ps.setString(4, customer.getAlamat());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        customer.setId(rs.getInt(1));
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(sqlCustomer)) {
                    ps.setInt(1, customer.getId());
                    ps.setString(2, customer.getUsername());
                    ps.setString(3, BCrypt.hashpw(customer.getPassword(), BCrypt.gensalt()));
                    ps.setString(4, customer.getRole().name());
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Membuat akun customer dari person yang SUDAH ada: baris person dipakai ulang (tidak dibuat baru),
    // hanya baris child di tabel customer yang ditambahkan dengan id yang sama.
    public void insertDariPerson(Customer customer) throws SQLException {
        String sqlPerson = "UPDATE person SET kode = ?, nama = ?, no_hp = ?, alamat = ? WHERE id = ?";
        String sqlCustomer = "INSERT INTO customer (customer_id, username, password, role) VALUES (?, ?, ?, ?)";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sqlPerson)) {
                    ps.setString(1, customer.getKode());
                    ps.setString(2, customer.getNama());
                    ps.setString(3, customer.getNoHP());
                    ps.setString(4, customer.getAlamat());
                    ps.setInt(5, customer.getId());
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Person dengan id " + customer.getId() + " tidak ditemukan.");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(sqlCustomer)) {
                    ps.setInt(1, customer.getId());
                    ps.setString(2, customer.getUsername());
                    ps.setString(3, BCrypt.hashpw(customer.getPassword(), BCrypt.gensalt()));
                    ps.setString(4, customer.getRole().name());
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public boolean update(Customer customer) throws SQLException {
        String sqlPerson = "UPDATE person SET kode = ?, nama = ?, no_hp = ?, alamat = ? WHERE id = ?";
        String sqlCustomer = "UPDATE customer SET username = ?, password = COALESCE(?, password), role = ? "
                + "WHERE customer_id = ?";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int baris;
                try (PreparedStatement ps = conn.prepareStatement(sqlPerson)) {
                    ps.setString(1, customer.getKode());
                    ps.setString(2, customer.getNama());
                    ps.setString(3, customer.getNoHP());
                    ps.setString(4, customer.getAlamat());
                    ps.setInt(5, customer.getId());
                    baris = ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(sqlCustomer)) {
                    ps.setString(1, customer.getUsername());
                    String password = customer.getPassword();
                    ps.setString(2, password == null || password.isEmpty()
                            ? null
                            : BCrypt.hashpw(password, BCrypt.gensalt()));
                    ps.setString(3, customer.getRole().name());
                    ps.setInt(4, customer.getId());
                    ps.executeUpdate();
                }
                conn.commit();
                return baris > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Menghapus baris parent; baris child ikut terhapus lewat ON DELETE CASCADE.
    public boolean delete(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM person WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // Dipakai juga oleh RekeningDAO (kolom id Customer bisa memakai alias, mis. "pemilik_id").
    static Customer mapRow(ResultSet rs, String idColumn) throws SQLException {
        Customer c = new Customer(rs.getString("kode"), rs.getString("nama"), rs.getString("no_hp"),
                rs.getString("alamat"), rs.getString("username"), null);
        c.setId(rs.getInt(idColumn));
        Role role = Role.USER;
        String roleValue = rs.getString("role");
        if (roleValue != null) {
            try {
                role = Role.valueOf(roleValue.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                role = Role.USER;
            }
        }
        c.setRole(role);
        return c;
    }

    private static boolean isBcryptHash(String value) {
        return value != null && value.matches("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");
    }
}