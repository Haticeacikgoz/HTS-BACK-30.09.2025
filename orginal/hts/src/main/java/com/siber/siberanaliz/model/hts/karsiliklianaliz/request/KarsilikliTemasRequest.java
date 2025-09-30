package com.siber.siberanaliz.model.hts.karsiliklianaliz.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

@Data
public class KarsilikliTemasRequest {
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

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer mesafeMetre;
}
