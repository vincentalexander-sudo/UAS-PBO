package com.bank.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.bank.model.Customer;
import com.bank.model.Rekening;
import com.bank.model.RekeningBank;
import com.bank.model.VirtualAccount;

// TM12 - Joined Table: rekening (parent) + rekening_bank / virtual_account (child).
// TM13 - Association: setiap Rekening membawa objek Customer pemiliknya (JOIN customer + person).
public class RekeningDAO {
    public static final String JENIS_BANK = "Rekening Bank";
    public static final String JENIS_VA = "Virtual Account";

    private static final String SELECT_BASE = "SELECT r.id, r.jenis, r.no_rekening, r.saldo, r.mata_uang, "
            + "p.id AS pemilik_id, p.kode, p.nama, p.no_hp, p.alamat, c.username, c.role, "
            + "b.nama_bank, b.cabang, v.kode_company, v.merchant_name "
            + "FROM rekening r "
            + "JOIN customer c ON c.customer_id = r.customer_id "
            + "JOIN person p ON p.id = c.customer_id "
            + "LEFT JOIN rekening_bank b ON b.rekening_id = r.id "
            + "LEFT JOIN virtual_account v ON v.rekening_id = r.id";

    public List<Rekening> getAll() throws SQLException {
        List<Rekening> hasil = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " ORDER BY r.id");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Customer pemilik = CustomerDAO.mapRow(rs, "pemilik_id");
                Rekening rekening;
                if (JENIS_VA.equals(rs.getString("jenis"))) {
                    rekening = new VirtualAccount(rs.getString("no_rekening"), pemilik, rs.getDouble("saldo"),
                            rs.getString("mata_uang"), rs.getString("kode_company"), rs.getString("merchant_name"));
                } else {
                    rekening = new RekeningBank(rs.getString("no_rekening"), pemilik, rs.getDouble("saldo"),
                            rs.getString("mata_uang"), rs.getString("nama_bank"), rs.getString("cabang"));
                }
                rekening.setId(rs.getInt("id"));
                hasil.add(rekening);
            }
        }
        return hasil;
    }

    // Dipakai RekeningBankDAO / VirtualAccountDAO: hanya rekening dengan jenis tertentu.
    public List<Rekening> getByJenis(String jenis) throws SQLException {
        List<Rekening> hasil = new ArrayList<>();
        for (Rekening r : getAll()) {
            if (jenisDari(r).equals(jenis)) {
                hasil.add(r);
            }
        }
        return hasil;
    }

    public static String jenisDari(Rekening rekening) {
        return rekening instanceof VirtualAccount ? JENIS_VA : JENIS_BANK;
    }

    // INSERT ke rekening (parent) lalu ke tabel child sesuai jenis rekening.
    public void insert(Rekening rekening) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO rekening (jenis, no_rekening, customer_id, saldo, mata_uang) "
                        + "VALUES (?, ?, ?, ?, ?) RETURNING id";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    isiParameterParent(ps, rekening);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        rekening.setId(rs.getInt(1));
                    }
                }
                insertChild(conn, rekening);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public boolean update(Rekening rekening) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int baris;
                String sql = "UPDATE rekening SET jenis = ?, no_rekening = ?, customer_id = ?, saldo = ?, "
                        + "mata_uang = ? WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    isiParameterParent(ps, rekening);
                    ps.setInt(6, rekening.getId());
                    baris = ps.executeUpdate();
                }
                // Jenis bisa berubah (Bank <-> VA): bersihkan kedua child lalu isi ulang child yang sesuai.
                hapusChild(conn, rekening.getId());
                insertChild(conn, rekening);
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
                PreparedStatement ps = conn.prepareStatement("DELETE FROM rekening WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private void isiParameterParent(PreparedStatement ps, Rekening rekening) throws SQLException {
        ps.setString(1, jenisDari(rekening));
        ps.setString(2, rekening.getNoRekening());
        ps.setInt(3, rekening.getPemilik().getId());
        ps.setDouble(4, rekening.getSaldo());
        ps.setString(5, rekening.getMataUang());
    }

    private void insertChild(Connection conn, Rekening rekening) throws SQLException {
        if (rekening instanceof VirtualAccount) {
            VirtualAccount va = (VirtualAccount) rekening;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO virtual_account (rekening_id, kode_company, merchant_name) VALUES (?, ?, ?)")) {
                ps.setInt(1, va.getId());
                ps.setString(2, va.getKodeCompany());
                ps.setString(3, va.getMerchantName());
                ps.executeUpdate();
            }
        } else {
            RekeningBank bank = (RekeningBank) rekening;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO rekening_bank (rekening_id, nama_bank, cabang) VALUES (?, ?, ?)")) {
                ps.setInt(1, bank.getId());
                ps.setString(2, bank.getNamaBank());
                ps.setString(3, bank.getCabang());
                ps.executeUpdate();
            }
        }
    }

    private void hapusChild(Connection conn, int id) throws SQLException {
        for (String tabel : new String[] { "rekening_bank", "virtual_account" }) {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + tabel + " WHERE rekening_id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        }
    }
}
