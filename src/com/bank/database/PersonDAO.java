package com.bank.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.bank.model.Customer;
import com.bank.model.Person;

/** DAO untuk akses data Person. Customer merupakan turunan Person pada model saat ini. */
public class PersonDAO {
    public List<Person> getAll() throws SQLException {
        List<Person> hasil = new ArrayList<>();
        String sql = "SELECT id, kode, nama, no_hp, alamat FROM person ORDER BY id";
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(mapRow(rs));
            }
        }
        return hasil;
    }

    public Person getById(int id) throws SQLException {
        String sql = "SELECT id, kode, nama, no_hp, alamat FROM person WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public void insert(Person person) throws SQLException {
        String sql = "INSERT INTO person (kode, nama, no_hp, alamat) VALUES (?, ?, ?, ?) RETURNING id";
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            isiParameter(ps, person);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    person.setId(rs.getInt(1));
                }
            }
        }
    }

    public boolean update(Person person) throws SQLException {
        String sql = "UPDATE person SET kode = ?, nama = ?, no_hp = ?, alamat = ? WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            isiParameter(ps, person);
            ps.setInt(5, person.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM person WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Person mapRow(ResultSet rs) throws SQLException {
        Customer person = new Customer(rs.getString("kode"), rs.getString("nama"),
                rs.getString("no_hp"), rs.getString("alamat"), null, null);
        person.setId(rs.getInt("id"));
        return person;
    }

    private void isiParameter(PreparedStatement ps, Person person) throws SQLException {
        if (person == null) {
            throw new IllegalArgumentException("Person tidak boleh null.");
        }
        ps.setString(1, person.getKode());
        ps.setString(2, person.getNama());
        ps.setString(3, person.getNoHP());
        ps.setString(4, person.getAlamat());
    }
}
