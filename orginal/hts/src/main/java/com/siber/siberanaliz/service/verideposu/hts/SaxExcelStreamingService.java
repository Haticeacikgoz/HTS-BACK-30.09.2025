package com.siber.siberanaliz.service.verideposu.hts;

import com.siber.siberanaliz.writer.DatabaseWriter;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.model.StylesTable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.XMLReaderFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class SaxExcelStreamingService {

    private final List<String> tableHeaders = List.of(
            "ABONE BİLGİLERİ",
            "GSM GÖRÜŞME SORGU SONUÇLARI",
            "GSM CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI",
            "SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI",
            "SABİT TELEFON CEVAPSIZ / BASARISIZ ÇAĞRI SORGU SONUÇLARI",
            "ULUSLARARASI GÖRÜŞME SORGU SONUÇLARI",
            "ULUSLARARASI CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI",
            "MESAJ BİLGİLERİ (MMS ve SMS) SORGU SONUÇLARI",
            "İNTERNET BAĞLANTI (GPRS) İLETİŞİM SORGU SONUÇLARI",
            "İNTERNET BAĞLANTI (WAP) İLETİŞİM SORGU SONUÇLARI",
            "STH GÖRÜŞME SORGU SONUÇLARI",
            "STH CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI"
    );

    public void streamAndHandle(
            MultipartFile file,
            Long recordId,
            String source,
            String excelName,
            DatabaseWriter writer
    ) throws Exception {
        Path tmp = Files.createTempFile("upload-", ".xlsx");
        file.transferTo(tmp);
        try (OPCPackage pkg = OPCPackage.open(tmp.toFile(), PackageAccess.READ)) {
            var sst    = new ReadOnlySharedStringsTable(pkg);
            var reader = new XSSFReader(pkg);
            var styles = reader.getStylesTable();
            var iter   = (XSSFReader.SheetIterator) reader.getSheetsData();
            while (iter.hasNext()) {
                try (InputStream sheet = iter.next()) {
                    XMLReader parser = XMLReaderFactory.createXMLReader();
                    parser.setContentHandler(new SectionSaxHandler(
                            () -> tableHeaders,
                            writer,
                            recordId,
                            source,
                            excelName,
                            sst,
                            styles
                    ));
                    parser.parse(new InputSource(sheet));
                }
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}