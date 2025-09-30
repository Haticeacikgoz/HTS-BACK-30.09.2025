package com.siber.siberanaliz.controller.hts.ortakanaliz;

import com.siber.siberanaliz.service.hts.ortakanaliz.OrtakAnalizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hts")
public class OrtakAnalizController {

    private final OrtakAnalizService ortakAnalizService;

    public OrtakAnalizController(OrtakAnalizService ortakAnalizService) {
        this.ortakAnalizService = ortakAnalizService;
    }

    @GetMapping("/en-cok-konusanlar-bazlar")
    public ResponseEntity<Object> getTopCallers(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String numara
    ) {
        Object result = ortakAnalizService.getTopCallersBazs(table, excelFileId, bazKaynak, numara);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/gune-gore-en-cok-konusanlar-bazlar")
    public ResponseEntity<Object> getDateTopCallers(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String numara
    ) {
        Object result = ortakAnalizService.getDateTopCallersBazs(table, excelFileId, bazKaynak, numara);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/ortak-irtibat")
    public ResponseEntity<Object> getCommonPhone(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak
    ) {
        Object result = ortakAnalizService.getCommonPhone(table, excelFileId, bazKaynak);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/ortak-tc")
    public ResponseEntity<Object> getCommonIdentity(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak
    ) {
        Object result = ortakAnalizService.getCommonIdentity(table, excelFileId, bazKaynak);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/ortak-baz")
    public ResponseEntity<Object> getCommonBazs(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak
    ) {
        Object result = ortakAnalizService.getCommonBaz(table, excelFileId, bazKaynak);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/ortak-imei")
    public ResponseEntity<Object> getCommonImei(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak
    ) {
        Object result = ortakAnalizService.getCommonImei(table, excelFileId, bazKaynak);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/kendi-aralarinda-ortak")
    public ResponseEntity<Object> getCommonSubsPhone(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak
    ) {
        Object result = ortakAnalizService.getCommonSubsPhone(table, excelFileId, bazKaynak);
        return ResponseEntity.ok(result);
    }
}
