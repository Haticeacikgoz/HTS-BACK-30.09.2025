package com.siber.siberanaliz.service.iban.karsiliklianaliz;

import com.siber.siberanaliz.model.iban.karsiliklianaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.karsiliklianaliz.request.IslemAciklamaAramaRequest;
import com.siber.siberanaliz.model.iban.tekilanaliz.AramaSonucuModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiDetayModel;
import com.siber.siberanaliz.repository.iban.karsiliklianaliz.KarsilikliAnalizRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service("IbanKarsilikliAnalizService")
public class KarsilikliAnalizService {

    private final KarsilikliAnalizRepository karsilikliAnalizRepository;

    public KarsilikliAnalizService(KarsilikliAnalizRepository karsilikliAnalizRepository) {
        this.karsilikliAnalizRepository = karsilikliAnalizRepository;
    }

    public List<String> getKarsiTC(String sicil, String workspaceName, String sorgulananKisiTcknVkn) {
        return karsilikliAnalizRepository.getKarsiTC(sicil, workspaceName, sorgulananKisiTcknVkn);
    }

    public List<Map<String, Object>> getKarsilikliIcmal(String sicil, String workspaceName, String tckn, String krstrftckn) {
        return karsilikliAnalizRepository.getKarsilikliIcmal(sicil, workspaceName, tckn, krstrftckn);
    }

    public List<String> getKarsilikliIsleminYonu(String sicil, String workspaceName, String sorgulananKisiTcknVkn, String krstrftckn) {
        return karsilikliAnalizRepository.getKarsilikliIsleminYonu(sicil, workspaceName, sorgulananKisiTcknVkn, krstrftckn);
    }

    public List<String> getKarsilikliIsleminTuru(String sicil, String workspaceName, String sorgulananKisiTcknVkn, String krstrftckn) {
        return karsilikliAnalizRepository.getKarsilikliIsleminTuru(sicil, workspaceName, sorgulananKisiTcknVkn, krstrftckn);
    }

    public List<HesapOzetiDetayModel> getKarsilikliHesapOzeti(HesapOzetiRequest request) {
        return karsilikliAnalizRepository.getKarsilikliHesapOzeti(request);
    }

    public List<AramaSonucuModel> getKarsilikliIslemAciklamaArama(IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
        return karsilikliAnalizRepository.getKarsilikliIslemAciklamaArama(islemAciklamaAramaRequest);
    }

}
