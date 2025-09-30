package com.siber.siberanaliz.model.iban.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GenisHesapOzetiResponseDTO {
    private Long totalData;
    private List<GenisHesapGirisCikisDTO> content;
}
