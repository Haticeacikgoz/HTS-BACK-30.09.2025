package com.siber.siberanaliz.model.verideposu.hts;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Data;

@MappedSuperclass
@Data
public abstract class BaseModel {
    @Column(name = "excel_file_id")
    private Long excelFileId;
    @Column(name = "baz_kaynak")
    private String bazKaynak;
    @Column(name = "excel_name")
    private String excelName;
}
