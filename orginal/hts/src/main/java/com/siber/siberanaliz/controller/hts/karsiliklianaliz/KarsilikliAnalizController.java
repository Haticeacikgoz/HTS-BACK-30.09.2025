package com.siber.siberanaliz.controller.hts.karsiliklianaliz;

import com.siber.siberanaliz.model.hts.karsiliklianaliz.KarsilikliTemasModel;
import com.siber.siberanaliz.model.hts.karsiliklianaliz.request.KarsilikliTemasRequest;
import com.siber.siberanaliz.service.hts.karsiliklianaliz.KarsilikliAnalizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/hts")
public class KarsilikliAnalizController {

    private final KarsilikliAnalizService karsilikliAnalizService;

    public KarsilikliAnalizController(KarsilikliAnalizService karsilikliAnalizService) {
        this.karsilikliAnalizService = karsilikliAnalizService;
    }

    @GetMapping("/karsi-numara")
    public ResponseEntity<List<String>> getKarsiNumara(
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        List<String> karsiNumaralar = karsilikliAnalizService.getKarsiNumara(excelFileId, numara, bazKaynak);
        return ResponseEntity.ok(karsiNumaralar);
    }

    @PostMapping("/karsilikli-temas")
    public ResponseEntity<List<KarsilikliTemasModel>> getKarsilikliTemas(@RequestBody KarsilikliTemasRequest request) {
        return ResponseEntity.ok(karsilikliAnalizService.getKarsilikliTemas(request));
    }

    @GetMapping("/karsilikli-temas-tipler")
    public ResponseEntity<List<String>> getKarsilikliTemasTipler(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        List<String> tips = karsilikliAnalizService.getKarsilikliTemasTipler(table, excelFileId, numara, bazKaynak);
        return ResponseEntity.ok(tips);
    }

    @PostMapping("/karsilikli-temas-harita")
    public ResponseEntity<String> getKarsilikliTemasHarita(@RequestBody KarsilikliTemasRequest request) {
        return ResponseEntity.ok(karsilikliAnalizService.getKarsilikliTemasHarita(request));
    }

    @PostMapping("/ortak-karsilikli-temas")
    public ResponseEntity<List<KarsilikliTemasModel>> getOrtakKarsilikliTemas(@RequestBody KarsilikliTemasRequest request) {
        return ResponseEntity.ok(karsilikliAnalizService.getOrtakKarsilikliTemas(request));
    }

    @GetMapping("/ortak-karsilikli-temas-tipler")
    public ResponseEntity<List<String>> getOrtakKarsilikliTemasTipler(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        List<String> tips = karsilikliAnalizService.getOrtakKarsilikliTemasTipler(table, excelFileId, numara, bazKaynak);
        return ResponseEntity.ok(tips);
    }

    @PostMapping("/ortak-karsilikli-temas-harita")
    public ResponseEntity<String> getOrtakKarsilikliTemasHarita(@RequestBody KarsilikliTemasRequest request) {
        return ResponseEntity.ok(karsilikliAnalizService.getOrtakKarsilikliTemasHarita(request));
    }

}
