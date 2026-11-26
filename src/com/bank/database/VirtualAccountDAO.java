package com.bank.database;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.bank.model.Rekening;
import com.bank.model.VirtualAccount;

// DAO khusus VirtualAccount (child dari Rekening, joined table rekening + virtual_account).
public class VirtualAccountDAO {
    private final RekeningDAO rekeningDAO = new RekeningDAO();

    public List<VirtualAccount> getAll() throws SQLException {
        List<VirtualAccount> hasil = new ArrayList<>();
        for (Rekening r : rekeningDAO.getByJenis(RekeningDAO.JENIS_VA)) {
            hasil.add((VirtualAccount) r);
        }
        return hasil;
    }

    public void insert(VirtualAccount va) throws SQLException {
        rekeningDAO.insert(va);
    }

    public boolean update(VirtualAccount va) throws SQLException {
        return rekeningDAO.update(va);
    }

    public boolean delete(int id) throws SQLException {
        return rekeningDAO.delete(id);
    }
}
