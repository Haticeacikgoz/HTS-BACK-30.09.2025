package com.siber.siberanaliz.controller.iban.ortakanaliz;

import com.siber.siberanaliz.model.iban.dto.HesapOzetiResponseTotalDTO;
import com.siber.siberanaliz.model.iban.ortakanaliz.AralarindaOrtaklikModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.KarsiTarafOrtaklikModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.OrtaklikGraphModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.ortakanaliz.request.IslemAciklamaAramaRequest;
import com.siber.siberanaliz.model.iban.tekilanaliz.AramaSonucuModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiDetayModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiModel;
import com.siber.siberanaliz.service.iban.ortakanaliz.OrtakAnalizExcelService;
import com.siber.siberanaliz.service.iban.ortakanaliz.OrtakAnalizService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController("IbanOrtakAnalizController")
@RequestMapping("/api/iban")
public class OrtakAnalizController {

    private final OrtakAnalizService ortakAnalizService;
    private final OrtakAnalizExcelService ortakAnalizExcelService;

    public OrtakAnalizController(OrtakAnalizService ortakAnalizService, OrtakAnalizExcelService ortakAnalizExcelService) {
        this.ortakAnalizService = ortakAnalizService;
        this.ortakAnalizExcelService = ortakAnalizExcelService;
    }


    @GetMapping("toplu-icmal")
    public ResponseEntity<List<Map<String, Object>>> getOrtakIcmal(
            @RequestParam String sicil,
            @RequestParam String workspaceName) {
        return ResponseEntity.ok(ortakAnalizService.getOrtakIcmal(sicil, workspaceName));
    }

    @GetMapping("/toplu-islemin-yonu")
    public ResponseEntity<List<String>> getOrtakIsleminYonu(
            @RequestParam String sicil,
            @RequestParam String workspaceName) {
        List<String> tips = ortakAnalizService.getOrtakIsleminYonu(sicil, workspaceName);
        return ResponseEntity.ok(tips);
    }

    @GetMapping("/toplu-islemin-turu")
    public ResponseEntity<List<String>> getOrtakIsleminTuru(
            @RequestParam String sicil,
            @RequestParam String workspaceName) {
        List<String> tips = ortakAnalizService.getOrtakIsleminTuru(sicil, workspaceName);
        return ResponseEntity.ok(tips);
    }

    @PostMapping("/toplu-hesap-ozeti")
    public ResponseEntity<Void> getOrtakHesapOzeti(@RequestBody HesapOzetiRequest request, HttpServletResponse response) {
        try {
            ortakAnalizExcelService.getOrtakHesapOzetiExcel(request, response);
            return ResponseEntity.ok().build();
        } catch (IOException e) {
            response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/toplu-hesap-ozeti-detay")
    public ResponseEntity<List<HesapOzetiDetayModel>> getOrtakHesapOzetiDetay(@RequestBody HesapOzetiRequest request) {
        List<HesapOzetiDetayModel> hesapOzeti = ortakAnalizService.getOrtakHesapOzetiDetay(request);
        return ResponseEntity.ok(hesapOzeti);
    }


    @PostMapping("/toplu-islem-aciklama-arama")
    public ResponseEntity<List<AramaSonucuModel>> getOrtakIslemAciklamaArama(@RequestBody IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
        return ResponseEntity.ok(ortakAnalizService.getOrtakIslemAciklamaArama(islemAciklamaAramaRequest));
    }

    @GetMapping("/toplu-aralarinda-ortaklik")
    public List<AralarindaOrtaklikModel> getAralarindaOrtaklik(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String isleminYonu) {
        return ortakAnalizService.getAralarindaOrtaklik(sicil, workspaceName, isleminYonu);
    }

    @GetMapping("/toplu-aralarinda-ortaklik-detay")
    public ResponseEntity<List<HesapOzetiDetayModel>> getTopluAralarindaOrtaklikDetay(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String isleminYonu,
            @RequestParam String sorgulananKisiTcknVkn,
            @RequestParam List<String> karsiTarafTcknVkn) {
        List<HesapOzetiDetayModel> hesapOzeti = ortakAnalizService.getTopluAralarindaOrtaklikDetay(sicil, workspaceName, isleminYonu, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
        return ResponseEntity.ok(hesapOzeti);
    }

    @GetMapping("/toplu-aralarinda-ortaklik-graph")
    public ResponseEntity<List<OrtaklikGraphModel>> getTopluAralarindaOrtaklikGraph(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String isleminYonu,
            @RequestParam String sorgulananKisiTcknVkn,
            @RequestParam List<String> karsiTarafTcknVkn) {
        List<OrtaklikGraphModel> graph = ortakAnalizService.getTopluAralarindaOrtaklikGraph(sicil, workspaceName, isleminYonu, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
        return ResponseEntity.ok(graph);
    }

    @GetMapping("/toplu-karsi-taraf-ortaklik")
    public List<KarsiTarafOrtaklikModel> getKarsiTarafOrtaklik(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String isleminYonu) {
        return ortakAnalizService.getKarsiTarafOrtaklik(sicil, workspaceName, isleminYonu);
    }

    @GetMapping("/toplu-karsi-taraf-ortaklik-detay")
    public ResponseEntity<List<HesapOzetiDetayModel>> getTopluKarsiTarafOrtaklikDetay(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String isleminYonu,
            @RequestParam List<String> sorgulananKisiTcknVkn,
            @RequestParam String karsiTarafTcknVkn) {
        List<HesapOzetiDetayModel> hesapOzeti = ortakAnalizService.getTopluKarsiTarafOrtaklikDetay(sicil, workspaceName, isleminYonu, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
        return ResponseEntity.ok(hesapOzeti);
    }

    @GetMapping("/toplu-karsi-taraf-ortaklik-graph")
    public ResponseEntity<List<OrtaklikGraphModel>> getTopluKarsiTarafOrtaklikGraph(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String isleminYonu,
            @RequestParam List<String> sorgulananKisiTcknVkn,
            @RequestParam String karsiTarafTcknVkn) {
        List<OrtaklikGraphModel> graph = ortakAnalizService.getTopluKarsiTarafOrtaklikGraph(sicil, workspaceName, isleminYonu, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
        return ResponseEntity.ok(graph);
    }


}

