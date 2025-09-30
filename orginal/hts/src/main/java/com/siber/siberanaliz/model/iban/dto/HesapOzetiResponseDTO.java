package com.siber.siberanaliz.model.iban.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class HesapOzetiResponseDTO {
    private Long totalData;
    private List<HesapGirisCikisDTO> content;
}
