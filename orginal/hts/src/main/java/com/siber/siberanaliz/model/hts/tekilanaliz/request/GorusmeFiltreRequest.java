package com.siber.siberanaliz.model.hts.tekilanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class GorusmeFiltreRequest {
    private String tarih1;
    private String tarih2;
    private String saat1;
    private String saat2;
    private List<String> numaraList;
    private List<String> tip;
    private Integer temasSayisi;
    private Integer limit;
    private String table;
    private Long excelFileId;
    private String numara;
    private String bazKaynak;
}
