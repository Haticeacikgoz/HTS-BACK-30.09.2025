package com.siber.siberanaliz.model.iban.dto;


public class TableDeleteRequestDTO {
    private String tableName;
    private boolean status; // true = paired, false = unpaired

    // Getter & Setter
    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public boolean isStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
    }
}
