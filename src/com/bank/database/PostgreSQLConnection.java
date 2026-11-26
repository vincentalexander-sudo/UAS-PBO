package com.bank.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class PostgreSQLConnection {
   private static final String URL = "jdbc:postgresql://localhost:5432/bank_db";
   private static final String USER = "bankapp";
   private static final String PASSWORD = "PasswordBaru123";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
