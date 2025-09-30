package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.InternetBaglantiGPRSModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InternetBaglantiGPRSRepositoryCustom {
    Page<InternetBaglantiGPRSModel> findAllByColumnFilters(String column, String filters, Long excelFileId, String bazKaynak, Pageable pageable);
}
