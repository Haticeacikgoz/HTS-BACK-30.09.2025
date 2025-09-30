package com.siber.siberanaliz.controller.iban;

import com.siber.siberanaliz.model.iban.dto.EslestirilmemisDataDTO;
import com.siber.siberanaliz.model.iban.dto.TableDeleteRequestDTO;
import com.siber.siberanaliz.model.verideposu.iban.KullaniciExcelListesiModel;
import com.siber.siberanaliz.service.iban.KullaniciExcelListesiService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/iban")
public class KullaniciExcelListesiController {

    private final KullaniciExcelListesiService service;

    public KullaniciExcelListesiController(KullaniciExcelListesiService service) {
        this.service = service;
    }

    @GetMapping("/calisma-adi")
    public ResponseEntity<List<String>> getWorkspacesNameBySicil(@RequestParam("sicil") String sicil) {
        List<String> workspaces = service.getWorkspacesNameBySicil(sicil);
        return ResponseEntity.ok(workspaces);
    }

    @GetMapping("/eslestirilmis-calisma-adi")
    public ResponseEntity<List<String>> getActiveWorkspacesNameBySicil(@RequestParam("sicil") String sicil) {
        List<String> workspaces = service.getActiveWorkspacesNameBySicil(sicil);
        return ResponseEntity.ok(workspaces);
    }

    @GetMapping("/tc-listesi")
    public ResponseEntity<List<String>> getTCList(
            @RequestParam("workspaceName") String workspaceName,
            @RequestParam("sicil") String sicil) {
        List<String> ibans = service.getTCList(workspaceName, sicil);
        return ResponseEntity.ok(ibans);
    }

    @GetMapping("/calisma-listesi")
    public ResponseEntity<List<KullaniciExcelListesiModel>> getWorkspacesListBySicil(@RequestParam("sicil") String sicil) {
        List<KullaniciExcelListesiModel> excelList = service.getWorkspacesListBySicil(sicil);
        return ResponseEntity.ok(excelList);
    }

    @GetMapping("/eslestirilmemis-sheet-sil")
    public ResponseEntity<String> unpairedSheetDeleteBySicilAndTableName(@RequestParam("sicil") String sicil,
                                                                         @RequestParam("table_name") String tableName) {
        try {
            String result = service.deleteUnpairedSheet(sicil, tableName);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Tablo silinirken hata oluştu: " + e.getMessage());
        }
    }

    @GetMapping("/eslestirilmis-sheet-sil")
    public ResponseEntity<String> pairedSheetDeleteBySicilAndTableName(@RequestParam("sicil") String sicil,
                                                                       @RequestParam("table_name") String tableName) {
        try {
            String result = service.deletePairedSheet(sicil, tableName);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Tablo silinirken hata oluştu: " + e.getMessage());
        }
    }

    @PostMapping("/toplu-sheet-sil")
    public ResponseEntity<String> deleteBatchTables(@RequestParam("sicil") String sicil,
                                                    @RequestBody List<TableDeleteRequestDTO> tables) {
        try {
            service.deleteBatchTables(sicil, tables);
            return ResponseEntity.ok("Toplu silme işlemi başarıyla tamamlandı");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Toplu silme işleminde hata oluştu: " + e.getMessage());
        }
    }

    @GetMapping("/eslestirilmemis-sheet-detay")
    public ResponseEntity<List<EslestirilmemisDataDTO>> getUnpairedSheetPreview(@RequestParam("sicil") String sicil,
                                                                                @RequestParam("table_name") String tableName) {
        List<EslestirilmemisDataDTO> previews = new ArrayList<>();
        previews.add(service.getUnpairedSheetPreview(sicil, tableName));
        return ResponseEntity.ok(previews);
    }

}
