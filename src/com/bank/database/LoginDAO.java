package com.bank.database;

import java.sql.SQLException;

import com.bank.model.Customer;

/** DAO untuk proses autentikasi Login yang diimplementasikan oleh Customer. */
public class LoginDAO {
    private final CustomerDAO customerDAO = new CustomerDAO();

    /** Mengembalikan Customer jika kredensial benar, atau null jika gagal. */
    public Customer signIn(String username, String password) throws SQLException {
        return customerDAO.login(username, password);
    }

    /** Membuat akun baru dengan penyimpanan password yang ditangani CustomerDAO. */
    public void signUp(Customer customer) throws SQLException {
        if (customer == null) throw new IllegalArgumentException("Customer tidak boleh null.");
        customerDAO.insert(customer);
    }
}
