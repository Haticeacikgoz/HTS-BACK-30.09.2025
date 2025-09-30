package com.siber.siberanaliz.model.verideposu.iban;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "kullanici_excel_listesi", schema = "baz")
public class KullaniciExcelListesiModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sicil")
    private String sicil;
    @Column(name = "table_name")
    private String tableName;
    @Column(name = "upload_time")
    private LocalDateTime uploadTime;
    @Column(name = "workspace_name")
    private String workspaceName;
    @Column(name = "file_name")
    private String fileName;
    @Column(name = "status")
    private Boolean status;

}
