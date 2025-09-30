package com.siber.siberanaliz.model.hts.tekilanaliz;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BazTemasDetayModel {
    private String numara;
    private String digerNumara;
    private String tip;
    private String tarih;
    private String sure;
    private String isimSoyisim;
    private String tcKimlikNo;
    private String imei;
    private String kaynakIp;
    private String gondermeBoyutu;
    private String indirmeBoyutu;
    private String baz;
    private String bazId;
    private String durum;
    private String kaynak;

}