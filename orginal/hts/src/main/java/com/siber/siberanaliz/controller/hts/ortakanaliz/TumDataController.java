package com.siber.siberanaliz.controller.hts.ortakanaliz;

import com.siber.siberanaliz.service.hts.ortakanaliz.TumDataService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hts")
public class TumDataController {

    private final TumDataService tumDataService;

    public TumDataController(TumDataService tumDataService) {
        this.tumDataService = tumDataService;
    }

    @GetMapping("/tum-data")
    public ResponseEntity<Page<?>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Long excelFileId,
            @RequestParam String table,
            @RequestParam(required = false) String bazKaynak) {
        Page<?> result = tumDataService.getAll(page, size, sort, excelFileId, table, bazKaynak);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/global-filtre")
    public ResponseEntity<Page<?>> getAllWithGlobalFilter(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam String globalFilter,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Long excelFileId,
            @RequestParam String table,
            @RequestParam(required = false) String bazKaynak) {
        Page<?> result = tumDataService.getAllWithGlobalFilter(page, size, globalFilter, sort, excelFileId, table, bazKaynak);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/kolon-filtre")
    public ResponseEntity<Page<?>> getAllWithColumnFilter(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam String column,  // Kolon adı
            @RequestParam String filters,  // Aranacak değer
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Long excelFileId,
            @RequestParam String table,
            @RequestParam(required = false) String bazKaynak) {
        Page<?> result = tumDataService.getAllWithColumnFilter(page, size, column, filters, sort, excelFileId, table, bazKaynak);
        return ResponseEntity.ok(result);
    }
}
