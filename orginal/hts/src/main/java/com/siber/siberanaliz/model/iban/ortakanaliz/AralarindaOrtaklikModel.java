package com.siber.siberanaliz.model.iban.ortakanaliz;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AralarindaOrtaklikModel {
    private String sorgulananKisiTcknVkn;
    private String digerTcknVkn;
    private int islemSayisi;
    private double toplamTutar;
}
