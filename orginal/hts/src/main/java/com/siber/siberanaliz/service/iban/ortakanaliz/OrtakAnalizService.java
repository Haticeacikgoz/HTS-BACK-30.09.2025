package com.siber.siberanaliz.service.iban.ortakanaliz;

import com.siber.siberanaliz.model.iban.ortakanaliz.AralarindaOrtaklikModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.KarsiTarafOrtaklikModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.OrtaklikGraphModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.ortakanaliz.request.IslemAciklamaAramaRequest;
import com.siber.siberanaliz.model.iban.tekilanaliz.AramaSonucuModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiDetayModel;
import com.siber.siberanaliz.repository.iban.ortakanaliz.OrtakAnalizRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;


@Service("IbanOrtakAnalizService")
public class OrtakAnalizService {

    private final OrtakAnalizRepository ortakAnalizRepository;

    public OrtakAnalizService(OrtakAnalizRepository ortakAnalizRepository) {
        this.ortakAnalizRepository = ortakAnalizRepository;
    }

    public List<Map<String, Object>> getOrtakIcmal(String sicil, String workspaceName) {
        return ortakAnalizRepository.getOrtakIcmal(sicil, workspaceName);
    }

    public List<String> getOrtakIsleminYonu(String sicil, String workspaceName) {
        return ortakAnalizRepository.getOrtakIsleminYonu(sicil, workspaceName);
    }

    public List<String> getOrtakIsleminTuru(String sicil, String workspaceName) {
        return ortakAnalizRepository.getOrtakIsleminTuru(sicil, workspaceName);
    }

    public List<HesapOzetiDetayModel> getOrtakHesapOzetiDetay(HesapOzetiRequest request) {
        return ortakAnalizRepository.getOrtakHesapOzetiDetay(request);
    }

    public List<AramaSonucuModel> getOrtakIslemAciklamaArama(IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
        return ortakAnalizRepository.getOrtakIslemAciklamaArama(islemAciklamaAramaRequest);
    }

    public List<AralarindaOrtaklikModel> getAralarindaOrtaklik(String sicil, String workspaceName, String isleminYonu) {
        return ortakAnalizRepository.getAralarindaOrtaklik(sicil, workspaceName, isleminYonu);
    }

    public List<HesapOzetiDetayModel> getTopluAralarindaOrtaklikDetay(String sicil, String workspaceName, String isleminYonu, String sorgulananKisiTcknVkn, List<String> karsiTarafTcknVkn) {
        return ortakAnalizRepository.getTopluAralarindaOrtaklikDetay(sicil, workspaceName, isleminYonu, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
    }

    public List<OrtaklikGraphModel> getTopluAralarindaOrtaklikGraph(String sicil, String workspaceName, String isleminYonu, String sorgulananKisiTcknVkn, List<String> karsiTarafTcknVkn) {
        return ortakAnalizRepository.getTopluAralarindaOrtaklikGraph(sicil, workspaceName, isleminYonu, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
    }

    public List<KarsiTarafOrtaklikModel> getKarsiTarafOrtaklik(String sicil, String workspaceName, String isleminYonu) {
        return ortakAnalizRepository.getKarsiTarafOrtaklik(sicil, workspaceName, isleminYonu);
    }

    public List<HesapOzetiDetayModel> getTopluKarsiTarafOrtaklikDetay(String sicil, String workspaceName, String isleminYonu, List<String> sorgulananKisiTcknVkn, String karsiTarafTcknVkn) {
        return ortakAnalizRepository.getTopluKarsiTarafOrtaklikDetay(sicil, workspaceName, isleminYonu, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
    }

    public List<OrtaklikGraphModel> getTopluKarsiTarafOrtaklikGraph(String sicil, String workspaceName, String isleminYonu, List<String> sorgulananKisiTcknVkn, String karsiTarafTcknVkn) {
        return ortakAnalizRepository.getTopluKarsiTarafOrtaklikGraph(sicil, workspaceName, isleminYonu, sorgulananKisiTcknVkn, karsiTarafTcknVkn);
    }

}

