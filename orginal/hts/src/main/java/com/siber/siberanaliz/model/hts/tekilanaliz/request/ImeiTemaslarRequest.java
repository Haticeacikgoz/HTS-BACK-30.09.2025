package com.siber.siberanaliz.model.hts.tekilanaliz.request;

import lombok.Data;

@Data
public class ImeiTemaslarRequest {

    private String tarih1;
    private String tarih2;
    private Integer temasSayisi;
    private Integer limit;
    private String tableName;
    private Long excelFileId;
    private String numara;
    private String bazKaynak;

}