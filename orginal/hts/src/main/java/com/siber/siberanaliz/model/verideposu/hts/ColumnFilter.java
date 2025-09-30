package com.siber.siberanaliz.model.verideposu.hts;

import lombok.Data;

@Data
public class ColumnFilter {
    private String column;  // Filtrelenecek kolonun adı
    private String value;   // Aranacak değer

}

