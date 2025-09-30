package com.siber.siberanaliz.service.hts.karsiliklianaliz;

import com.siber.siberanaliz.model.hts.karsiliklianaliz.KarsilikliTemasModel;
import com.siber.siberanaliz.model.hts.karsiliklianaliz.request.KarsilikliTemasRequest;
import com.siber.siberanaliz.repository.hts.karsiliklianaliz.KarsilikliAnalizRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KarsilikliAnalizService {

    private final KarsilikliAnalizRepository karsilikliAnalizRepository;

    public KarsilikliAnalizService(KarsilikliAnalizRepository karsilikliAnalizRepository) {
        this.karsilikliAnalizRepository = karsilikliAnalizRepository;
    }

    public List<String> getKarsiNumara(Long excelFileId, String numara, String bazKaynak) {
        return karsilikliAnalizRepository.getKarsiNumara(excelFileId, numara, bazKaynak);
    }

    public List<KarsilikliTemasModel> getKarsilikliTemas(KarsilikliTemasRequest request) {
        return karsilikliAnalizRepository.getKarsilikliTemas(request);
    }

    public List<String> getKarsilikliTemasTipler(String table, Long excelFileId, String numara, String bazKaynak) {
        return karsilikliAnalizRepository.getKarsilikliTemasTipler(table, excelFileId, numara, bazKaynak);
    }

    public String getKarsilikliTemasHarita(KarsilikliTemasRequest request) {
        return karsilikliAnalizRepository.getKarsilikliTemasHarita(request);
    }

    public List<KarsilikliTemasModel> getOrtakKarsilikliTemas(KarsilikliTemasRequest request) {
        return karsilikliAnalizRepository.getOrtakKarsilikliTemas(request);
    }

    public List<String> getOrtakKarsilikliTemasTipler(String table, Long excelFileId, String numara, String bazKaynak) {
        return karsilikliAnalizRepository.getOrtakKarsilikliTemasTipler(table, excelFileId, numara, bazKaynak);
    }

    public String getOrtakKarsilikliTemasHarita(KarsilikliTemasRequest request) {
        return karsilikliAnalizRepository.getOrtakKarsilikliTemasHarita(request);
    }

}
