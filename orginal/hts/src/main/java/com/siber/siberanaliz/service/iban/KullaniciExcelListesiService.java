package com.siber.siberanaliz.service.iban;

import com.siber.siberanaliz.model.iban.dto.EslestirilmemisDataDTO;
import com.siber.siberanaliz.model.iban.dto.TableDeleteRequestDTO;
import com.siber.siberanaliz.model.verideposu.iban.KullaniciExcelListesiModel;
import com.siber.siberanaliz.repository.verideposu.iban.KullaniciExcelListesiDeleteRepository;
import com.siber.siberanaliz.repository.verideposu.iban.KullaniciExcelListesiPreviewRepository;
import com.siber.siberanaliz.repository.verideposu.iban.KullaniciExcelListesiRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class KullaniciExcelListesiService {

    private final KullaniciExcelListesiRepository repository;
    private final KullaniciExcelListesiDeleteRepository kullaniciExcelListesiDeleteRepository;
    private final KullaniciExcelListesiPreviewRepository kullaniciExcelListesiPreviewRepository;

    public KullaniciExcelListesiService(KullaniciExcelListesiRepository repository, KullaniciExcelListesiDeleteRepository kullaniciExcelListesiDeleteRepository, KullaniciExcelListesiPreviewRepository kullaniciExcelListesiPreviewRepository) {
        this.repository = repository;
        this.kullaniciExcelListesiDeleteRepository = kullaniciExcelListesiDeleteRepository;
        this.kullaniciExcelListesiPreviewRepository = kullaniciExcelListesiPreviewRepository;
    }

    public List<String> getWorkspacesNameBySicil(String sicil) {
        return repository.findDistinctWorkspaceNameBySicil(sicil);
    }

    public List<String> getActiveWorkspacesNameBySicil(String sicil) {
        return repository.findDistinctActiveWorkspaceNameBySicil(sicil);
    }

    public List<String> getTCList(String workspaceName, String sicil) {
        return kullaniciExcelListesiPreviewRepository.getTCList(workspaceName, sicil);
    }


    public List<KullaniciExcelListesiModel> getWorkspacesListBySicil(String sicil) {
        return repository.findBySicilOrderByUploadTimeDesc(sicil);
    }

    @Transactional
    public String deleteUnpairedSheet(String sicil, String tableName) {
        long count = repository.countBySicilAndTableName(sicil, tableName);
        if (count == 0) {
            return "Silmek istediğiniz tablo bulunamadı";
        }
        try {
            kullaniciExcelListesiDeleteRepository.dropDynamicTable(tableName);
            repository.deleteBySicilAndTableName(sicil, tableName);
            return "Tablo başarıyla silindi";
        } catch (Exception e) {
            throw new RuntimeException("Tablo silinirken hata oluştu: " + e.getMessage(), e);
        }
    }


    @Transactional
    public String deletePairedSheet(String sicil, String tableName) {
        long count = repository.countBySicilAndTableName(sicil, tableName);
        if (count == 0) {
            return "Silmek istediğiniz tablo bulunamadı";
        }
        try {
            repository.deleteBySicilAndTableName(sicil, tableName);
            kullaniciExcelListesiDeleteRepository.deleteFromHesapHareketleri(sicil, tableName);
            return "Eşleştirilmiş veri başarıyla silindi";
        } catch (Exception e) {
            throw new RuntimeException("Tablo silinirken hata oluştu: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void deleteBatchTables(String sicil, List<TableDeleteRequestDTO> tables) {
        for (TableDeleteRequestDTO request : tables) {
            String tableName = request.getTableName();
            boolean status = request.isStatus();

            long count = repository.countBySicilAndTableName(sicil, tableName);
            if (count == 0) continue;

            if (status) { // paired
                repository.deleteBySicilAndTableName(sicil, tableName);
                kullaniciExcelListesiDeleteRepository.deleteFromHesapHareketleri(sicil, tableName);
            } else { // unpaired
                kullaniciExcelListesiDeleteRepository.dropDynamicTable(tableName);
                repository.deleteBySicilAndTableName(sicil, tableName);
            }
        }
    }


    @Transactional(readOnly = true)
    public EslestirilmemisDataDTO getUnpairedSheetPreview(String sicil, String tableName) {
        List<Map<String, Object>> rows = kullaniciExcelListesiPreviewRepository.getUnpairedSheetPreview(tableName, sicil);
        List<String> headers = new ArrayList<>();
        headers = kullaniciExcelListesiPreviewRepository.getTableColumns(tableName);

        return new EslestirilmemisDataDTO(tableName, headers, rows);
    }

}
