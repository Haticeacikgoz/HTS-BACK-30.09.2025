package com.siber.siberanaliz.service.hts.ortakanaliz;

import com.siber.siberanaliz.repository.hts.ortakanaliz.OrtakAnalizRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class OrtakAnalizService {

    private final OrtakAnalizRepository ortakAnalizRepository;

    public OrtakAnalizService(OrtakAnalizRepository ortakAnalizRepository) {
        this.ortakAnalizRepository = ortakAnalizRepository;
    }

    @Transactional
    public Object getTopCallersBazs(String table, Long excelFileId, String bazKaynak, String numara) {
        if ("baz.gprs".equalsIgnoreCase(table) || "baz.wap".equalsIgnoreCase(table)) {
            return ortakAnalizRepository.findTopBazs(table, excelFileId, bazKaynak, numara);
        } else {
            if ("baz".equalsIgnoreCase(bazKaynak)) {
                return ortakAnalizRepository.findTopCallers(table, excelFileId, bazKaynak, numara);
            }else {
                return ortakAnalizRepository.otherFindTopCallers(table, excelFileId, bazKaynak);
            }
        }
    }

    @Transactional
    public Object getDateTopCallersBazs(String table, Long excelFileId, String bazKaynak, String numara) {
        if ("baz.gprs".equalsIgnoreCase(table) || "baz.wap".equalsIgnoreCase(table)) {
            return ortakAnalizRepository.findDateTopBazs(table, excelFileId, bazKaynak, numara);
        } else {
            if ("baz".equalsIgnoreCase(bazKaynak)) {
                return ortakAnalizRepository.findDateTopCallers(table, excelFileId, bazKaynak, numara);
            }else {
                return ortakAnalizRepository.otherFindDateTopCallers(table, excelFileId, bazKaynak);
            }
        }
    }

    @Transactional
    public Object getCommonPhone(String table, Long excelFileId, String bazKaynak) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            return ortakAnalizRepository.findCommonPhone(table, excelFileId, bazKaynak);
        }else {
            return ortakAnalizRepository.otherFindCommonPhone(table, excelFileId, bazKaynak);
        }
    }

    @Transactional
    public Object getCommonIdentity(String table, Long excelFileId, String bazKaynak) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            return ortakAnalizRepository.findCommonIdentity(table, excelFileId, bazKaynak);
        }else {
            return ortakAnalizRepository.otherFindCommonIdentity(table, excelFileId, bazKaynak);
        }
    }

    @Transactional
    public Object getCommonBaz(String table, Long excelFileId, String bazKaynak) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            return ortakAnalizRepository.findCommonBaz(table, excelFileId, bazKaynak);
        }else {
            return ortakAnalizRepository.otherFindCommonBaz(table, excelFileId, bazKaynak);
        }
    }

    @Transactional
    public Object getCommonImei(String table, Long excelFileId, String bazKaynak) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            return ortakAnalizRepository.findCommonImei(table, excelFileId, bazKaynak);
        }else {
            return ortakAnalizRepository.otherFindCommonImei(table, excelFileId, bazKaynak);
        }
    }

    @Transactional
    public Object getCommonSubsPhone(String table, Long excelFileId, String bazKaynak) {
        if ("baz".equalsIgnoreCase(bazKaynak)) {
            return ortakAnalizRepository.findCommonSubsPhone(table, excelFileId, bazKaynak);
        }else {
            return ortakAnalizRepository.otherFindCommonSubsPhone(table, excelFileId, bazKaynak);
        }
    }
}
