package com.siber.siberanaliz.controller.iban;


import com.siber.siberanaliz.model.iban.HesapHareketleriModel;
import com.siber.siberanaliz.model.iban.dto.*;
import com.siber.siberanaliz.service.iban.HesapHareketleriService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/iban")
@CrossOrigin(origins = "*")
public class HesapHareketleriController {

    @Autowired
    private HesapHareketleriService service;

    @GetMapping("/eslestirilmis-sheet-detay")
    public ResponseEntity<Page<HesapHareketleriModel>> getHesapHareketleri(
            @RequestParam("sicil") String sicil,
            @RequestParam("tableName") String tableName,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "sortField", defaultValue = "id") String sortField,
            @RequestParam(value = "sortOrder", defaultValue = "asc") String sortOrder,
            @RequestParam(value = "globalFilter", required = false) String globalSearch,
            @RequestParam(value = "columnFilters", required = false) String columnFiltersStr // Column search için dinamik filtreleme
    ) {
        // columnFiltersStr örneği: "karsiTaraf:cümen;sorgulananKisi:154"
        Map<String, String> columnFilters = new HashMap<>();
        if (columnFiltersStr != null && !columnFiltersStr.isEmpty()) {
            String[] filters = columnFiltersStr.split(";");
            for (String filter : filters) {
                String[] keyValue = filter.split(":");
                if (keyValue.length == 2) {
                    columnFilters.put(keyValue[0].trim(), keyValue[1].trim());
                }
            }
        }

        Sort sort = sortOrder.equalsIgnoreCase("asc") ? Sort.by(sortField).ascending() : Sort.by(sortField).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<HesapHareketleriModel> result = service.getFilteredHesapHareketleri(sicil, tableName, globalSearch, columnFilters, pageable);
        return ResponseEntity.ok(result);
    }


    @PostMapping("/sheet-eslestirme")
    public ResponseEntity<String> sheetPairedData(@RequestBody DataEslestirmeDTO SheetPairedData) {
        try {
            service.processMapping(SheetPairedData);
            return ResponseEntity.ok("Veriler başarıyla aktarıldı ve dinamik tablo silindi.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Veri aktarımı sırasında hata oluştu: " + e.getMessage());
        }
    }

    @GetMapping("/hesap-ozetileri")
    public ResponseEntity<HesapOzetiResponseDTO> getAccountSummary(
            @RequestParam("workspaceName") String workspaceName,
            @RequestParam("sicil") String sicil,
            @RequestParam("isleminYonu") String isleminYonu,
            @RequestParam("page") int page,
            @RequestParam("size") int size) {

        HesapOzetiResponseDTO response = service.getAccountSummary(workspaceName, sicil, isleminYonu, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/genis-hesap-ozeti")
    public ResponseEntity<GenisHesapOzetiResponseDTO> getLargeAccountSummary(
            @RequestParam("workspaceName") String workspaceName,
            @RequestParam("sicil") String sicil,
            @RequestParam("isleminYonu") String isleminYonu,
            @RequestParam("page") int page,
            @RequestParam("size") int size) {

        GenisHesapOzetiResponseDTO response = service.getLargeAccountSummary(workspaceName, sicil, isleminYonu, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/ozet-detay")
    public ResponseEntity<Object> getSummaryDetail(
            @RequestParam String sicil,
            @RequestParam String workspaceName,
            @RequestParam String sorgulananKisiTcknVkn,
            @RequestParam(required = false) String isleminYonu,
            @RequestParam(required = false) String karsiTarafTcknVkn,
            @RequestParam(required = false) String sorgulananKisiIban,
            @RequestParam(required = false) String karsiTarafIban
    ) {
        try {
            Object result = service.getSummaryDetail(
                    sicil,
                    workspaceName,
                    sorgulananKisiTcknVkn,
                    isleminYonu,
                    karsiTarafTcknVkn,
                    sorgulananKisiIban,
                    karsiTarafIban
            );

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Hata oluştu: " + e.getMessage());
        }
    }


}
