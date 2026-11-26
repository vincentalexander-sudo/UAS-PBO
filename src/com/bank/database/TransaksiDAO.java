package com.bank.database;

import com.bank.model.Rekening;
import com.bank.model.Transaksi;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Penerima lokal disimpan sebagai FK; penerima di luar sistem disimpan sebagai nomor rekening.
public class TransaksiDAO {

    // daftarRekening dipakai untuk mencocokkan ID rekening lokal menjadi objek Rekening.
    public List<Transaksi> getAll(List<Rekening> daftarRekening) throws SQLException {
        return getAll(daftarRekening, null);
    }

    public List<Transaksi> getAll(List<Rekening> daftarRekening, Integer customerId) throws SQLException {
        Map<Integer, Rekening> peta = new HashMap<>();
        for (Rekening r : daftarRekening) {
            peta.put(r.getId(), r);
        }

        String sql = "SELECT t.id, t.no_referensi, t.tanggal_waktu, t.status, t.jenis_transaksi, t.nominal, t.berita, "
                + "t.pengirim_id, t.penerima_id, t.penerima_no_rekening, t.penerima_nama, t.nama_bank_tujuan, t.mata_uang "
                + "FROM transaksi t ";
        if (customerId != null) {
            sql += "WHERE EXISTS (SELECT 1 FROM rekening rp WHERE rp.id = t.pengirim_id "
                    + "AND rp.customer_id = ?) OR EXISTS (SELECT 1 FROM rekening rr "
                    + "WHERE rr.id = t.penerima_id AND rr.customer_id = ?) ";
        }
        sql += "ORDER BY t.id";
        List<Transaksi> hasil = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            if (customerId != null) {
                ps.setInt(1, customerId);
                ps.setInt(2, customerId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Transaksi t = new Transaksi(rs.getString("no_referensi"), rs.getString("tanggal_waktu"),
                            rs.getString("jenis_transaksi"), rs.getDouble("nominal"), rs.getString("berita"),
                            peta.get(rs.getInt("pengirim_id")), peta.get(rs.getInt("penerima_id")));
                    t.setNoRekeningPenerima(rs.getString("penerima_no_rekening"));
                    t.setNamaPenerima(rs.getString("penerima_nama"));
                    t.setNamaBankTujuan(rs.getString("nama_bank_tujuan"));
                    t.setMataUang(rs.getString("mata_uang"));
                    t.setStatus(rs.getString("status"));
                    t.setId(rs.getInt("id"));
                    hasil.add(t);
                }
            }
        }
        return hasil;
    }

    public void insert(Transaksi t) throws SQLException {
        if (!processTransfer(t)) {
            throw new SQLException(t.getStatus());
        }
    }

    public boolean processTransfer(Transaksi t) throws SQLException {
        if (t.getPengirim() == null || t.getNoRekeningPenerima() == null
                || t.getNoRekeningPenerima().trim().isEmpty()) {
            t.setStatus("Transfer Gagal - Rekening Tidak Valid");
            return false;
        }
        if (t.getNoRekeningPenerima().length() > 30) {
            t.setStatus("Transfer Gagal - Nomor Rekening Maksimal 30 Karakter");
            return false;
        }
        if (t.getNamaPenerima() == null || t.getNamaPenerima().trim().isEmpty()) {
            t.setStatus("Transfer Gagal - Nama Penerima Wajib Diisi");
            return false;
        }
        if (t.getNamaPenerima().length() > 100) {
            t.setStatus("Transfer Gagal - Nama Penerima Maksimal 100 Karakter");
            return false;
        }
        if (t.getNamaBankTujuan() == null || t.getNamaBankTujuan().trim().isEmpty()) {
            t.setStatus("Transfer Gagal - Nama Bank Tujuan Wajib Diisi");
            return false;
        }
        if (t.getNamaBankTujuan().length() > 100) {
            t.setStatus("Transfer Gagal - Nama Bank Tujuan Maksimal 100 Karakter");
            return false;
        }
        if (t.getMataUang() == null || t.getMataUang().trim().isEmpty()) {
            t.setStatus("Transfer Gagal - Mata Uang Wajib Diisi");
            return false;
        }
        Rekening penerima = t.getPenerima();
        if (penerima != null && t.getPengirim().getId() == penerima.getId()) {
            t.setStatus("Transfer Gagal - Rekening Sama");
            return false;
        }

        BigDecimal jumlah;
        try {
            double nominal = t.getNominal();
            if (Double.isNaN(nominal) || Double.isInfinite(nominal) || nominal <= 0) {
                t.setStatus("Transfer Gagal - Nominal Tidak Valid");
                return false;
            }
            jumlah = BigDecimal.valueOf(nominal).setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            t.setStatus("Transfer Gagal - Nominal Maksimal 2 Desimal");
            return false;
        }

        int idPengirim = t.getPengirim().getId();
        Integer idPenerima = penerima == null ? null : penerima.getId();
        double saldoPengirimLama = t.getPengirim().getSaldo();
        double saldoPenerimaLama = penerima == null ? 0 : penerima.getSaldo();
        int idTransaksiLama = t.getId();
        String statusLama = t.getStatus();

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Map<Integer, BigDecimal> saldoTerkunci = new HashMap<>();
                Map<Integer, String> mataUangTerkunci = new HashMap<>();
                String sqlLock = penerima == null
                        ? "SELECT id, saldo, mata_uang FROM rekening WHERE id = ? FOR UPDATE"
                        : "SELECT id, saldo, mata_uang FROM rekening WHERE id IN (?, ?) ORDER BY id FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(sqlLock)) {
                    ps.setInt(1, idPengirim);
                    if (idPenerima != null) {
                        ps.setInt(2, idPenerima);
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            int id = rs.getInt("id");
                            saldoTerkunci.put(id, rs.getBigDecimal("saldo"));
                            mataUangTerkunci.put(id, rs.getString("mata_uang"));
                        }
                    }
                }

                BigDecimal saldoPengirim = saldoTerkunci.get(idPengirim);
                BigDecimal saldoPenerima = idPenerima == null ? null : saldoTerkunci.get(idPenerima);
                if (saldoPengirim == null || (idPenerima != null && saldoPenerima == null)) {
                    throw new SQLException("Rekening pengirim atau penerima tidak ditemukan.");
                }
                if (idPenerima != null
                        && !mataUangTerkunci.get(idPengirim).equals(mataUangTerkunci.get(idPenerima))) {
                    conn.rollback();
                    t.setStatus("Transfer Gagal - Mata Uang Rekening Berbeda");
                    return false;
                }
                if (!mataUangTerkunci.get(idPengirim).equalsIgnoreCase(t.getMataUang())) {
                    conn.rollback();
                    t.setStatus("Transfer Gagal - Mata Uang Tidak Sesuai Rekening Pengirim");
                    return false;
                }

                if (!t.processTransfer(saldoPengirim, saldoPenerima)) {
                    conn.rollback();
                    t.getPengirim().setSaldo(saldoPengirimLama);
                    if (penerima != null) {
                        penerima.setSaldo(saldoPenerimaLama);
                    }
                    return false;
                }

                // [UBAH] saldo pengirim dikurangi nominal + biaya admin
                BigDecimal saldoPengirimBaru = saldoPengirim.subtract(jumlah.add(t.getBiayaAdminDecimal()));
                updateSaldo(conn, idPengirim, saldoPengirimBaru);
                BigDecimal saldoPenerimaBaru = null;
                if (idPenerima != null) {
                    saldoPenerimaBaru = saldoPenerima.add(jumlah);
                    updateSaldo(conn, idPenerima, saldoPenerimaBaru);
                }
                insert(conn, t);
                conn.commit();

                t.getPengirim().setSaldo(saldoPengirimBaru.doubleValue());
                if (penerima != null) {
                    penerima.setSaldo(saldoPenerimaBaru.doubleValue());
                }
                return true;
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                t.getPengirim().setSaldo(saldoPengirimLama);
                if (penerima != null) {
                    penerima.setSaldo(saldoPenerimaLama);
                }
                t.setId(idTransaksiLama);
                t.setStatus(statusLama);
                throw e;
            }
        }
    }

    public boolean update(Transaksi t) throws SQLException {
        String sql = "UPDATE transaksi SET no_referensi = ?, tanggal_waktu = ?, status = ?, jenis_transaksi = ?, "
                + "nominal = ?, berita = ?, pengirim_id = ?, penerima_id = ?, penerima_no_rekening = ?, "
                + "penerima_nama = ?, nama_bank_tujuan = ?, mata_uang = ? WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            isiParameter(conn, ps, t);
            ps.setInt(13, t.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM transaksi WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private void isiParameter(Connection conn, PreparedStatement ps, Transaksi t) throws SQLException {
        ps.setString(1, t.getNoReferensi());
        setTanggalWaktu(conn, ps, t.getTanggalWaktu());
        ps.setString(3, t.getStatus());
        ps.setString(4, t.getJenisTransaksi());
        ps.setDouble(5, t.getNominal());
        ps.setString(6, t.getBerita());
        ps.setInt(7, t.getPengirim().getId());
        if (t.getPenerima() == null) {
            ps.setNull(8, java.sql.Types.INTEGER);
        } else {
            ps.setInt(8, t.getPenerima().getId());
        }
        ps.setString(9, t.getNoRekeningPenerima());
        ps.setString(10, t.getNamaPenerima());
        ps.setString(11, t.getNamaBankTujuan());
        ps.setString(12, t.getMataUang());
    }

    private void insert(Connection conn, Transaksi t) throws SQLException {
        String sql = "INSERT INTO transaksi (no_referensi, tanggal_waktu, status, jenis_transaksi, nominal, "
                + "berita, pengirim_id, penerima_id, penerima_no_rekening, penerima_nama, nama_bank_tujuan, mata_uang) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            isiParameter(conn, ps, t);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Transaksi tidak berhasil disimpan.");
                }
                t.setId(rs.getInt(1));
            }
        }
    }

    private void setTanggalWaktu(Connection conn, PreparedStatement ps, String value) throws SQLException {
        String sql = "SELECT data_type FROM information_schema.columns "
                + "WHERE table_schema = current_schema() AND table_name = 'transaksi' "
                + "AND column_name = 'tanggal_waktu'";
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            if (!rs.next()) {
                throw new SQLException("Kolom transaksi.tanggal_waktu tidak ditemukan.");
            }

            String dataType = rs.getString("data_type");
            if ("timestamp without time zone".equals(dataType)
                    || "timestamp with time zone".equals(dataType)) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM uuuu HH:mm:ss", Locale.ENGLISH);
                LocalDateTime dateTime = LocalDateTime.parse(value, formatter);
                ps.setTimestamp(2, Timestamp.valueOf(dateTime));
            } else if ("character varying".equals(dataType)
                    || "character".equals(dataType)
                    || "text".equals(dataType)) {
                ps.setString(2, value);
            } else {
                throw new SQLException("Tipe kolom transaksi.tanggal_waktu tidak didukung: " + dataType);
            }
        }
    }

    private void updateSaldo(Connection conn, int idRekening, BigDecimal saldo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE rekening SET saldo = ? WHERE id = ?")) {
            ps.setBigDecimal(1, saldo);
            ps.setInt(2, idRekening);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Saldo rekening tidak berhasil diperbarui.");
            }
        }
    }

}