package com.siber.siberanaliz.model.hts.topluanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class KarsiTarafOrtakTcDetayRequest {
    private Long excelFileId;
    private String table;
    private String ortakTcler;
    private List<String> hedefNumaralar;
}
