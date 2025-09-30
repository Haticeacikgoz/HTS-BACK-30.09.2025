package com.siber.siberanaliz.model.verideposu.hts;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "abonebilgileri", schema = "baz")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AboneBilgileriModel extends BaseModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sira_no")
    private String siraNo;
    @Column(name = "numara")
    private String numara;
    @Column(name = "durum")
    private String durum;
    @Column(name = "ad")
    private String ad;
    @Column(name = "soyad")
    private String soyad;
    @Column(name = "adres")
    private String adres;
    @Column(name = "dogum_tarihi")
    private String dogumTarihi;
    @Column(name = "dogum_yeri")
    private String dogumYeri;
    @Column(name = "ilce")
    private String ilce;
    @Column(name = "il")
    private String il;
    @Column(name = "tc_kimlik_no")
    private String tcKimlikNo;
    @Column(name = "anne_adi")
    private String anneAdi;
    @Column(name = "baba_adi")
    private String babaAdi;
    @Column(name = "abone_sorgu_araligi")
    private String aboneSorguAraligi;
    @Column(name = "abone_baslangic")
    private String aboneBaslangic;
    @Column(name = "abone_bitis")
    private String aboneBitis;
    @Column(name = "operator")
    private String operator;

}

