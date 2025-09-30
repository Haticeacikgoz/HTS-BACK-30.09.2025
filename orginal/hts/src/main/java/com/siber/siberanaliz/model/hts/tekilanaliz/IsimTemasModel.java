package com.siber.siberanaliz.model.hts.tekilanaliz;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class IsimTemasModel {
    private String isimSoyisim;
    private String digerNumara;
    private LocalDateTime ilkTemasTarihi;
    private LocalDateTime sonTemasTarihi;
    private Long temasSayisi;
}
