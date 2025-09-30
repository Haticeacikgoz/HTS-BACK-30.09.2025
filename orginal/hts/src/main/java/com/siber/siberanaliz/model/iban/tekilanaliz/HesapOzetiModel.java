package com.siber.siberanaliz.model.iban.tekilanaliz;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class HesapOzetiModel {

    private String sicil;
    private String workspaceName;
    private String sorgulananKisiTcknVkn;
    private String sorgulananKisi;
    private String karsiTarafTcknVkn;
    private String karsiTaraf;
    private String isleminYonu;
    private LocalDateTime ilkIslemTarihi;
    private LocalDateTime sonIslemTarihi;
    private int toplamTransferSayisi;
    private double toplamTransferTutari;

}
