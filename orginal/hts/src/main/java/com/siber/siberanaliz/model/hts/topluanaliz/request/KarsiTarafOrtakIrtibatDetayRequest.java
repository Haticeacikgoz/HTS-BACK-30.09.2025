package com.siber.siberanaliz.model.hts.topluanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class KarsiTarafOrtakIrtibatDetayRequest {
    private Long excelFileId;
    private String table;
    private String ortakNumara;
    private List<String> hedefNumaralar;
}
