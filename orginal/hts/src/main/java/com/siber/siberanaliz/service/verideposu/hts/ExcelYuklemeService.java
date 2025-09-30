package com.siber.siberanaliz.service.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.ExcelListesiModel;
import com.siber.siberanaliz.repository.verideposu.hts.ExcelListesiRepository;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.sql.DataSource;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class ExcelYuklemeService {

    private static final Logger log = LoggerFactory.getLogger(ExcelYuklemeService.class);

    private static final Map<String, String> SECTION_TABLE = Map.ofEntries(
            Map.entry("ABONE BİLGİLERİ", "abonebilgileri"),
            Map.entry("GSM GÖRÜŞME SORGU SONUÇLARI", "gsmgorusme"),
            Map.entry("GSM CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI", "gsmgorusme"),
            Map.entry("SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI", "sabittelefongorusme"),
            Map.entry("SABİT TELEFON CEVAPSIZ / BASARISIZ ÇAĞRI SORGU SONUÇLARI", "sabittelefongorusme"),
            Map.entry("ULUSLARARASI GÖRÜŞME SORGU SONUÇLARI", "uluslararasigorusme"),
            Map.entry("ULUSLARARASI CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI", "uluslararasigorusme"),
            Map.entry("MESAJ BİLGİLERİ (MMS ve SMS) SORGU SONUÇLARI", "mesajbilgileri"),
            Map.entry("İNTERNET BAĞLANTI (GPRS/WAP) İLETİŞİM SORGU SONUÇLARI", "gprs"),
            Map.entry("İNTERNET BAĞLANTI (GPRS) İLETİŞİM SORGU SONUÇLARI", "gprs"),
            Map.entry("İNTERNET BAĞLANTI (WAP) İLETİŞİM SORGU SONUÇLARI", "wap"),
            Map.entry("STH (UMTH) GÖRÜŞME SORGU SONUÇLARI", "sthgorusme"),
            Map.entry("STH GÖRÜŞME SORGU SONUÇLARI", "sthgorusme"),
            Map.entry("STH CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI", "sthgorusme")
    );

    private static final List<String> TABLE_HEADERS = List.of(
            "ABONE BİLGİLERİ",
            "GSM GÖRÜŞME SORGU SONUÇLARI",
            "GSM CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI",
            "SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI",
            "SABİT TELEFON CEVAPSIZ / BASARISIZ ÇAĞRI SORGU SONUÇLARI",
            "ULUSLARARASI GÖRÜŞME SORGU SONUÇLARI",
            "ULUSLARARASI CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI",
            "MESAJ BİLGİLERİ (MMS ve SMS) SORGU SONUÇLARI",
            "İNTERNET BAĞLANTI (GPRS/WAP) İLETİŞİM SORGU SONUÇLARI",
            "İNTERNET BAĞLANTI (GPRS) İLETİŞİM SORGU SONUÇLARI",
            "İNTERNET BAĞLANTI (WAP) İLETİŞİM SORGU SONUÇLARI",
            "STH (UMTH) GÖRÜŞME SORGU SONUÇLARI",
            "STH GÖRÜŞME SORGU SONUÇLARI",
            "STH CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI"
    );

    private static final Map<String, List<String>> COLUMN_MAPPINGS = Map.of(
            "abonebilgileri", List.of("sira_no", "numara", "durum", "ad", "soyad", "adres", "dogum_tarihi",
                    "dogum_yeri", "ilce", "il", "tc_kimlik_no", "anne_adi", "baba_adi", "abone_sorgu_araligi",
                    "abone_baslangic", "abone_bitis", "operator"),
            "gsmgorusme", List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                    "isim_soyisim", "tc_kimlik_no", "imei", "baz"),
            "sabittelefongorusme", List.of("sira_no", "numara", "tip", "diger_numara", "tarih",
                    "sure", "isim_soyisim", "tc_kimlik_no"),
            "uluslararasigorusme", List.of("sira_no", "numara", "tip", "diger_numara", "tarih",
                    "sure", "isim_soyisim", "tc_kimlik_no"),
            "mesajbilgileri", List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                    "isim_soyisim", "tc_kimlik_no", "mesaj_boyutu", "mesaj_icerik_tipi"),
            "gprs", List.of("sira_no", "numara", "tip", "tarih", "sure", "imei", "kaynak_ip",
                    "gonderme_boyutu", "indirme_boyutu", "baz"),
            "wap", List.of("sira_no", "numara", "tip", "tarih", "sure", "imei", "kaynak_ip",
                    "hedef_ip", "erisilen_sayfa", "gonderme_boyutu", "indirme_boyutu", "baz"),
            "sthgorusme", List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                    "operator", "isim_soyisim", "tc_kimlik_no", "data_tip", "durum", "pin_no",
                    "basl_gateway", "sonl_gateway", "basl_santral", "sonl_santral")
    );

    private static final Map<String, List<String>> XLS_MAPPINGS = Map.of(
            "abonebilgileri", List.of("sira_no", "numara", "operator", "durum", "ad", "soyad", "adres", "dogum_tarihi",
                    "dogum_yeri", "ilce", "il", "tc_kimlik_no", "anne_adi", "baba_adi", "abone_sorgu_araligi"),
            "gsmgorusme", List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                    "isim_soyisim","adres","dogum_yeri", "il_ilce", "anne_baba", "imei", "baz"),
            "sabittelefongorusme", List.of("sira_no", "numara", "tip", "diger_numara", "tarih",
                    "sure", "isim_soyisim","adres","dogum_yeri", "il_ilce", "anne_baba"),
            "uluslararasigorusme", List.of("sira_no", "numara", "tip", "diger_numara", "tarih",
                    "sure", "isim_soyisim","adres","dogum_yeri", "il_ilce", "anne_baba"),
            "mesajbilgileri", List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                    "isim_soyisim","adres","dogum_yeri", "il_ilce", "anne_baba", "mesaj_boyutu", "mesaj_icerik_tipi"),
            "gprs", List.of("sira_no", "numara", "tip", "tarih", "sure", "imei", "kaynak_ip", "hedef_ip", "erisilen_sayfa", "gonderme_boyutu", "indirme_boyutu", "baz"),
            "wap", List.of("sira_no", "numara", "tip", "tarih", "sure", "imei", "kaynak_ip",
                    "hedef_ip", "erisilen_sayfa", "gonderme_boyutu", "indirme_boyutu", "baz"),
            "sthgorusme", List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                    "operator", "isim_soyisim","adres","dogum_yeri", "il_ilce", "anne_baba", "data_tip", "durum", "pin_no",
                    "basl_gateway", "sonl_gateway", "basl_santral", "sonl_santral")
    );

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate hanaJdbcTemplate;

    @Autowired
    private ExcelListesiRepository excelListesiRepository;

    private static final int BATCH_SIZE = 10000;
    private static final DateTimeFormatter INPUT_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static final DateTimeFormatter ALT_INPUT_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DONEM_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");
    private static final int THREAD_POOL_SIZE = Runtime.getRuntime().availableProcessors();
    private static final DataFormatter DATA_FORMATTER = new DataFormatter();
    private static final String MISSING_VALUE = "kayıt bulunamadı";

    @Transactional(rollbackFor = Exception.class)
    public Long processExcelFiles(List<MultipartFile> baz, List<MultipartFile> karsiBaz, String fileName,
                                  Long excelFileId, String sicil, String role) throws Exception {
        if (baz == null || baz.isEmpty()) {
            throw new IllegalArgumentException("Baz dosyaları zorunludur.");
        }

        List<String> excelNames = new ArrayList<>();
        ExcelListesiModel excelListesi = saveOrUpdateExcelListesi(fileName, sicil, role, excelFileId, baz, karsiBaz, excelNames);

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        try {
            List<Runnable> tasks = new ArrayList<>();

            // Baz dosyaları için görevler
            for (MultipartFile file : baz) {
                tasks.add(() -> {
                    try {
                        processFile(file, "baz", excelListesi.getId(), excelNames);
                    } catch (Exception e) {
                        log.error("Baz dosyası işlenirken hata: {} - {}", file.getOriginalFilename(), e.getMessage());
                        throw new RuntimeException(e);
                    }
                });
            }

            // KarsiBaz dosyaları için görevler (opsiyonel)
            if (karsiBaz != null && !karsiBaz.isEmpty()) {
                for (MultipartFile file : karsiBaz) {
                    tasks.add(() -> {
                        try {
                            processFile(file, "karsiBaz", excelListesi.getId(), excelNames);
                        } catch (Exception e) {
                            log.error("KarsiBaz dosyası işlenirken hata: {} - {}", file.getOriginalFilename(), e.getMessage());
                            throw new RuntimeException(e);
                        }
                    });
                }
            }

            // Görevleri çalıştır
            for (Runnable task : tasks) {
                executor.submit(task);
            }

            // Tüm görevlerin tamamlanmasını bekle
            executor.shutdown();
            if (!executor.awaitTermination(1, TimeUnit.HOURS)) {
                throw new RuntimeException("Dosya işleme zaman aşımına uğradı");
            }

            return excelListesi.getId();
        } catch (Exception e) {
            executor.shutdownNow();
            throw new RuntimeException("Excel dosyaları işlenirken hata oluştu: " + e.getMessage(), e);
        }
    }

    private ExcelListesiModel saveOrUpdateExcelListesi(String fileName, String sicil, String role, Long excelFileId,
                                                       List<MultipartFile> baz, List<MultipartFile> karsiBaz, List<String> excelNames) throws Exception {
        String uniqueId = UUID.randomUUID().toString();

        for (MultipartFile file : baz) {
            excelNames.add(uniqueId + "--" + file.getOriginalFilename());
        }
        if (karsiBaz != null && !karsiBaz.isEmpty()) {
            for (MultipartFile file : karsiBaz) {
                excelNames.add(uniqueId + "--" + file.getOriginalFilename());
            }
        }

        ExcelListesiModel excelListesi;
        synchronized (this) { // Eşzamanlı kayıt işlemlerini senkronize et
            if (excelFileId == null || excelFileId == 0) {
                excelListesi = new ExcelListesiModel();
                excelListesi.setFileName(fileName);
                excelListesi.setUploadedBy(sicil);
                excelListesi.setUploadDate(new Date());
                excelListesi.setRole(role);
                excelListesi.setExcelNames(excelNames);
            } else {
                excelListesi = excelListesiRepository.findById(excelFileId)
                        .orElseThrow(() -> new RuntimeException("Excel dosyası bulunamadı: " + excelFileId));
                List<String> existingNames = excelListesi.getExcelNames();
                existingNames.addAll(excelNames);
                excelListesi.setExcelNames(existingNames);
            }
            return excelListesiRepository.save(excelListesi);
        }
    }

    private void processFile(MultipartFile file, String bazKaynak, Long excelFileId, List<String> excelNames)
            throws Exception {
        String fileName = file.getOriginalFilename().toLowerCase();
        Path tempFile = Files.createTempFile("excel_", fileName.endsWith(".xls") ? ".xls" : ".xlsx");
        try {
            file.transferTo(tempFile.toFile());
            try (FileInputStream fis = new FileInputStream(tempFile.toFile());
                 Workbook workbook = createWorkbook(fis, file.getOriginalFilename())) {
                String excelName = excelNames.stream().filter(name -> name.endsWith(file.getOriginalFilename())).findFirst().orElse("");
                if (fileName.endsWith(".xls")) {
                    processWorkbookXls(workbook, bazKaynak, excelFileId, excelName);
                } else {
                    processWorkbook(workbook, bazKaynak, excelFileId, excelName);
                }
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private Workbook createWorkbook(FileInputStream fis, String fileName) throws IOException {
        if (fileName.toLowerCase().endsWith(".xls")) {
            return new HSSFWorkbook(fis); // .xls için HSSFWorkbook
        } else if (fileName.toLowerCase().endsWith(".xlsx")) {
            return new XSSFWorkbook(fis); // .xlsx için XSSFWorkbook
        } else {
            throw new IllegalArgumentException("Desteklenmeyen dosya formatı: " + fileName);
        }
    }

    private void processWorkbook(Workbook workbook, String bazKaynak, Long excelFileId, String excelName)
            throws Exception {
        Map<String, List<List<String>>> dataMap = new HashMap<>();

        for (Sheet sheet : workbook) {
            String currentHeader = null;
            boolean isHeaderRow = false;

            for (Row row : sheet) {
                String firstCell = getCellValue(row.getCell(0));
                if (TABLE_HEADERS.contains(firstCell)) {
                    currentHeader = firstCell;
                    isHeaderRow = true;
                    continue;
                }

                if (isHeaderRow && currentHeader != null) {
                    isHeaderRow = false;
                    continue;
                }

                if (currentHeader != null && countNonEmptyCells(row) > 2) {
                    dataMap.computeIfAbsent(currentHeader, k -> new ArrayList<>()).add(
                            extractRowData(row, SECTION_TABLE.get(currentHeader)));
                }
            }
        }

        saveToDatabase(dataMap, bazKaynak, excelFileId, excelName);
    }

    private void processWorkbookXls(Workbook workbook, String bazKaynak, Long excelFileId, String excelName)
            throws Exception {
        Map<String, List<List<String>>> dataMap = new HashMap<>();

        for (Sheet sheet : workbook) {
            String currentHeader = null;
            boolean isHeaderRow = false;

            for (Row row : sheet) {
                String firstCell = getCellValue(row.getCell(0));
                if (TABLE_HEADERS.contains(firstCell)) {
                    currentHeader = firstCell;
                    isHeaderRow = true;
                    continue;
                }

                if (isHeaderRow && currentHeader != null) {
                    isHeaderRow = false;
                    continue;
                }

                if (currentHeader != null && countNonEmptyCells(row) > 2) {
                    dataMap.computeIfAbsent(currentHeader, k -> new ArrayList<>()).add(
                            extractRowDataXls(row, SECTION_TABLE.get(currentHeader)));
                }
            }
        }

        saveToDatabase(dataMap, bazKaynak, excelFileId, excelName);
    }

    private int countNonEmptyCells(Row row) {
        int count = 0;
        for (Cell cell : row) {
            if (cell != null && !getCellValue(cell).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private List<String> extractRowData(Row row, String tableName) {
        List<String> data = new ArrayList<>();
        List<String> columns = COLUMN_MAPPINGS.get(tableName);
        int maxColumns = columns.size();

        if (tableName.equals("gsmgorusme") || tableName.equals("gprs") || tableName.equals("wap")) {
            maxColumns = Math.min(maxColumns, 10);
        }

        for (int i = 0; i < maxColumns && i < row.getLastCellNum(); i++) {
            String value = getCellValue(row.getCell(i));
            data.add(value);
        }
        return data;
    }

    private List<String> extractRowDataXls(Row row, String tableName) {
        List<String> xlsColumns = XLS_MAPPINGS.get(tableName);
        Map<String, String> values = new HashMap<>();

        for (int i = 0; i < xlsColumns.size() && i < row.getLastCellNum(); i++) {
            String col = xlsColumns.get(i);
            String value = getCellValue(row.getCell(i));
            values.put(col, value);
        }

        List<String> data = new ArrayList<>();
        List<String> standardColumns = COLUMN_MAPPINGS.get(tableName);

        for (String col : standardColumns) {
            data.add(values.getOrDefault(col, MISSING_VALUE));
        }

        return data;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        String value;
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            value = DATA_FORMATTER.formatCellValue(cell);
        } else {
            switch (cell.getCellType()) {
                case STRING: value = cell.getStringCellValue(); break;
                case NUMERIC: value = String.valueOf(cell.getNumericCellValue()); break;
                case BOOLEAN: value = String.valueOf(cell.getBooleanCellValue()); break;
                default: value = "";
            }
        }
        return value;
    }

    private LocalDateTime parseTarih(String tarihStr) {
        try {
            return LocalDateTime.parse(tarihStr, INPUT_FORMATTER);
        } catch (DateTimeParseException e) {
            try {
                return LocalDateTime.parse(tarihStr, ALT_INPUT_FORMATTER);
            } catch (DateTimeParseException ex) {
                throw new RuntimeException("Invalid date format: " + tarihStr);
            }
        }
    }

    private Map<String, Map<String, Map<String, String>>> fetchCoordinatesFromHana(List<List<String>> rows, String tableName) {
        Map<String, Map<String, Map<String, String>>> coordinatesMap = new HashMap<>();
        List<String[]> batch = new ArrayList<>();
        int tarihIndex = tableName.equals("gsmgorusme") ? 4 : 3;
        int bazIndex = tableName.equals("gsmgorusme") ? 9 : tableName.equals("gprs") ? 9 : 11;

        for (List<String> row : rows) {
            if (bazIndex >= row.size()) {
                log.warn("bazIndex geçersiz: tablo={}, satır={}, bazIndex={}", tableName, row, bazIndex);
                continue;
            }
            String bazValue = row.get(bazIndex);
            String bazId = extractBazId(bazValue);
            String tarihStr = row.get(tarihIndex);
            if (!bazId.isEmpty() && !tarihStr.isEmpty()) {
                try {
                    LocalDateTime tarih = parseTarih(tarihStr);
                    String donem = tarih.format(DONEM_FORMATTER);
                    batch.add(new String[]{bazId, donem});
                } catch (Exception e) {
                    log.warn("Tarih formatı hatalı, satır atlanıyor: tarihStr={}, bazValue={}, hata={}", tarihStr, bazValue, e.getMessage());
                    continue;
                }
            }
        }

        for (int i = 0; i < batch.size(); i += BATCH_SIZE) {
            List<String[]> subBatch = batch.subList(i, Math.min(i + BATCH_SIZE, batch.size()));
            if (subBatch.isEmpty()) continue;

            String placeholders = subBatch.stream()
                    .map(x -> "(?, ?)")
                    .collect(Collectors.joining(","));
            String sql = "SELECT ID, DONEM, ENLEM, BOYLAM FROM CDRCGNAT.BAZ WHERE (ID, DONEM) IN (" + placeholders + ")";

            List<Object> params = new ArrayList<>();
            for (String[] pair : subBatch) {
                params.add(pair[0]);
                params.add(pair[1]);
            }

            try {
                hanaJdbcTemplate.query(sql, params.toArray(), rs -> {
                    String id = rs.getString("ID");
                    String donem = rs.getString("DONEM");
                    String enlem = rs.getString("ENLEM");
                    String boylam = rs.getString("BOYLAM");
                    coordinatesMap.computeIfAbsent(id, k -> new HashMap<>())
                            .put(donem, Map.of("enlem", enlem != null ? enlem : "NULL", "boylam", boylam != null ? boylam : "NULL"));
                });
            } catch (Exception e) {
                log.error("HANA sorgusu sırasında hata: sql={}, hata={}", sql, e.getMessage());
            }
        }

        return coordinatesMap;
    }


    private String cleanBazValue(String bazValue) {
        if (bazValue != null && !bazValue.isEmpty()) {
            // Enlem-boylam kısmını kaldır (örneğin, ", 41.0826-28.8018", ", 41.08,28.8", ", 41.08263456 - 28.801876543")
            // Regex: Virgül, isteğe bağlı boşluklar, sayı veya ondalıklı sayı, ayraç (tire, virgül veya boşluk), sayı veya ondalıklı sayı
            String regex = ",\\s*\\d*\\.?\\d*[,-]?\\s*\\d*\\.?\\d*";
            if (bazValue.matches(".*" + regex)) {
                int lastCommaIndex = bazValue.lastIndexOf(",");
                if (lastCommaIndex != -1) {
                    return bazValue.substring(0, lastCommaIndex).trim();
                }
            }
        }
        return bazValue;
    }


    private void saveToDatabase(Map<String, List<List<String>>> dataMap, String bazKaynak,
                                Long excelFileId, String excelName) throws Exception {
        try (Connection conn = dataSource.getConnection()) {
            BaseConnection baseConn = conn.unwrap(BaseConnection.class);
            CopyManager copyManager = new CopyManager(baseConn);

            for (Map.Entry<String, List<List<String>>> entry : dataMap.entrySet()) {
                String section = entry.getKey();
                String tableName = SECTION_TABLE.get(section);
                List<List<String>> rows = entry.getValue();

                if (rows.isEmpty()) continue;

                List<String> columns = new ArrayList<>();
                if (tableName.equals("gprs")) {
                    columns.addAll(List.of("sira_no", "numara", "tip", "tarih", "sure", "imei", "kaynak_ip",
                            "gonderme_boyutu", "indirme_boyutu", "baz", "excel_file_id", "baz_kaynak", "enlem",
                            "boylam", "baz_id", "excel_name"));
                } else if (tableName.equals("gsmgorusme")) {
                    columns.addAll(List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                            "isim_soyisim", "tc_kimlik_no", "imei", "baz", "excel_file_id", "baz_kaynak",
                            "enlem", "boylam", "baz_id", "durum", "excel_name"));
                } else if (tableName.equals("sabittelefongorusme")) {
                    columns.addAll(List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                            "isim_soyisim", "tc_kimlik_no", "excel_file_id", "baz_kaynak", "durum", "excel_name"));
                } else if (tableName.equals("uluslararasigorusme")) {
                    columns.addAll(List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                            "isim_soyisim", "tc_kimlik_no", "excel_file_id", "baz_kaynak", "durum", "excel_name"));
                } else if (tableName.equals("mesajbilgileri")) {
                    columns.addAll(List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                            "isim_soyisim", "tc_kimlik_no", "mesaj_boyutu", "mesaj_icerik_tipi",
                            "excel_file_id", "baz_kaynak", "excel_name"));
                } else if (tableName.equals("wap")) {
                    columns.addAll(List.of("sira_no", "numara", "tip", "tarih", "sure", "imei", "kaynak_ip",
                            "hedef_ip", "erisilen_sayfa", "gonderme_boyutu", "indirme_boyutu", "baz",
                            "excel_file_id", "baz_kaynak", "enlem", "boylam", "baz_id", "excel_name"));
                } else if (tableName.equals("sthgorusme")) {
                    columns.addAll(List.of("sira_no", "numara", "tip", "diger_numara", "tarih", "sure",
                            "operator", "isim_soyisim", "tc_kimlik_no", "data_tip", "durum", "pin_no",
                            "basl_gateway", "sonl_gateway", "basl_santral", "sonl_santral",
                            "excel_file_id", "baz_kaynak", "excel_name"));
                } else if (tableName.equals("abonebilgileri")) {
                    columns.addAll(List.of("sira_no", "numara", "durum", "ad", "soyad", "adres",
                            "dogum_tarihi", "dogum_yeri", "ilce", "il", "tc_kimlik_no", "anne_adi",
                            "baba_adi", "abone_sorgu_araligi", "abone_baslangic", "abone_bitis",
                            "operator", "excel_file_id", "baz_kaynak", "excel_name"));
                }

                String sql = String.format("COPY baz.%s (%s) FROM STDIN WITH (FORMAT CSV, DELIMITER ',', QUOTE '\"', ESCAPE '\"', NULL 'NULL')",
                        tableName, String.join(",", columns));

                Map<String, Map<String, Map<String, String>>> coordinatesMap = new HashMap<>();
                if (tableName.equals("gsmgorusme") || tableName.equals("gprs") || tableName.equals("wap")) {
                    coordinatesMap = fetchCoordinatesFromHana(rows, tableName);
                }

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                     PrintWriter writer = new PrintWriter(baos)) {
                    for (List<String> row : rows) {
                        List<String> fullRow = new ArrayList<>();
                        if (tableName.equals("gprs")) {
                            fullRow.add(row.get(0)); // sira_no
                            fullRow.add(row.get(1)); // numara
                            fullRow.add(row.get(2)); // tip
                            String tarihStr = row.get(3);
                            LocalDateTime tarih = parseTarih(tarihStr);
                            fullRow.add(tarih.format(INPUT_FORMATTER)); // tarih
                            fullRow.add(row.get(4)); // sure
                            fullRow.add(row.get(5)); // imei
                            fullRow.add(row.get(6)); // kaynak_ip
                            fullRow.add(row.get(7)); // gonderme_boyutu
                            fullRow.add(row.get(8)); // indirme_boyutu
                            fullRow.add(cleanBazValue(row.get(9)));  // baz
                        } else if (tableName.equals("gsmgorusme")) {
                            fullRow.add(row.get(0)); // sira_no
                            fullRow.add(row.get(1)); // numara
                            fullRow.add(row.get(2)); // tip
                            fullRow.add(row.get(3)); // diger_numara
                            String tarihStr = row.get(4);
                            LocalDateTime tarih = parseTarih(tarihStr);
                            fullRow.add(tarih.format(INPUT_FORMATTER)); // tarih
                            fullRow.add(row.get(5)); // sure
                            fullRow.add(row.get(6)); // isim_soyisim
                            fullRow.add(row.get(7)); // tc_kimlik_no
                            fullRow.add(row.get(8)); // imei
                            fullRow.add(cleanBazValue(row.get(9)));  // baz
                        } else if (tableName.equals("sabittelefongorusme")) {
                            fullRow.add(row.get(0)); // sira_no
                            fullRow.add(row.get(1)); // numara
                            fullRow.add(row.get(2)); // tip
                            fullRow.add(row.get(3)); // diger_numara
                            String tarihStr = row.get(4);
                            LocalDateTime tarih = parseTarih(tarihStr);
                            fullRow.add(tarih.format(INPUT_FORMATTER)); // tarih
                            fullRow.add(row.get(5)); // sure
                            fullRow.add(row.get(6)); // isim_soyisim
                            fullRow.add(row.get(7)); // tc_kimlik_no
                        } else if (tableName.equals("uluslararasigorusme")) {
                            fullRow.add(row.get(0)); // sira_no
                            fullRow.add(row.get(1)); // numara
                            fullRow.add(row.get(2)); // tip
                            fullRow.add(row.get(3)); // diger_numara
                            String tarihStr = row.get(4);
                            LocalDateTime tarih = parseTarih(tarihStr);
                            fullRow.add(tarih.format(INPUT_FORMATTER)); // tarih
                            fullRow.add(row.get(5)); // sure
                            fullRow.add(row.get(6)); // isim_soyisim
                            fullRow.add(row.get(7)); // tc_kimlik_no
                        } else if (tableName.equals("mesajbilgileri")) {
                            fullRow.add(row.get(0)); // sira_no
                            fullRow.add(row.get(1)); // numara
                            fullRow.add(row.get(2)); // tip
                            fullRow.add(row.get(3)); // diger_numara
                            String tarihStr = row.get(4);
                            LocalDateTime tarih = parseTarih(tarihStr);
                            fullRow.add(tarih.format(INPUT_FORMATTER)); // tarih
                            fullRow.add(row.get(5)); // sure
                            fullRow.add(row.get(6)); // isim_soyisim
                            fullRow.add(row.get(7)); // tc_kimlik_no
                            fullRow.add(row.get(8)); // mesaj_boyutu
                            fullRow.add(row.get(9)); // mesaj_icerik_tipi
                        } else if (tableName.equals("wap")) {
                            fullRow.add(row.get(0)); // sira_no
                            fullRow.add(row.get(1)); // numara
                            fullRow.add(row.get(2)); // tip
                            String tarihStr = row.get(3);
                            LocalDateTime tarih = parseTarih(tarihStr);
                            fullRow.add(tarih.format(INPUT_FORMATTER)); // tarih
                            fullRow.add(row.get(4)); // sure
                            fullRow.add(row.get(5)); // imei
                            fullRow.add(row.get(6)); // kaynak_ip
                            fullRow.add(row.get(7)); // hedef_ip
                            fullRow.add(row.get(8)); // erisilen_sayfa
                            fullRow.add(row.get(9)); // gonderme_boyutu
                            fullRow.add(row.get(10)); // indirme_boyutu
                            fullRow.add(cleanBazValue(row.get(11)));  // baz
                        } else if (tableName.equals("sthgorusme")) {
                            fullRow.add(row.get(0)); // sira_no
                            fullRow.add(row.get(1)); // numara
                            fullRow.add(row.get(2)); // tip
                            fullRow.add(row.get(3)); // diger_numara
                            String tarihStr = row.get(4);
                            LocalDateTime tarih = parseTarih(tarihStr);
                            fullRow.add(tarih.format(INPUT_FORMATTER)); // tarih
                            fullRow.add(row.get(5)); // sure
                            fullRow.add(row.get(6)); // operator
                            fullRow.add(row.get(7)); // isim_soyisim
                            fullRow.add(row.get(8)); // tc_kimlik_no
                            fullRow.add(row.get(9)); // data_tip
                            fullRow.add(row.get(10)); // durum
                            fullRow.add(row.get(11)); // pin_no
                            fullRow.add(row.get(12)); // basl_gateway
                            fullRow.add(row.get(13)); // sonl_gateway
                            fullRow.add(row.get(14)); // basl_santral
                            fullRow.add(row.get(15)); // sonl_santral
                        } else if (tableName.equals("abonebilgileri")) {
                            fullRow.add(row.get(0)); // sira_no
                            fullRow.add(row.get(1)); // numara
                            fullRow.add(row.get(2)); // durum
                            fullRow.add(row.get(3)); // ad
                            fullRow.add(row.get(4)); // soyad
                            fullRow.add(row.get(5)); // adres
                            fullRow.add(row.get(6)); // dogum_tarihi
                            fullRow.add(row.get(7)); // dogum_yeri
                            fullRow.add(row.get(8)); // ilce
                            fullRow.add(row.get(9)); // il
                            fullRow.add(row.get(10)); // tc_kimlik_no
                            fullRow.add(row.get(11)); // anne_adi
                            fullRow.add(row.get(12)); // baba_adi
                            fullRow.add(row.get(13)); // abone_sorgu_araligi
                            fullRow.add(row.get(14)); // abone_baslangic
                            fullRow.add(row.get(15)); // abone_bitis
                            fullRow.add(row.get(16)); // operator
                        }

                        fullRow.add(String.valueOf(excelFileId));
                        fullRow.add(bazKaynak);

                        if (tableName.equals("gsmgorusme") || tableName.equals("gprs") || tableName.equals("wap")) {
                            String bazValue = tableName.equals("gsmgorusme") ? row.get(9) :
                                    tableName.equals("gprs") ? row.get(9) : row.get(11);
                            String bazId = extractBazId(bazValue);
                            String tarihStr = tableName.equals("gsmgorusme") ? row.get(4) : row.get(3);
                            String enlem = "NULL";
                            String boylam = "NULL";

                            if (!bazId.isEmpty() && !tarihStr.isEmpty()) {
                                try {
                                    LocalDateTime tarih = parseTarih(tarihStr);
                                    String donem = tarih.format(DONEM_FORMATTER);
                                    Map<String, Map<String, String>> donemMap = coordinatesMap.get(bazId);
                                    if (donemMap != null) {
                                        Map<String, String> coords = donemMap.get(donem);
                                        if (coords != null) {
                                            enlem = coords.get("enlem");
                                            boylam = coords.get("boylam");
                                        }
                                    }
                                    log.debug("HANA koordinatları: bazId={}, donem={}, enlem={}, boylam={}", bazId, donem, enlem, boylam);
                                } catch (Exception e) {
                                    log.warn("Tarih formatı hatalı, satır atlanıyor: tarihStr={}, bazValue={}, hata={}", tarihStr, bazValue, e.getMessage());
                                }
                            }
                            fullRow.add(enlem);
                            fullRow.add(boylam);
                            fullRow.add(bazId);
                        }

                        if (tableName.equals("gsmgorusme") || tableName.equals("sabittelefongorusme") ||
                            tableName.equals("uluslararasigorusme")) {
                            fullRow.add(section.contains("CEVAPSIZ") ? "BAŞARISIZ" : "BAŞARILI");
                        }

                        fullRow.add(excelName);

                        if (fullRow.size() != columns.size()) {
                            log.error("Hatalı sütun sayısı: tablo={}, beklenen={}, bulunan={}, satır={}",
                                    tableName, columns.size(), fullRow.size(), fullRow);
                            throw new RuntimeException("Hatalı sütun sayısı: beklenen " + columns.size() + ", bulunan " + fullRow.size());
                        }

                        String csvLine = fullRow.stream().map(this::escapeCsv).collect(Collectors.joining(","));
                        log.debug("CSV satırı: tablo={}, satır={}", tableName, csvLine);
                        writer.println(csvLine);
                    }
                    writer.flush();

                    try (ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray())) {
                        copyManager.copyIn(sql, bais);
                    }
                }
            }
        }
    }

    private String extractBazId(String value) {
        if (value != null && !value.isEmpty() && value.contains(" - ") && value.indexOf(" - ") > 0) {
            String[] parts = value.split(" - ", 2);
            return parts.length > 0 ? parts[0] : "";
        }
        return "";
    }

    private String escapeCsv(String value) {
        if (value == null || value.equals("NULL")) return "NULL";
        String cleanedValue = value.replace("\r", "").replace("\n", " ").replace("\"", "\"\"");
        return "\"" + cleanedValue + "\"";
    }
}