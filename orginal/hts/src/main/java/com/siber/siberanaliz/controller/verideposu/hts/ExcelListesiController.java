package com.siber.siberanaliz.controller.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.ExcelListesiModel;
import com.siber.siberanaliz.service.verideposu.hts.ExcelListesiService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/hts")
public class ExcelListesiController {

    private final ExcelListesiService excelListesiService;

    public ExcelListesiController(ExcelListesiService excelListesiService) {
        this.excelListesiService = excelListesiService;
    }

    @GetMapping("/excel-listesi")
    public ResponseEntity<List<ExcelListesiModel>> getExcelListesi(@RequestParam("sicil") String sicil) {
        List<ExcelListesiModel> result = excelListesiService.getAllExcelListesi(sicil);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/excel-calisma-sil")
    public ResponseEntity<String> getExcelDelete(@RequestParam("excelFileId") Long excelFileId) {
        excelListesiService.getExcelDelete(excelFileId);
        return ResponseEntity.ok("Excel Başarıyla silindi.");
    }

    @GetMapping("/tek-excel-sil")
    public ResponseEntity<String> getExcelDeleteName(@RequestParam("excelName") String excelName, @RequestParam("excelFileId") Long excelFileId) {
        try {
            excelListesiService.getExcelDeleteName(excelName, excelFileId);
            return ResponseEntity.ok("Excel Başarıyla silindi.");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

}
