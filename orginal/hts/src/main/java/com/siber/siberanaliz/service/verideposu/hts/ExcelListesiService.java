package com.siber.siberanaliz.service.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.ExcelListesiModel;
import com.siber.siberanaliz.repository.verideposu.hts.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ExcelListesiService {

    @Autowired
    private ExcelListesiRepository excelListesiRepository;
    @Autowired
    private AboneBilgileriRepository aboneBilgileriRepository;
    @Autowired
    private GsmGorusmeRepository gsmGorusmeRepository;
    @Autowired
    private InternetBaglantiGPRSRepository internetBaglantiGPRSRepository;
    @Autowired
    private InternetBaglantiWAPRepository internetBaglantiWAPRepository;
    @Autowired
    private MesajBilgileriRepository mesajBilgileriRepository;
    @Autowired
    private SabitTelefonGorusmeRepository sabitTelefonGorusmeRepository;
    @Autowired
    private UluslararasiGorusmeRepository uluslararasiGorusmeRepository;
    @Autowired
    private STHGorusmeRepository sthGorusmeRepository;

    public List<ExcelListesiModel> getAllExcelListesi(String sicil) {
        return excelListesiRepository.findAllByUploadedByOrderByIdDesc(sicil);
    }

    @Transactional
    public void getExcelDelete(Long excelFileId) {
        if(!excelListesiRepository.existsById(excelFileId)){
            throw new IllegalArgumentException("Silmek istediğiniz excel bulunamadı!");
        }
        aboneBilgileriRepository.deleteExcelFileId(excelFileId);
        gsmGorusmeRepository.deleteExcelFileId(excelFileId);
        internetBaglantiGPRSRepository.deleteExcelFileId(excelFileId);
        internetBaglantiWAPRepository.deleteExcelFileId(excelFileId);
        mesajBilgileriRepository.deleteExcelFileId(excelFileId);
        sabitTelefonGorusmeRepository.deleteExcelFileId(excelFileId);
        uluslararasiGorusmeRepository.deleteExcelFileId(excelFileId);
        sthGorusmeRepository.deleteExcelFileId(excelFileId);
        excelListesiRepository.deleteById(excelFileId);
    }

    @Transactional
    public void getExcelDeleteName(String excelName, Long excelFileId) {
        boolean exists = excelListesiRepository.existsInExcelNames(excelName, excelFileId);
        if(!exists){
            throw new IllegalArgumentException("Silmek istediğiniz excel bulunamadı!");
        }
        aboneBilgileriRepository.deleteExcelName(excelName, excelFileId);
        gsmGorusmeRepository.deleteExcelName(excelName, excelFileId);
        internetBaglantiGPRSRepository.deleteExcelName(excelName, excelFileId);
        internetBaglantiWAPRepository.deleteExcelName(excelName, excelFileId);
        mesajBilgileriRepository.deleteExcelName(excelName, excelFileId);
        sabitTelefonGorusmeRepository.deleteExcelName(excelName, excelFileId);
        uluslararasiGorusmeRepository.deleteExcelName(excelName, excelFileId);
        sthGorusmeRepository.deleteExcelName(excelName, excelFileId);
        excelListesiRepository.deleteExcelName(excelName, excelFileId);
    }

}
