package com.siber.siberanaliz.model.hts.topluanaliz.request;

import lombok.Data;

import java.util.List;

@Data
public class KarsiTarafOrtakImeiDetayRequest {
    private Long excelFileId;
    private String table;
    private String ortakImei;
    private List<String> hedefNumara;
}

