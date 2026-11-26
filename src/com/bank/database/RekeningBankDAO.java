package com.bank.database;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.bank.model.Rekening;
import com.bank.model.RekeningBank;

// DAO khusus RekeningBank (child dari Rekening, joined table rekening + rekening_bank).
public class RekeningBankDAO {
    private final RekeningDAO rekeningDAO = new RekeningDAO();

    public List<RekeningBank> getAll() throws SQLException {
        List<RekeningBank> hasil = new ArrayList<>();
        for (Rekening r : rekeningDAO.getByJenis(RekeningDAO.JENIS_BANK)) {
            hasil.add((RekeningBank) r);
        }
        return hasil;
    }

    public void insert(RekeningBank rekening) throws SQLException {
        rekeningDAO.insert(rekening);
    }

    public boolean update(RekeningBank rekening) throws SQLException {
        return rekeningDAO.update(rekening);
    }

    public boolean delete(int id) throws SQLException {
        return rekeningDAO.delete(id);
    }
}
