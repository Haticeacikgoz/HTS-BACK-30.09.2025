package com.siber.siberanaliz.model.verideposu.hts;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Entity
@Table(name = "excellistesi", schema = "baz")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExcelListesiModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @Column(name = "file_name")
    private String fileName;
    @Column(name = "uploaded_by")
    private String uploadedBy;
    @Column(name = "upload_date")
    private Date uploadDate;
    @Column(name = "role")
    private String role;
    @Column(name = "excel_names")
    private List<String> excelNames;
}
