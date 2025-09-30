package com.siber.siberanaliz.model.verideposu.hts;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "sthgorusme", schema = "baz")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class STHGorusmeModel extends BaseModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sira_no")
    private String siraNo;
    @Column(name = "numara")
    private String numara;
    @Column(name = "tip")
    private String tip;
    @Column(name = "diger_numara")
    private String digerNumara;
    @Column(name = "tarih")
    private String tarih;
    @Column(name = "sure")
    private String sure;
    @Column(name = "operator")
    private String operator;
    @Column(name = "isim_soyisim")
    private String isimSoyisim;
    @Column(name = "tc_kimlik_no")
    private String tcKimlikNo;
    @Column(name = "data_tip")
    private String dataTip;
    @Column(name = "durum")
    private String durum;
    @Column(name = "pin_no")
    private String pinNo;
    @Column(name = "basl_gateway")
    private String baslGateway;
    @Column(name = "sonl_gateway")
    private String sonlGateway;
    @Column(name = "basl_santral")
    private String baslSantral;
    @Column(name = "sonl_santral")
    private String sonlSantral;

}
