package com.siber.siberanaliz.controller.hts.ortakanaliz;

import com.siber.siberanaliz.service.hts.ortakanaliz.OrtakAnalizDetayService;
import com.siber.siberanaliz.service.hts.ortakanaliz.OrtakAnalizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/hts")
public class OrtakAnalizDetayController {

    private final OrtakAnalizDetayService ortakAnalizDetayService;

    public OrtakAnalizDetayController(OrtakAnalizDetayService ortakAnalizDetayService) {
        this.ortakAnalizDetayService = ortakAnalizDetayService;
    }


    @GetMapping("/en-cok-konusanlar-bazlar-detay")
    public ResponseEntity<List<?>> getTopCallersBazs(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String numara,
            @RequestParam String digerNumara
    ) {
        List<?> result = ortakAnalizDetayService.getTopCallersBazs(table, excelFileId, bazKaynak, numara, digerNumara);
        return ResponseEntity.ok(result);
    }


    @GetMapping("/en-cok-konusanlar-bazlar-geojson-detay")
    public String getTopCallersBazsGeoJson(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String numara,
            @RequestParam String digerNumara) {
        return ortakAnalizDetayService.getTopCallersBazsGeoJson(table, excelFileId, bazKaynak, numara, digerNumara);
    }

    @GetMapping("/gune-gore-en-cok-konusanlar-bazlar-geojson-detay")
    public String getDateTopCallersBazsGeoJson(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String numara,
            @RequestParam String digerNumara,
            @RequestParam String tarih) {
        return ortakAnalizDetayService.getTopDateCallersBazsGeoJson(table, excelFileId, bazKaynak, numara, digerNumara, tarih);
    }

    @GetMapping("/gune-gore-en-cok-konusanlar-bazlar-detay")
    public ResponseEntity<List<?>> getDateTopCallersBazs(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String numara,
            @RequestParam String digerNumara,
            @RequestParam String tarih
    ) {
        List<?> result = ortakAnalizDetayService.getTopDateCallersBazs(table, excelFileId, bazKaynak, numara, digerNumara, tarih);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/kendi-aralarinda-ortak-detay")
    public ResponseEntity<List<?>> getCommonSubsPhone(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String numara,
            @RequestParam String gorustuguNumaralar
    ) {
        List<?> result = ortakAnalizDetayService.getCommonSubsPhone(table, excelFileId, bazKaynak, numara, gorustuguNumaralar);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/ortak-irtibat-detay")
    public ResponseEntity<List<?>> getCommonPhone(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String ortakNumara,
            @RequestParam String gorusulenNumaralar
    ) {
        List<?> result = ortakAnalizDetayService.getCommonPhone(table, excelFileId, bazKaynak, ortakNumara, gorusulenNumaralar);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/ortak-tc-detay")
    public ResponseEntity<List<?>> getCommonIdentity(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String ortakTc,
            @RequestParam String numaralar
    ) {
        List<?> result = ortakAnalizDetayService.getCommonIdentity(table, excelFileId, bazKaynak, ortakTc, numaralar);
        return ResponseEntity.ok(result);
    }


    @GetMapping("/ortak-baz-detay")
    public ResponseEntity<List<?>> getCommonBazs(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String ortakBazlar,
            @RequestParam String numaralar
    ) {
        List<?> result = ortakAnalizDetayService.getCommonBaz(table, excelFileId, bazKaynak, ortakBazlar, numaralar);
        return ResponseEntity.ok(result);
    }


    @GetMapping("/ortak-imei-detay")
    public ResponseEntity<List<?>> getCommonImei(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String ortak_imei,
            @RequestParam String numaralar
    ) {
        List<?> result = ortakAnalizDetayService.getCommonImei(table, excelFileId, bazKaynak, ortak_imei, numaralar);
        return ResponseEntity.ok(result);
    }
}
