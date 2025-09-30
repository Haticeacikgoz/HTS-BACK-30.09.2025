package com.siber.siberanaliz.service.hts.topluanaliz;

import com.siber.siberanaliz.model.hts.topluanaliz.*;
import com.siber.siberanaliz.model.hts.topluanaliz.request.*;
import com.siber.siberanaliz.repository.hts.topluanaliz.TopluAnalizRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TopluAnalizService {

    private final TopluAnalizRepository topluAnalizRepository;

    public TopluAnalizService(TopluAnalizRepository topluAnalizRepository) {
        this.topluAnalizRepository = topluAnalizRepository;
    }

    public List<KendiAralarindaModel> getTopluAralarindaOrtaklik(String table, Long excelFileId) {
        return topluAnalizRepository.getTopluAralarindaOrtaklik(table, excelFileId);
    }

    public List<KendiAralarindaDetayModel> getTopluAralarindaOrtaklikDetay(KendiAralarindaDetayRequest request) {
        return topluAnalizRepository.getTopluAralarindaOrtaklikDetay(request);
    }

    public List<KendiAralarindaGraphModel> getTopluAralarindaOrtaklikGraph(KendiAralarindaDetayRequest request) {
        return topluAnalizRepository.getTopluAralarindaOrtaklikGraph(request);
    }

    public String getTopluAralarindaOrtaklikHarita(KendiAralarindaDetayRequest request) {
        return topluAnalizRepository.getTopluAralarindaOrtaklikHarita(request);
    }

    public List<KendiAralarindaOrtakBazModel> getTopluAralarindaOrtakBaz(String table, Long excelFileId) {
        return topluAnalizRepository.getTopluAralarindaOrtakBaz(table, excelFileId);
    }

    public List<KendiAralarindaOrtakBazDetayModel> getTopluAralarindaOrtakBazDetay(String table, Long excelFileId, String tarih) {
        return topluAnalizRepository.getTopluAralarindaOrtakBazDetay(table, excelFileId, tarih);
    }

    public String getTopluAralarindaOrtakBazHarita(String table, Long excelFileId, String tarih) {
        return topluAnalizRepository.getTopluAralarindaOrtakBazHarita(table, excelFileId, tarih);
    }

    public List<KendiAralarindaOrtakImeiModel> getTopluAralarindaOrtakImei(String table, Long excelFileId) {
        return topluAnalizRepository.getTopluAralarindaOrtakImei(table, excelFileId);
    }

    public List<KendiAralarindaDetayModel> getTopluAralarindaOrtakImeiDetay(KendiAralarindaOrtakImeiDetayRequest request) {
        return topluAnalizRepository.getTopluAralarindaOrtakImeiDetay(request);
    }

    public List<KendiAralarindaOrtakImeiGraphModel> getTopluAralarindaOrtakImeiGraph(KendiAralarindaOrtakImeiDetayRequest request) {
        return topluAnalizRepository.getTopluAralarindaOrtakImeiGraph(request);
    }

    public List<KarsiTarafOrtakIrtibatModel> getTopluKarsiTarafOrtakIrtibat(String table, Long excelFileId) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakIrtibat(table, excelFileId);
    }

    public List<KendiAralarindaDetayModel> getTopluKarsiTarafOrtakIrtibatDetay(KarsiTarafOrtakIrtibatDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakIrtibatDetay(request);
    }

    public List<KarsiTarafOrtakIrtibatGraphModel> getTopluKarsiTarafOrtakIrtibatGraph(KarsiTarafOrtakIrtibatDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakIrtibatGraph(request);
    }

    public String getTopluKarsiTarafOrtakIrtibatHarita(KarsiTarafOrtakIrtibatDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakIrtibatHarita(request);
    }

    public List<KarsiTarafOrtakTcModel> getTopluKarsiTarafOrtakTc(String table, Long excelFileId) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakTc(table, excelFileId);
    }

    public List<KendiAralarindaDetayModel> getTopluKarsiTarafOrtakTcDetay(KarsiTarafOrtakTcDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakTcDetay(request);
    }

    public List<KarsiTarafOrtakTcGraphModel> getTopluKarsiTarafOrtakTcGraph(KarsiTarafOrtakTcDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakTcGraph(request);
    }

    public String getTopluKarsiTarafOrtakTcHarita(KarsiTarafOrtakTcDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakTcHarita(request);
    }

    public List<KarsiTarafOrtakImeiModel> getTopluKarsiTarafOrtakImei(String table, Long excelFileId) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakImei(table, excelFileId);
    }

    public List<KendiAralarindaDetayModel> getTopluKarsiTarafOrtakImeiDetay(KarsiTarafOrtakImeiDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakImeiDetay(request);
    }

    public List<KarsiTarafOrtakImeiGraphModel> getTopluKarsiTarafOrtakImeiGraph(KarsiTarafOrtakImeiDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakImeiGraph(request);
    }

    public String getTopluKarsiTarafOrtakImeiHarita(KarsiTarafOrtakImeiDetayRequest request) {
        return topluAnalizRepository.getTopluKarsiTarafOrtakImeiHarita(request);
    }

}
