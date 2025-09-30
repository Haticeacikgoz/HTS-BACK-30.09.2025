package com.siber.siberanaliz.controller.hts.topluanaliz;

import com.siber.siberanaliz.model.hts.topluanaliz.*;
import com.siber.siberanaliz.model.hts.topluanaliz.request.*;
import com.siber.siberanaliz.service.hts.topluanaliz.TopluAnalizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hts")
public class TopluAnalizController {

    private final TopluAnalizService topluAnalizService;

    public TopluAnalizController(TopluAnalizService topluAnalizService) {
        this.topluAnalizService = topluAnalizService;
    }

    @GetMapping("/toplu-aralarinda-ortaklik")
    public List<KendiAralarindaModel> getTopluAralarindaOrtaklik(
            @RequestParam("table") String table,
            @RequestParam("excelFileId") Long excelFileId) {
        return topluAnalizService.getTopluAralarindaOrtaklik(table, excelFileId);
    }

    @PostMapping("/toplu-aralarinda-ortaklik-detay")
    public ResponseEntity<List<KendiAralarindaDetayModel>> getTopluAralarindaOrtaklikDetay(@RequestBody KendiAralarindaDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluAralarindaOrtaklikDetay(request));
    }

    @PostMapping("/toplu-aralarinda-ortaklik-graph")
    public ResponseEntity<List<KendiAralarindaGraphModel>> getTopluAralarindaOrtaklikGraph(@RequestBody KendiAralarindaDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluAralarindaOrtaklikGraph(request));
    }

    @PostMapping("/toplu-aralarinda-ortaklik-harita")
    public ResponseEntity<String> getTopluAralarindaOrtaklikHarita(@RequestBody KendiAralarindaDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluAralarindaOrtaklikHarita(request));
    }

    @GetMapping("/toplu-aralarinda-ortak-baz")
    public List<KendiAralarindaOrtakBazModel> getTopluAralarindaOrtakBaz(
            @RequestParam("table") String table,
            @RequestParam("excelFileId") Long excelFileId) {
        return topluAnalizService.getTopluAralarindaOrtakBaz(table, excelFileId);
    }

    @GetMapping("/toplu-aralarinda-ortak-baz-detay")
    public List<KendiAralarindaOrtakBazDetayModel> getTopluAralarindaOrtakBazDetay(
            @RequestParam("table") String table,
            @RequestParam("excelFileId") Long excelFileId,
            @RequestParam("tarih") String tarih) {
        return topluAnalizService.getTopluAralarindaOrtakBazDetay(table, excelFileId, tarih);
    }

    @GetMapping("/toplu-aralarinda-ortak-baz-harita")
    public ResponseEntity<String> getTopluAralarindaOrtakBazHarita(
            @RequestParam("table") String table,
            @RequestParam("excelFileId") Long excelFileId,
            @RequestParam("tarih") String tarih) {
        return ResponseEntity.ok(topluAnalizService.getTopluAralarindaOrtakBazHarita(table, excelFileId, tarih));
    }

    @GetMapping("/toplu-aralarinda-ortak-imei")
    public List<KendiAralarindaOrtakImeiModel> getTopluAralarindaOrtakImei(
            @RequestParam("table") String table,
            @RequestParam("excelFileId") Long excelFileId) {
        return topluAnalizService.getTopluAralarindaOrtakImei(table, excelFileId);
    }

    @PostMapping("/toplu-aralarinda-ortak-imei-detay")
    public ResponseEntity<List<KendiAralarindaDetayModel>> getTopluAralarindaOrtakImeiDetay(@RequestBody KendiAralarindaOrtakImeiDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluAralarindaOrtakImeiDetay(request));
    }

    @PostMapping("/toplu-aralarinda-ortak-imei-graph")
    public ResponseEntity<List<KendiAralarindaOrtakImeiGraphModel>> getTopluAralarindaOrtakImeiGraph(@RequestBody KendiAralarindaOrtakImeiDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluAralarindaOrtakImeiGraph(request));
    }

    @GetMapping("/toplu-karsi-taraf-ortak-irtibat")
    public List<KarsiTarafOrtakIrtibatModel> getTopluKarsiTarafOrtakIrtibat(
            @RequestParam("table") String table,
            @RequestParam("excelFileId") Long excelFileId) {
        return topluAnalizService.getTopluKarsiTarafOrtakIrtibat(table, excelFileId);
    }

    @PostMapping("/toplu-karsi-taraf-ortak-irtibat-detay")
    public ResponseEntity<List<KendiAralarindaDetayModel>> getTopluKarsiTarafOrtakIrtibatDetay(@RequestBody KarsiTarafOrtakIrtibatDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakIrtibatDetay(request));
    }

    @PostMapping("/toplu-karsi-taraf-ortak-irtibat-graph")
    public ResponseEntity<List<KarsiTarafOrtakIrtibatGraphModel>> getTopluKarsiTarafOrtakIrtibatGraph(@RequestBody KarsiTarafOrtakIrtibatDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakIrtibatGraph(request));
    }

    @PostMapping("/toplu-karsi-taraf-ortak-irtibat-harita")
    public ResponseEntity<String> getTopluKarsiTarafOrtakIrtibatHarita(@RequestBody KarsiTarafOrtakIrtibatDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakIrtibatHarita(request));
    }

    @GetMapping("/toplu-karsi-taraf-ortak-tc")
    public List<KarsiTarafOrtakTcModel> getTopluKarsiTarafOrtakTc(
            @RequestParam("table") String table,
            @RequestParam("excelFileId") Long excelFileId) {
        return topluAnalizService.getTopluKarsiTarafOrtakTc(table, excelFileId);
    }

    @PostMapping("/toplu-karsi-taraf-ortak-tc-detay")
    public ResponseEntity<List<KendiAralarindaDetayModel>> getTopluKarsiTarafOrtakTcDetay(@RequestBody KarsiTarafOrtakTcDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakTcDetay(request));
    }

    @PostMapping("/toplu-karsi-taraf-ortak-tc-graph")
    public ResponseEntity<List<KarsiTarafOrtakTcGraphModel>> getTopluKarsiTarafOrtakTcGraph(@RequestBody KarsiTarafOrtakTcDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakTcGraph(request));
    }

    @PostMapping("/toplu-karsi-taraf-ortak-tc-harita")
    public ResponseEntity<String> getTopluKarsiTarafOrtakTcHarita(@RequestBody KarsiTarafOrtakTcDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakTcHarita(request));
    }


    @GetMapping("/toplu-karsi-taraf-ortak-imei")
    public List<KarsiTarafOrtakImeiModel> getTopluKarsiTarafOrtakImei(
            @RequestParam("table") String table,
            @RequestParam("excelFileId") Long excelFileId) {
        return topluAnalizService.getTopluKarsiTarafOrtakImei(table, excelFileId);
    }

    @PostMapping("/toplu-karsi-taraf-ortak-imei-detay")
    public ResponseEntity<List<KendiAralarindaDetayModel>> getTopluKarsiTarafOrtakImeiDetay(@RequestBody KarsiTarafOrtakImeiDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakImeiDetay(request));
    }

    @PostMapping("/toplu-karsi-taraf-ortak-imei-graph")
    public ResponseEntity<List<KarsiTarafOrtakImeiGraphModel>> getTopluKarsiTarafOrtakImeiGraph(@RequestBody KarsiTarafOrtakImeiDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakImeiGraph(request));
    }

    @PostMapping("/toplu-karsi-taraf-ortak-imei-harita")
    public ResponseEntity<String> getTopluKarsiTarafOrtakImeiHarita(@RequestBody KarsiTarafOrtakImeiDetayRequest request) {
        return ResponseEntity.ok(topluAnalizService.getTopluKarsiTarafOrtakImeiHarita(request));
    }


}
