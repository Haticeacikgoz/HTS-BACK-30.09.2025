package com.siber.siberanaliz.model.iban;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "hesap_hareketleri", schema = "baz")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class HesapHareketleriModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sicil")
    private String sicil;
    @Column(name = "workspace_name")
    private String workspaceName;
    @Column(name = "file_name")
    private String fileName;

    @Column(name = "table_name")
    private String tableName;
    @Column(name = "sorgulanan_kisi_tckn_vkn")
    private String sorgulananKisiTcknVkn;
    @Column(name = "sorgulanan_kisi")
    private String sorgulananKisi;
    @Column(name = "karsi_taraf_tckn_vkn")
    private String karsiTarafTcknVkn;
    @Column(name = "karsi_taraf")
    private String karsiTaraf;
    @Column(name = "islemin_yonu")
    private String isleminYonu;
    @Column(name = "islem_tarihi")
    private String islemTarihi;
    @Column(name = "islem_tutari_tl")
    private String islemTutariTl;
    @Column(name = "sorgulanan_kisi_iban")
    private String sorgulananKisiIban;
    @Column(name = "sorgulanan_kisi_hesap_no")
    private String sorgulananKisiHesapNo;
    @Column(name = "karsi_taraf_iban")
    private String karsiTarafIban;
    @Column(name = "karsi_taraf_hesap_no")
    private String karsiTarafHesapNo;

}

