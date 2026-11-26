package com.bank.controller;

import javafx.fxml.FXML;

// Menu "Kelola Rekening": satu menu berisi dua tab (RekeningBank dan VirtualAccount),
// masing-masing punya FXML, controller, dan DAO sendiri.
public class RekeningMenuController {
    // Nama field = fx:id pada <fx:include> + "Controller"
    @FXML
    private RekeningTableController rekeningSemuaController;
    @FXML
    private RekeningBankTableController rekeningBankController;
    @FXML
    private VirtualAccountTableController virtualAccountController;

    // Dipanggil setelah transfer agar saldo di kedua tab ikut diperbarui.
    public void refresh() {
        rekeningSemuaController.refresh();
        rekeningBankController.refresh();
        virtualAccountController.refresh();
    }
}
