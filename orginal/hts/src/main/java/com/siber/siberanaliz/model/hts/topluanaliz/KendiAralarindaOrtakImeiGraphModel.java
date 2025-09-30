package com.siber.siberanaliz.model.hts.topluanaliz;

import lombok.Data;

@Data
public class KendiAralarindaOrtakImeiGraphModel {
    private String hedefImei;
    private String digerHedefNumara;
    private String tip;
    private int toplamGorusmeSayisi;
}
