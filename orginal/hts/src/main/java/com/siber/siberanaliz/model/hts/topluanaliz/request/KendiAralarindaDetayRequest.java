package com.siber.siberanaliz.model.hts.topluanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class KendiAralarindaDetayRequest {
    private Long excelFileId;
    private String table;
    private String hedefNumara;
    private List<String> digerHedefNumaralar;
}
