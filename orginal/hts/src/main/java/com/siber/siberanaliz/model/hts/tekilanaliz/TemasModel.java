package com.siber.siberanaliz.model.hts.tekilanaliz;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TemasModel {
    private String isimSoyisim;
    private String numara;
    private Long temasSayisi;
    private String tcKimlikNo;
    private LocalDateTime ilkTemasTarihi;
    private LocalDateTime sonTemasTarihi;
    private String tipler;
}
