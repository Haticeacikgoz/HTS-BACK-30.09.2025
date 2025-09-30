package com.siber.siberanaliz.model.iban.tekilanaliz;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class AramaSonucuModel {

    private String sicil;
    private String eslesenKelime;
    private String workspaceName;
    private String sorgulananKisiTcknVkn;
    private String sorgulananKisi;
    private String karsiTarafTcknVkn;
    private String karsiTaraf;
    private String isleminYonu;
    private String islemTarihi;
    private String islemTutariTl;
    private String sorgulananKisiIban;
    private String sorgulananKisiHesapNo;
    private String karsiTarafIban;
    private String karsiTarafHesapNo;
    private String islemTuru;
    private String islemAciklamasi;

}


