package com.siber.siberanaliz.model.hts.tekilanaliz;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TcBazliTemasModel {
    private String tcKimlikNo;
    private String digerNumara;
    private LocalDateTime ilkTemasTarihi;
    private LocalDateTime sonTemasTarihi;
    private Long temasSayisi;
}
