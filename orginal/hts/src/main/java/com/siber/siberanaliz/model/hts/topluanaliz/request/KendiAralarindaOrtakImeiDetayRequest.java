package com.siber.siberanaliz.model.hts.topluanaliz.request;

import lombok.Data;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Data
public class KendiAralarindaOrtakImeiDetayRequest {
    private Long excelFileId;
    private String table;
    private String hedefImei;
    private List<String> digerHedefNumaralar;

}
