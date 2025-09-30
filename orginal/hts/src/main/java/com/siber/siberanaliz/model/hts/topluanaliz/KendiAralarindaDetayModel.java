package com.siber.siberanaliz.model.hts.topluanaliz;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KendiAralarindaDetayModel {
    private LocalDateTime bazTarih;
    private String bazNumara;
    private String bazSure;
    private String bazTip;
    private String baz;
    private String bazDurum;
    private String bazIsim;

    private LocalDateTime karsibazTarih;
    private String karsibazNumara;
    private String karsibazSure;
    private String karsibazTip;
    private String karsibaz;
    private String karsibazIsim;
    private String karsibazDurum;
}
