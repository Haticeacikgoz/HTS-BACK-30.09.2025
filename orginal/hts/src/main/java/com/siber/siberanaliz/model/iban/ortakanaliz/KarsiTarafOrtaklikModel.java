package com.siber.siberanaliz.model.iban.ortakanaliz;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KarsiTarafOrtaklikModel {
    private String ortakTcknVkn;
    private double toplamTutar;
    private String karsiTaraf;
    private int toplamIslemSayisi;
    private String sorgulananKisiTcknVkn;
}
