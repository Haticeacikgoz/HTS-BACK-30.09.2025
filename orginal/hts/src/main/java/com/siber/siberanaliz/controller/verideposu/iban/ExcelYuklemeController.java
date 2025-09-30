package com.siber.siberanaliz.controller.verideposu.iban;


import com.siber.siberanaliz.service.verideposu.iban.ExcelYuklemeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController("ibanExcelYuklemeController")
@RequestMapping("/api/iban")
public class ExcelYuklemeController {

    private final ExcelYuklemeService excelYuklemeService;

    public ExcelYuklemeController(ExcelYuklemeService excelYuklemeService) {
        this.excelYuklemeService = excelYuklemeService;
    }

    @PostMapping("/excel-yukleme")
    public ResponseEntity<?> uploadExcelFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("sicil") String sicil,
            @RequestParam("workspace_name") String workspaceName,
            @RequestParam("sheet_name_list") List<String> sheetNameList
    ) {
        try {
            Map<String, String> result = excelYuklemeService.uploadExcelFile(file, sicil, workspaceName, sheetNameList);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Excel dosyası işlenirken hata oluştu: " + e.getMessage());
        }
    }
}
