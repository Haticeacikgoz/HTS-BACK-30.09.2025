package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.MesajBilgileriModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MesajBilgileriRepositoryCustom {
    Page<MesajBilgileriModel> findAllByColumnFilters(String column, String filters, Long excelFileId, String bazKaynak, Pageable pageable);
}
