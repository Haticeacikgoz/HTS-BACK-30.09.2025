package com.siber.siberanaliz.model.hts.tekilanaliz.request;

import lombok.Data;

@Data
public class ImeiTemasDetayRequest {

    private String table;
    private Long excelFileId;
    private String numara;
    private String bazKaynak;
    private String imei;

}
