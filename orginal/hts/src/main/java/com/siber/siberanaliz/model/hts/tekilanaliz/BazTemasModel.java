package com.siber.siberanaliz.model.hts.tekilanaliz;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class BazTemasModel {
    private String baz;
    private String bazId;
    private Long temasSayisi;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String kaynak;

    private LocalDateTime ilkTemasTarihi;
    private LocalDateTime sonTemasTarihi;
    private String geom; // GeoJSON formatında dönecek
}
