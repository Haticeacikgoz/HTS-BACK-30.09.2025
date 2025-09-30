package com.siber.siberanaliz.model.hts.topluanaliz;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KendiAralarindaOrtakBazDetayModel {
    private String numara;
    private String tip;
    private String digerNumara;
    private String tarih;
    private String sure;
    private String isimSoyisim;
    private String tcKimlikNo;
    private String imei;
    private String baz;
    private String durum;

}
