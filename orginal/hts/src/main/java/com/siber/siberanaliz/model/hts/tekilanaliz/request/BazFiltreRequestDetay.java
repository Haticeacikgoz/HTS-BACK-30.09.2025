package com.siber.siberanaliz.model.hts.tekilanaliz.request;

import lombok.Data;

@Data
public class BazFiltreRequestDetay {

    private String tarih1;
    private String tarih2;
    private String bazId;
    private String table;
    private Long excelFileId;
    private String numara;
    private String bazKaynak;
    private String kaynak;

}