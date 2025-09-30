package com.siber.siberanaliz.controller.hts.tekilanaliz;

import com.siber.siberanaliz.model.hts.tekilanaliz.*;
import com.siber.siberanaliz.model.hts.tekilanaliz.request.*;
import com.siber.siberanaliz.service.hts.tekilanaliz.TekilAnalizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hts")
public class TekilAnalizController {

    private final TekilAnalizService tekilAnalizService;

    public TekilAnalizController(TekilAnalizService tekilAnalizService) {
        this.tekilAnalizService = tekilAnalizService;
    }

    @PostMapping("/top-temaslar")
    public List<TemasModel> getTopTemaslar(@RequestBody GorusmeFiltreRequest request) {
        return tekilAnalizService.getTopTemaslar(request);
    }

    @GetMapping("/temasli-iller")
    public ResponseEntity<List<Map<String, String>>> getTemasliIller(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        List<Map<String, String>> iller = tekilAnalizService.getTemasliIller(table, excelFileId, numara, bazKaynak);
        return ResponseEntity.ok(iller);
    }

    @GetMapping("/top-temaslar-numaralar")
    public ResponseEntity<List<Map<String, String>>> getTopTemaslarNumaralar(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        List<Map<String, String>> numaralar = tekilAnalizService.getTopTemaslarNumaralar(table, excelFileId, numara, bazKaynak);
        return ResponseEntity.ok(numaralar);
    }

    @GetMapping("/top-temaslar-tipler")
    public ResponseEntity<List<String>> getTopTemaslarTipler(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        List<String> tips = tekilAnalizService.getTopTemaslarTipler(table, excelFileId, numara, bazKaynak);
        return ResponseEntity.ok(tips);
    }

    @PostMapping("/top-temaslar-detay")
    public ResponseEntity<List<TemasModelDetay>> getTopTemaslarDetay(@RequestBody GorusmeFiltreDetayRequest request) {
        return ResponseEntity.ok(tekilAnalizService.getTopTemaslarDetay(request));
    }

    @PostMapping("/top-temaslar-harita")
    public ResponseEntity<String> getTopTemaslarHarita(@RequestBody GorusmeFiltreDetayRequest request) {
        return ResponseEntity.ok(tekilAnalizService.getTopTemaslarHarita(request));
    }

    @PostMapping("/top-baz-temaslar")
    public List<BazTemasModel> getTopBazTemaslar(@RequestBody BazFiltreRequest request) {
        return tekilAnalizService.getTopBazTemaslar(request);
    }

    @GetMapping("/top-baz-temaslar-bazlar")
    public ResponseEntity<List<Map<String, String>>> getTopBazTemaslarBazlar(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        List<Map<String, String>> bazs = tekilAnalizService.getTopBazTemaslarBazlar(table, excelFileId, numara, bazKaynak);
        return ResponseEntity.ok(bazs);
    }

    @PostMapping("/top-baz-temaslar-detay")
    public List<BazTemasDetayModel> getTopBazTemaslarDetay(@RequestBody BazFiltreRequestDetay request) {
        return tekilAnalizService.getTopBazTemaslarDetay(request);
    }

    @GetMapping("/top-imei-temaslar")
    public List<ImeiTemasModel> getTopImeiTemaslar(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        return tekilAnalizService.getTopImeiTemaslar(table, excelFileId, numara, bazKaynak);
    }

    @PostMapping("/top-imei-temaslar-detay")
    public List<ImeiTemasDetayModel> getTopImeiTemaslar(@RequestBody ImeiTemasDetayRequest request) {
        return tekilAnalizService.getTopImeiTemaslarDetay(request);
    }


    @GetMapping("/tc-temaslar")
    public List<TcBazliTemasModel> getTcTemaslar(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak) {
        return tekilAnalizService.getTcBazliTemaslar(table, excelFileId, numara, bazKaynak);
    }

    @PostMapping("/tc-temaslar-detay")
    public List<IsimTemasDetayModel> getTcTemaslarDetay(@RequestBody GsmTemaslarDetayRequest request) {
        return tekilAnalizService.getTcBazliTemaslarDetay(request);
    }

    @GetMapping("/isim-temaslar")
    public List<IsimTemasModel> getIsimBazliTemaslar(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak
    ) {
        return tekilAnalizService.getIsimBazliTemaslar(table, excelFileId, numara, bazKaynak);
    }


    @PostMapping("/isim-temaslar-detay")
    public List<IsimTemasDetayModel> getIsimBazliTemaslarDetay(@RequestBody GsmTemaslarDetayRequest request) {
        return tekilAnalizService.getIsimBazliTemaslarDetay(request);
    }

    @GetMapping("/soyad-temaslar")
    public List<IsimTemasModel> getTemaslarBySoyad(
            @RequestParam String table,
            @RequestParam Long excelFileId,
            @RequestParam String numara,
            @RequestParam String bazKaynak
    ) {
        return tekilAnalizService.getTemaslarBySoyad(table, excelFileId, numara, bazKaynak);
    }

    @PostMapping("/soyad-temaslar-detay")
    public List<IsimTemasDetayModel> getTemaslarBySoyadDetay(@RequestBody GsmTemaslarDetayRequest request) {
        return tekilAnalizService.getTemaslarBySoyadDetay(request);
    }
}
