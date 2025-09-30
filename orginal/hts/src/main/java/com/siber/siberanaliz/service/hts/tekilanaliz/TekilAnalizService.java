package com.siber.siberanaliz.service.hts.tekilanaliz;

import com.siber.siberanaliz.model.hts.tekilanaliz.*;
import com.siber.siberanaliz.model.hts.tekilanaliz.request.*;
import com.siber.siberanaliz.repository.hts.tekilanaliz.TekilAnalizRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class TekilAnalizService {

    private final TekilAnalizRepository tekilAnalizRepository;

    public TekilAnalizService(TekilAnalizRepository tekilAnalizRepository) {
        this.tekilAnalizRepository = tekilAnalizRepository;
    }

    public List<TemasModel> getTopTemaslar(GorusmeFiltreRequest request) {
        return tekilAnalizRepository.getTopTemaslar(request);
    }

    public List<String> getTopTemaslarTipler(String table, Long excelFileId, String numara, String bazKaynak) {
        return tekilAnalizRepository.getTopTemaslarTipler(table, excelFileId, numara, bazKaynak);
    }

    public List<Map<String, String>> getTopTemaslarNumaralar(String table, Long excelFileId, String numara, String bazKaynak) {
        return tekilAnalizRepository.getTopTemaslarNumaralar(table, excelFileId, numara, bazKaynak);
    }

    public List<Map<String, String>> getTemasliIller(String table, Long excelFileId, String numara, String bazKaynak) {
        return tekilAnalizRepository.getTemasliIller(table, excelFileId, numara, bazKaynak);
    }

    public List<TemasModelDetay> getTopTemaslarDetay(GorusmeFiltreDetayRequest request) {
        return tekilAnalizRepository.getTopTemaslarDetay(request);
    }

    public String getTopTemaslarHarita(GorusmeFiltreDetayRequest request) {
        return tekilAnalizRepository.getTopTemaslarHarita(request);
    }

    public List<BazTemasModel> getTopBazTemaslar(BazFiltreRequest request) {
        return tekilAnalizRepository.getTopBazTemaslar(request);
    }

    public List<Map<String, String>> getTopBazTemaslarBazlar(String table, Long excelFileId, String numara, String bazKaynak) {
        return tekilAnalizRepository.getTopBazTemaslarBazlar(table, excelFileId, numara, bazKaynak);
    }

    public List<BazTemasDetayModel> getTopBazTemaslarDetay(BazFiltreRequestDetay request) {
        return tekilAnalizRepository.getTopBazTemaslarDetay(request);
    }

    public List<ImeiTemasModel> getTopImeiTemaslar(String table, Long excelFileId, String numara, String bazKaynak) {
        return tekilAnalizRepository.getTopImeiTemaslar(table, excelFileId, numara, bazKaynak);
    }

    public List<ImeiTemasDetayModel> getTopImeiTemaslarDetay(ImeiTemasDetayRequest request) {
        return tekilAnalizRepository.getTopImeiTemaslarDetay(request);
    }

    public List<TcBazliTemasModel> getTcBazliTemaslar(String table, Long excelFileId, String numara, String bazKaynak) {
        return tekilAnalizRepository.getTcBazliTemaslar(table, excelFileId, numara, bazKaynak);
    }

    public List<IsimTemasDetayModel> getTcBazliTemaslarDetay(GsmTemaslarDetayRequest request) {
        return tekilAnalizRepository.getTcBazliTemaslarDetay(request);
    }

    public List<IsimTemasModel> getIsimBazliTemaslar(String table, Long excelFileId, String numara, String bazKaynak) {
        return tekilAnalizRepository.getIsimBazliTemaslar(table, excelFileId, numara, bazKaynak);
    }

    public List<IsimTemasDetayModel> getIsimBazliTemaslarDetay(GsmTemaslarDetayRequest request) {
        return tekilAnalizRepository.getIsimBazliTemaslarDetay(request);
    }

    public List<IsimTemasModel> getTemaslarBySoyad(String table, Long excelFileId, String numara, String bazKaynak) {
        return tekilAnalizRepository.getTemaslarBySoyad(table, excelFileId, numara, bazKaynak);
    }

    public List<IsimTemasDetayModel> getTemaslarBySoyadDetay(GsmTemaslarDetayRequest request) {
        return tekilAnalizRepository.getTemaslarBySoyadDetay(request);
    }


}
