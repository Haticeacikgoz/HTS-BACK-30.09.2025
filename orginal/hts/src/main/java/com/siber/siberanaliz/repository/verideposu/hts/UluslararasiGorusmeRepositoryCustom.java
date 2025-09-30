package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.UluslararasiGorusmeModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UluslararasiGorusmeRepositoryCustom {
    Page<UluslararasiGorusmeModel> findAllByColumnFilters(String column, String filters, Long excelFileId, String bazKaynak, Pageable pageable);
}