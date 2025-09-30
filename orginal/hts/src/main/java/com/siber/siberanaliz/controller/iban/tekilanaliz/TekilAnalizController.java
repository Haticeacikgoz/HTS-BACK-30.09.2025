package com.siber.siberanaliz.controller.iban.tekilanaliz;

import com.siber.siberanaliz.model.iban.tekilanaliz.AramaSonucuModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiDetayModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.tekilanaliz.request.IslemAciklamaAramaRequest;
import com.siber.siberanaliz.service.iban.tekilanaliz.TekilAnalizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController("IbanTekilAnalizController")
@RequestMapping("/api/iban")
public class TekilAnalizController {

    private final TekilAnalizService tekilAnalizService;

    public TekilAnalizController(TekilAnalizService tekilAnalizService) {
        this.tekilAnalizService = tekilAnalizService;
    }

    @GetMapping("icmal")
    public ResponseEntity<List<Map<String, Object>>> getIcmal(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String sorgulananKisiTcknVkn) {
        return ResponseEntity.ok(tekilAnalizService.getIcmal(sicil, workspaceName, sorgulananKisiTcknVkn));
    }

    @GetMapping("/islemin-yonu")
    public ResponseEntity<List<String>> getIsleminYonu(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String sorgulananKisiTcknVkn) {
        List<String> tips = tekilAnalizService.getIsleminYonu(sicil, workspaceName, sorgulananKisiTcknVkn);
        return ResponseEntity.ok(tips);
    }

    @GetMapping("/islemin-turu")
    public ResponseEntity<List<String>> getIsleminTuru(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String sorgulananKisiTcknVkn) {
        List<String> tips = tekilAnalizService.getIsleminTuru(sicil, workspaceName, sorgulananKisiTcknVkn);
        return ResponseEntity.ok(tips);
    }


    @PostMapping("/hesap-ozeti")
    public ResponseEntity<List<HesapOzetiModel>> getHesapOzeti(@RequestBody HesapOzetiRequest request) {
        List<HesapOzetiModel> hesapOzeti = tekilAnalizService.getHesapOzeti(request);
        return ResponseEntity.ok(hesapOzeti);
    }

    @PostMapping("/hesap-ozeti-detay")
    public ResponseEntity<List<HesapOzetiDetayModel>> getHesapOzetiDetay(@RequestBody HesapOzetiRequest request) {
        List<HesapOzetiDetayModel> hesapOzeti = tekilAnalizService.getHesapOzetiDetay(request);
        return ResponseEntity.ok(hesapOzeti);
    }


    @PostMapping("/islem-aciklama-arama")
    public ResponseEntity<List<AramaSonucuModel>> getIslemAciklamaArama(@RequestBody IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
        return ResponseEntity.ok(tekilAnalizService.getIslemAciklamaArama(islemAciklamaAramaRequest));
    }


}
