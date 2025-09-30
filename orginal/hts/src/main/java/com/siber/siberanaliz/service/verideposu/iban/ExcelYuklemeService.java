package com.siber.siberanaliz.service.verideposu.iban;

import com.siber.siberanaliz.model.verideposu.iban.KullaniciExcelListesiModel;
import com.siber.siberanaliz.repository.verideposu.iban.DinamikSheetTabloOlusturmaRepository;
import com.siber.siberanaliz.repository.verideposu.iban.KullaniciExcelListesiRepository;
import com.siber.siberanaliz.util.StreamingSheetHandler;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.XMLReaderFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service("ibanExcelYuklemeService")
public class ExcelYuklemeService {

    private final DinamikSheetTabloOlusturmaRepository dynamicRepo;
    private final KullaniciExcelListesiRepository metaRepo;

    public ExcelYuklemeService(DinamikSheetTabloOlusturmaRepository dynamicRepo, KullaniciExcelListesiRepository metaRepo) {
        this.dynamicRepo = dynamicRepo;
        this.metaRepo = metaRepo;
    }


    @Transactional
    public Map<String, String> uploadExcelFile(MultipartFile file,
                                               String sicil,
                                               String workspaceName,
                                               List<String> sheetNameList) throws Exception {
        String fileName = file.getOriginalFilename();
        Path tmp = Files.createTempFile("upload-", ".xlsx");
        file.transferTo(tmp);

        Map<String, String> resultMap = new LinkedHashMap<>();
        try (OPCPackage pkg = OPCPackage.open(tmp.toFile(), PackageAccess.READ)) {
            XSSFReader reader = new XSSFReader(pkg);
            ReadOnlySharedStringsTable sst = new ReadOnlySharedStringsTable(pkg);
            XSSFReader.SheetIterator sheets = (XSSFReader.SheetIterator) reader.getSheetsData();
            int idx = 1;
            while (sheets.hasNext()) {
                InputStream sheetStream = sheets.next();

                String currentSheetIndex = String.valueOf(idx);
                idx++;

                // Sadece belirtilen sheet'leri işle
                if (!sheetNameList.contains(currentSheetIndex)) {
                    sheetStream.close(); // Unutma: kullanılmayan stream kapatılmalı
                    continue;
                }

                String sheetId = "sheet" + currentSheetIndex;
                String tableName = sheetId + "_" + System.currentTimeMillis() + "_" + new Random().nextInt(1000);

                StreamingSheetHandler handler = new StreamingSheetHandler(
                        dynamicRepo, sicil, workspaceName, fileName, tableName);
                XMLReader parser = XMLReaderFactory.createXMLReader();
                parser.setContentHandler(new XSSFSheetXMLHandler(null, sst, handler, false));
                parser.parse(new InputSource(sheetStream));
                handler.close();

                KullaniciExcelListesiModel meta = new KullaniciExcelListesiModel();
                meta.setSicil(sicil);
                meta.setWorkspaceName(workspaceName);
                meta.setFileName(fileName);
                meta.setTableName(tableName);
                meta.setUploadTime(LocalDateTime.now());
                meta.setStatus(false);
                metaRepo.save(meta);

                resultMap.put(sheetId, tableName);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
        return resultMap;
    }


}
