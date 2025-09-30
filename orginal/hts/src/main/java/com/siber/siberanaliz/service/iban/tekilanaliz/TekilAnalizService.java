package com.siber.siberanaliz.service.iban.tekilanaliz;

import com.siber.siberanaliz.model.iban.tekilanaliz.AramaSonucuModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiDetayModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.tekilanaliz.request.IslemAciklamaAramaRequest;
import com.siber.siberanaliz.repository.iban.tekilanaliz.TekilAnalizRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service("IbanTekilAnalizService")
public class TekilAnalizService {

    private final TekilAnalizRepository tekilAnalizRepository;

    public TekilAnalizService(TekilAnalizRepository tekilAnalizRepository) {
        this.tekilAnalizRepository = tekilAnalizRepository;
    }

    public List<Map<String, Object>> getIcmal(String sicil, String workspaceName, String tckn) {
        return tekilAnalizRepository.getIcmal(sicil, workspaceName, tckn);
    }

    public List<String> getIsleminYonu(String sicil, String workspaceName, String sorgulananKisiTcknVkn) {
        return tekilAnalizRepository.getIsleminYonu(sicil, workspaceName, sorgulananKisiTcknVkn);
    }

    public List<String> getIsleminTuru(String sicil, String workspaceName, String sorgulananKisiTcknVkn) {
        return tekilAnalizRepository.getIsleminTuru(sicil, workspaceName, sorgulananKisiTcknVkn);
    }

    public List<HesapOzetiModel> getHesapOzeti(HesapOzetiRequest request) {
        return tekilAnalizRepository.getHesapOzeti(request);
    }

    public List<HesapOzetiDetayModel> getHesapOzetiDetay(HesapOzetiRequest request) {
        return tekilAnalizRepository.getHesapOzetiDetay(request);
    }

    public List<AramaSonucuModel> getIslemAciklamaArama(IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
        return tekilAnalizRepository.getIslemAciklamaArama(islemAciklamaAramaRequest);
    }

}
