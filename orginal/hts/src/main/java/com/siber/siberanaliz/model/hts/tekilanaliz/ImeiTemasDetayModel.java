package com.siber.siberanaliz.model.hts.tekilanaliz;

import lombok.Data;

@Data
public class ImeiTemasDetayModel {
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



    public static ImeiTemasDetayModel fromGsm(Object[] row) {
        ImeiTemasDetayModel m = new ImeiTemasDetayModel();
        m.setNumara(toStr(row[2]));
        m.setTip(toStr(row[3]));
        m.setDigerNumara(toStr(row[4]));
        m.setTarih(toStr(row[5]));
        m.setSure(toStr(row[6]));
        m.setIsimSoyisim(toStr(row[7]));
        m.setTcKimlikNo(toStr(row[8]));
        m.setImei(toStr(row[9]));
        m.setBaz(toStr(row[10]));
        m.setBazId(toStr(row[15]));
        m.setDurum(toStr(row[16]));
        m.setKaynakIp("");
        m.setGondermeBoyutu("");
        m.setIndirmeBoyutu("");
        return m;
    }


    public static ImeiTemasDetayModel fromGprs(Object[] row) {
        ImeiTemasDetayModel m = new ImeiTemasDetayModel();
        m.setNumara(toStr(row[2]));
        m.setDigerNumara("");
        m.setTip(toStr(row[3]));
        m.setTarih(toStr(row[4]));
        m.setSure(toStr(row[5]));
        m.setIsimSoyisim("");
        m.setTcKimlikNo("");
        m.setImei(toStr(row[6]));
        m.setKaynakIp(toStr(row[7]));
        m.setGondermeBoyutu(toStr(row[8]));
        m.setBaz(toStr(row[9]));
        m.setIndirmeBoyutu(toStr(row[11]));
        m.setBazId(toStr(row[15]));
        m.setDurum("");
        return m;
    }


    private static String toStr(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }
}