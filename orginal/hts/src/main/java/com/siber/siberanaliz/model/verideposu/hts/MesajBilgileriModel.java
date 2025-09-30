package com.siber.siberanaliz.model.verideposu.hts;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "mesajbilgileri", schema = "baz")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MesajBilgileriModel extends BaseModel {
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
    @Column(name = "isim_soyisim")
    private String isimSoyisim;
    @Column(name = "tc_kimlik_no")
    private String tcKimlikNo;
    @Column(name = "mesaj_boyutu")
    private String mesajBoyutu;
    @Column(name = "mesaj_icerik_tipi")
    private String mesajIcerikTipi;

}
