package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.STHGorusmeModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface STHGorusmeRepositoryCustom {
    Page<STHGorusmeModel> findAllByColumnFilters(String column, String filters, Long excelFileId, String bazKaynak, Pageable pageable);
}
