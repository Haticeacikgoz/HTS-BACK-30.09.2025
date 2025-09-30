package com.siber.siberanaliz.controller.hts.ortakanaliz;


import com.siber.siberanaliz.model.verideposu.hts.AboneBilgileriModel;
import com.siber.siberanaliz.service.hts.ortakanaliz.AboneBilgileriService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hts")
public class AboneBilgilerController {

    private final AboneBilgileriService aboneBilgileriService;

    public AboneBilgilerController(AboneBilgileriService aboneBilgileriService) {
        this.aboneBilgileriService = aboneBilgileriService;
    }

    @GetMapping("/abone-bilgileri")
    public List<AboneBilgileriModel> getAboneBilgileri(
            @RequestParam("excelFileId") Long excelFileId,
            @RequestParam("numara") String numara,
            @RequestParam("bazKaynak") String bazKaynak) {
        return aboneBilgileriService.getAboneBilgileri(excelFileId, numara, bazKaynak);
    }

    @GetMapping("/ad-soyad")
    public String getDistinctAdSoyad(
            @RequestParam Long excelFileId,
            @RequestParam String bazKaynak,
            @RequestParam String numara) {
        String result = aboneBilgileriService.getDistinctAdSoyad(excelFileId, bazKaynak, numara);
        return result != null ? result : "Kayıt bulunamadı";
    }

    @GetMapping("/hedef-liste")
    public List<Map<String, String>> getHedefListe(@RequestParam String bazKaynak, @RequestParam Long excelFileId) {
        return aboneBilgileriService.getHedefListe(bazKaynak, excelFileId);
    }

    @GetMapping("/hedef-numara-listesi")
    public ResponseEntity<List<Map<String, String>>> getHedefNumaraListesi(
            @RequestParam Long excelFileId) {
        return  ResponseEntity.ok(aboneBilgileriService.getHedefNumaraListesi(excelFileId));

    }

}
