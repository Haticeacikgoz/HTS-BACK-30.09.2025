package com.siber.siberanaliz.model.iban.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GenisHesapGirisCikisDTO {
    private String sicil;
    private String workspaceName;
    private String sorgulananKisiTcknVkn;
    private String sorgulananKisiIban;
    private String karsiTarafTcknVkn;
    private String karsiTarafIban;
    private String isleminYonu;
    private LocalDateTime ilkIslemTarihi;
    private LocalDateTime sonIslemTarihi;
    private int toplamTransferSayisi;
    private double toplamTransferTutari;

}
