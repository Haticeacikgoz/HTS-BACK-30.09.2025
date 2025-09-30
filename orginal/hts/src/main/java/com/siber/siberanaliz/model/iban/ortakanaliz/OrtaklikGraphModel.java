package com.siber.siberanaliz.model.iban.ortakanaliz;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrtaklikGraphModel {
    private String gonderen;
    private String alici;
    private String isleminYonu;
    private int islemSayisi;
    private double toplamTutar;
}
