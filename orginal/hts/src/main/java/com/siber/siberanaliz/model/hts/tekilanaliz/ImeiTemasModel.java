package com.siber.siberanaliz.model.hts.tekilanaliz;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ImeiTemasModel {
    private String imei;
    private Long temasSayisi;
    private LocalDateTime ilkTemasTarihi;
    private LocalDateTime sonTemasTarihi;
    private String il;
}

