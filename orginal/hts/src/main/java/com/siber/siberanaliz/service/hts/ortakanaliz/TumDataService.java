package com.siber.siberanaliz.service.hts.ortakanaliz;


import com.siber.siberanaliz.model.verideposu.hts.*;
import com.siber.siberanaliz.repository.verideposu.hts.*;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class TumDataService {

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

    @Transactional
    public Page<?> getAll(int page, int size, String sort, Long excelFileId, String table, String bazKaynak) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(parseSort(sort)));

        Specification<?> spec = Specification.where(null);

        if (excelFileId != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("excelFileId"), excelFileId));
        }

        if (bazKaynak != null && !bazKaynak.isEmpty()) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("bazKaynak"), bazKaynak));
        }

        // Table değerine göre repository seçimi
        switch (table) {
            case "gsmGorusme":
                return gsmGorusmeRepository.findAll((Specification<GsmGorusmeModel>) spec, pageable);
            case "internetBaglantiGPRS":
                return internetBaglantiGPRSRepository.findAll((Specification<InternetBaglantiGPRSModel>) spec, pageable);
            case "internetBaglantiWAP":
                return internetBaglantiWAPRepository.findAll((Specification<InternetBaglantiWAPModel>) spec, pageable);
            case "mesajBilgileri":
                return mesajBilgileriRepository.findAll((Specification<MesajBilgileriModel>) spec, pageable);
            case "sabitTelefonGorusme":
                return sabitTelefonGorusmeRepository.findAll((Specification<SabitTelefonGorusmeModel>) spec, pageable);
            case "uluslararasiGorusme":
                return uluslararasiGorusmeRepository.findAll((Specification<UluslararasiGorusmeModel>) spec, pageable);
            case "sthGorusme":
                return sthGorusmeRepository.findAll((Specification<STHGorusmeModel>) spec, pageable);
            default:
                throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
        }
    }

    @Transactional
    public Page<?> getAllWithGlobalFilter(int page, int size, String globalFilter, String sort, Long excelFileId, String table, String bazKaynak) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(parseSort(sort)));

        // Table değerine göre repository seçimi
        switch (table) {
            case "gsmGorusme":
                return gsmGorusmeRepository.findAllByGlobalFilter(globalFilter, excelFileId, bazKaynak, pageable);
            case "internetBaglantiGPRS":
                return internetBaglantiGPRSRepository.findAllByGlobalFilter(globalFilter, excelFileId, bazKaynak, pageable);
            case "internetBaglantiWAP":
                return internetBaglantiWAPRepository.findAllByGlobalFilter(globalFilter, excelFileId, bazKaynak, pageable);
            case "mesajBilgileri":
                return mesajBilgileriRepository.findAllByGlobalFilter(globalFilter, excelFileId, bazKaynak, pageable);
            case "sabitTelefonGorusme":
                return sabitTelefonGorusmeRepository.findAllByGlobalFilter(globalFilter, excelFileId, bazKaynak, pageable);
            case "uluslararasiGorusme":
                return uluslararasiGorusmeRepository.findAllByGlobalFilter(globalFilter, excelFileId, bazKaynak, pageable);
            case "sthGorusme":
                return sthGorusmeRepository.findAllByGlobalFilter(globalFilter, excelFileId, bazKaynak, pageable);
            default:
                throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
        }
    }

    @Transactional
    public Page<?> getAllWithColumnFilter(int page, int size, String column, String filters, String sort, Long excelFileId, String table, String bazKaynak) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(parseSort(sort)));

        // Table değerine göre repository seçimi
        switch (table) {
            case "gsmGorusme":
                return gsmGorusmeRepository.findAllByColumnFilters(column, filters, excelFileId, bazKaynak, pageable);
            case "internetBaglantiGPRS":
                return internetBaglantiGPRSRepository.findAllByColumnFilters(column, filters, excelFileId, bazKaynak, pageable);
            case "internetBaglantiWAP":
                return internetBaglantiWAPRepository.findAllByColumnFilters(column, filters, excelFileId, bazKaynak, pageable);
            case "mesajBilgileri":
                return mesajBilgileriRepository.findAllByColumnFilters(column, filters, excelFileId, bazKaynak, pageable);
            case "sabitTelefonGorusme":
                return sabitTelefonGorusmeRepository.findAllByColumnFilters(column, filters, excelFileId, bazKaynak, pageable);
            case "uluslararasiGorusme":
                return uluslararasiGorusmeRepository.findAllByColumnFilters(column, filters, excelFileId, bazKaynak, pageable);
            case "sthGorusme":
                return sthGorusmeRepository.findAllByColumnFilters(column, filters, excelFileId, bazKaynak, pageable);
            default:
                throw new IllegalArgumentException("Geçersiz tablo adı: " + table);
        }
    }

    private List<Sort.Order> parseSort(String sort) {
        if (sort == null || sort.isEmpty()) {
            return List.of(new Sort.Order(Sort.Direction.ASC, "id"));
        }
        return Arrays.stream(sort.split(","))
                .map(s -> {
                    String[] parts = s.split(":");
                    if (parts.length != 2) {
                        throw new IllegalArgumentException("Invalid sort format.");
                    }
                    String field = parts[0];
                    Sort.Direction direction = parts[1].equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
                    return new Sort.Order(direction, field);
                })
                .toList();
    }

}
