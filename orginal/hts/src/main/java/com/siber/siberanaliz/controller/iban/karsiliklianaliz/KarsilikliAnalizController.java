package com.siber.siberanaliz.controller.iban.karsiliklianaliz;

import com.siber.siberanaliz.model.iban.karsiliklianaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.karsiliklianaliz.request.IslemAciklamaAramaRequest;
import com.siber.siberanaliz.model.iban.tekilanaliz.AramaSonucuModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiDetayModel;
import com.siber.siberanaliz.service.iban.karsiliklianaliz.KarsilikliAnalizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController("IbanKarsilikliAnalizController")
@RequestMapping("/api/iban")
public class KarsilikliAnalizController {

    private final KarsilikliAnalizService karsilikliAnalizService;

    public KarsilikliAnalizController(KarsilikliAnalizService karsilikliAnalizService) {
        this.karsilikliAnalizService = karsilikliAnalizService;
    }

    @GetMapping("/karsi-tc")
    public ResponseEntity<List<String>> getKarsiTC(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String sorgulananKisiTcknVkn) {
        List<String> tips = karsilikliAnalizService.getKarsiTC(sicil, workspaceName, sorgulananKisiTcknVkn);
        return ResponseEntity.ok(tips);
    }

    @GetMapping("/karsilikli-icmal")
    public ResponseEntity<List<Map<String, Object>>> getKarsilikliIcmal(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String sorgulananKisiTcknVkn,
            @RequestParam String karsiTarafTcknVkn) {
        return ResponseEntity.ok(karsilikliAnalizService.getKarsilikliIcmal(sicil, workspaceName, sorgulananKisiTcknVkn, karsiTarafTcknVkn));
    }

    @GetMapping("/karsilikli-islemin-yonu")
    public ResponseEntity<List<String>> getKarsilikliIsleminYonu(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String sorgulananKisiTcknVkn,
            @RequestParam String karsiTarafTcknVkn) {
        List<String> tips = karsilikliAnalizService.getKarsilikliIsleminYonu(sicil, workspaceName, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
        return ResponseEntity.ok(tips);
    }

    @GetMapping("/karsilikli-islemin-turu")
    public ResponseEntity<List<String>> getKarsilikliIsleminTuru(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String sorgulananKisiTcknVkn,
            @RequestParam String karsiTarafTcknVkn) {
        List<String> tips = karsilikliAnalizService.getKarsilikliIsleminTuru(sicil, workspaceName, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
        return ResponseEntity.ok(tips);
    }


    @PostMapping("/karsilikli-hesap-ozeti")
    public ResponseEntity<List<HesapOzetiDetayModel>> getKarsilikliHesapOzeti(@RequestBody HesapOzetiRequest request) {
        List<HesapOzetiDetayModel> hesapOzeti = karsilikliAnalizService.getKarsilikliHesapOzeti(request);
        return ResponseEntity.ok(hesapOzeti);
    }


    @PostMapping("/karsilikli-islem-aciklama-arama")
    public ResponseEntity<List<AramaSonucuModel>> getKarsilikliIslemAciklamaArama(@RequestBody IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
        return ResponseEntity.ok(karsilikliAnalizService.getKarsilikliIslemAciklamaArama(islemAciklamaAramaRequest));
    }


}
