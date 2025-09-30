package com.siber.siberanaliz.model.verideposu.hts;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "wap", schema = "baz")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InternetBaglantiWAPModel extends BaseModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sira_no")
    private String siraNo;
    @Column(name = "numara")
    private String numara;
    @Column(name = "tip")
    private String tip;
    @Column(name = "tarih")
    private String tarih;
    @Column(name = "sure")
    private String sure;
    @Column(name = "imei")
    private String imei;
    @Column(name = "kaynak_ip")
    private String kaynakIp;
    @Column(name = "hedef_ip")
    private String hedefIp;
    @Column(name = "erisilen_sayfa")
    private String erisilenSayfa;
    @Column(name = "gonderme_boyutu")
    private String gondermeBoyutu;
    @Column(name = "indirme_boyutu")
    private String indirmeBoyutu;
    @Column(name = "baz")
    private String baz;
    @Column(name = "enlem")
    private String enlem;
    @Column(name = "boylam")
    private String boylam;
    @Column(name = "baz_id")
    private String bazId;

}
