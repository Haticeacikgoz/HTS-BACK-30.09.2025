package com.siber.siberanaliz.service.iban;

import com.siber.siberanaliz.model.iban.HesapHareketleriModel;
import com.siber.siberanaliz.model.iban.dto.*;
import com.siber.siberanaliz.repository.iban.DataEslestirmeRepository;
import com.siber.siberanaliz.repository.iban.HesapGirisCikisRepository;
import com.siber.siberanaliz.repository.iban.HesapHareketleriRepository;
import com.siber.siberanaliz.specification.HesapHareketleriSpecification;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class HesapHareketleriService {

    @Autowired
    private HesapHareketleriRepository repository;

    @Autowired
    private DataEslestirmeRepository dataEslestirmeRepository;

    @Autowired
    private HesapGirisCikisRepository hesapGirisCikisRepository;

    public Page<HesapHareketleriModel> getFilteredHesapHareketleri(String sicil, String tableName,
                                                                   String globalSearch, Map<String, String> columnFilters,
                                                                   Pageable pageable) {
        Specification<HesapHareketleriModel> spec =
                HesapHareketleriSpecification.filterByParams(sicil, tableName, globalSearch, columnFilters);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    public void processMapping(DataEslestirmeDTO SheetPairedData) {
        dataEslestirmeRepository.transferDataWithCopy(SheetPairedData);
    }

    public HesapOzetiResponseDTO getAccountSummary(String workspaceName, String sicil, String isleminYonu, int page, int size) {
        long totalCount = hesapGirisCikisRepository.getAccountSummaryCount(workspaceName, sicil, isleminYonu);
        List<HesapGirisCikisDTO> data = hesapGirisCikisRepository.getAccountSummary(workspaceName, sicil, isleminYonu, page, size);

        return new HesapOzetiResponseDTO(totalCount, data);
    }

    public GenisHesapOzetiResponseDTO getLargeAccountSummary(String workspaceName, String sicil, String isleminYonu, int page, int size) {
        long totalCount = hesapGirisCikisRepository.getLargeAccountSummaryCount(workspaceName, sicil, isleminYonu);
        List<GenisHesapGirisCikisDTO> data = hesapGirisCikisRepository.getLargeAccountSummary(workspaceName, sicil, isleminYonu, page, size);

        return new GenisHesapOzetiResponseDTO(totalCount, data);
    }

    public Object getSummaryDetail(
            String sicil,
            String workspaceName,
            String sorgulananKisiTcknVkn,
            String isleminYonu,
            String karsiTarafTcknVkn,
            String sorgulananKisiIban,
            String karsiTarafIban) {

        boolean hasSorgulananIbanParam = sorgulananKisiIban != null;
        boolean hasKarsiTarafIbanParam = karsiTarafIban != null;

        List<HesapHareketleriModel> result;

        // IBAN parametreleri çağrıda varsa, IBAN'lı sorguya yönlen
        if (hasSorgulananIbanParam || hasKarsiTarafIbanParam) {
            result = repository.findHareketlerWithIban(
                    sicil,
                    workspaceName,
                    sorgulananKisiTcknVkn,
                    isleminYonu,
                    karsiTarafTcknVkn,
                    sorgulananKisiIban,
                    karsiTarafIban);
        } else {
            result = repository.findHareketler(
                    sicil,
                    workspaceName,
                    sorgulananKisiTcknVkn,
                    isleminYonu,
                    karsiTarafTcknVkn);
        }

        return result;
    }

}
