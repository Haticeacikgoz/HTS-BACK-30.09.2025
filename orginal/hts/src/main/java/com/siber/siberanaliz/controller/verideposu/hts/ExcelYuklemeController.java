package com.siber.siberanaliz.controller.verideposu.hts;

import com.siber.siberanaliz.service.verideposu.hts.ExcelYuklemeDenemeService;
import com.siber.siberanaliz.service.verideposu.hts.ExcelYuklemeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController("htsExcelYuklemeController")
@RequestMapping("/api/hts")
public class ExcelYuklemeController {

    private final ExcelYuklemeService excelYuklemeService;
    private final ExcelYuklemeDenemeService excelYuklemeDenemeService;

    public ExcelYuklemeController(ExcelYuklemeService excelYuklemeService, ExcelYuklemeDenemeService excelYuklemeDenemeService) {
        this.excelYuklemeService = excelYuklemeService;
        this.excelYuklemeDenemeService = excelYuklemeDenemeService;
    }

    // Excel dosyasını yükleyip veritabanına kaydeder
    @PostMapping("/excel-yukleme")
    public ResponseEntity<String> uploadExcel(
            @RequestParam(value = "baz", required = false) List<MultipartFile> baz,
            @RequestParam(value = "karsiBaz", required = false) List<MultipartFile> karsiBaz,
            @RequestParam("fileName") String fileName,
            @RequestParam("excelFileId") Long excelFileId,
            @RequestParam("sicil") String sicil,
            @RequestParam("role") String role) {

        try {
            // Servis aracılığıyla dosyayı işleyin
            excelYuklemeService.processExcelFiles(baz, karsiBaz, fileName, excelFileId, sicil, role);

            return new ResponseEntity<>("Servis başarıyla kaydedildi.", HttpStatus.OK);

        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>("Servis kaydedilemedi. Hata: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/excel-yuklemeli")
    public ResponseEntity<Void> upload(
            @RequestParam List<MultipartFile> baz,
            @RequestParam List<MultipartFile> karsiBaz,
            @RequestParam String fileName,
            @RequestParam(required = false) Long excelFileId,
            @RequestParam String sicil,
            @RequestParam String role
    ) throws Exception {
        excelYuklemeDenemeService.processAndPersist(baz, karsiBaz, fileName, excelFileId, sicil, role);
        return ResponseEntity.ok().build();
    }

}
