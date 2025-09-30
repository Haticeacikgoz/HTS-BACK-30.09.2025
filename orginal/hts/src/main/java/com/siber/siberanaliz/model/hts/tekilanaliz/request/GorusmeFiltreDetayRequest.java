package com.siber.siberanaliz.model.hts.tekilanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class GorusmeFiltreDetayRequest {
    private Long excelFileId;
    private String bazKaynak;
    private String numara;
    private String digerNumara;
    private String table;
    private String tarih1;
    private String tarih2;
    private String saat1;
    private String saat2;
    private List<String> tip;
}
