package com.siber.siberanaliz.model.iban.dto;

import lombok.Data;

import java.util.Map;

@Data
public class DataEslestirmeDTO {
    private String dynamicTableName;
    private Map<String, String> mapping;
}
