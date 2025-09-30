package com.siber.siberanaliz.service.verideposu.hts;

import com.siber.siberanaliz.writer.DatabaseWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Service
public class ExcelYuklemeDenemeService {

    private final SaxExcelStreamingService saxService;
    private final DatabaseWriter writer;

    public ExcelYuklemeDenemeService(
            SaxExcelStreamingService saxService,
            DatabaseWriter writer
    ) {
        this.saxService = saxService;
        this.writer = writer;
    }

    @Transactional
    public void processAndPersist(
            List<MultipartFile> bazList,
            List<MultipartFile> karsiList,
            String fileName,
            Long excelFileId,
            String sicil,
            String role
    ) throws Exception {
        // 1) UUID’li excel_names hazırla
        Map<MultipartFile, String> nameMap = new LinkedHashMap<>();
        List<String> excelNames = new ArrayList<>();
        for (MultipartFile f : bazList) {
            String u = UUID.randomUUID() + "--" + f.getOriginalFilename();
            nameMap.put(f, u); excelNames.add(u);
        }
        for (MultipartFile f : karsiList) {
            String u = UUID.randomUUID() + "--" + f.getOriginalFilename();
            nameMap.put(f, u); excelNames.add(u);
        }

        // 2) baz.excellistesi’ni upsert et (Postgres)
        Long recordId = writer.upsertExcelList(
                excelFileId, fileName, sicil, role, excelNames
        );

        // 3) CSV batch başlat
        writer.beginBatch();

        // 4) Her dosyayı SAX + CSV’e ekle
        for (MultipartFile f : bazList) {
            saxService.streamAndHandle(f, recordId, "baz", nameMap.get(f), writer);
        }
        for (MultipartFile f : karsiList) {
            saxService.streamAndHandle(f, recordId, "karsiBaz", nameMap.get(f), writer);
        }

        // 5) Tüm CSV’leri COPY ile Postgres’e yükle
        writer.executeCopyAll();
    }
}