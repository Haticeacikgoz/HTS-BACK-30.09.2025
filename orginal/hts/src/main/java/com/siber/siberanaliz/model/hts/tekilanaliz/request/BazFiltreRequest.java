package com.siber.siberanaliz.model.hts.tekilanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class BazFiltreRequest {

    private String tarih1;
    private String tarih2;
    private Integer temasSayisi;
    private Integer limit;
    private String table;
    private Long excelFileId;
    private String numara;
    private String bazKaynak;
    private List<String> bazList;


}
