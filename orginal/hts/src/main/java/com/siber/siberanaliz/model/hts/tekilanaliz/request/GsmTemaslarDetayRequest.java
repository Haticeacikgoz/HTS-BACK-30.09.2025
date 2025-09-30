package com.siber.siberanaliz.model.hts.tekilanaliz.request;

import lombok.Data;

@Data
public class GsmTemaslarDetayRequest {

    private String table;
    private Long excelFileId;
    private String numara;
    private String bazKaynak;
    private String tcKimlikNo;
    private String isimSoyisim;

}
