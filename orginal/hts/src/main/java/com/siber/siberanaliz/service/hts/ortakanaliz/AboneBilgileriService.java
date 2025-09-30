package com.siber.siberanaliz.service.hts.ortakanaliz;

import com.siber.siberanaliz.model.verideposu.hts.AboneBilgileriModel;
import com.siber.siberanaliz.repository.verideposu.hts.AboneBilgileriRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AboneBilgileriService {

    private final AboneBilgileriRepository aboneBilgileriRepository;

    public AboneBilgileriService(AboneBilgileriRepository aboneBilgileriRepository) {
        this.aboneBilgileriRepository = aboneBilgileriRepository;
    }

    public List<AboneBilgileriModel> getAboneBilgileri(Long excelFileId, String numara, String bazKaynak) {
        return aboneBilgileriRepository.findByExcelFileIdAndNumaraAndBazKaynak(excelFileId, numara, bazKaynak);
    }

    public String getDistinctAdSoyad(Long excelFileId, String bazKaynak, String numara) {
        return aboneBilgileriRepository.findDistinctAdSoyad(excelFileId, bazKaynak, numara);
    }

    public List<Map<String, String>> getHedefListe(String bazKaynak, Long excelFileId) {
        List<Object[]> results = aboneBilgileriRepository.findDistinctByBazKaynakAndExcelFileId(bazKaynak, excelFileId);

        List<Map<String, String>> response = new ArrayList<>();
        for (Object[] result : results) {
            Map<String, String> map = new HashMap<>();
            map.put("numara", result[0] != null ? result[0].toString() : null);
            map.put("ad", result[1] != null ? result[1].toString() : null);
            map.put("soyad", result[2] != null ? result[2].toString() : null);
            response.add(map);
        }
        return response;
    }

    public List<Map<String, String>> getHedefNumaraListesi(Long excelFileId) {
        List<Object[]> results = aboneBilgileriRepository.findDistinctHedefNumaraListesi(excelFileId);

        return results.stream().map(objects -> {
            Map<String, String> map = new HashMap<>();
            map.put("numara", (String) objects[0]);
            map.put("ad", (String) objects[1]);
            map.put("soyad", (String) objects[2]);
            return map;

        }).toList();
    }

}
