package com.siber.siberanaliz.writer;

import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.*;
import java.nio.file.Files;
import java.sql.Connection;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
public class DatabaseWriter {

    private final DataSource pgDs;
    private final NamedParameterJdbcTemplate pgNamed;
    private final JdbcTemplate hana;
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private final Map<String,File> csvFiles = new LinkedHashMap<>();
    private final Map<String,BufferedWriter> writers = new LinkedHashMap<>();

    // Başarılı/Başarısız bölümler
    private static final Set<String> BASARILI = Set.of(
            "GSM GÖRÜŞME SORGU SONUÇLARI",
            "SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI",
            "ULUSLARARASI GÖRÜŞME SORGU SONUÇLARI"
    );
    private static final Set<String> BASARISIZ = Set.of(
            "GSM CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI",
            "SABİT TELEFON CEVAPSIZ / BASARISIZ ÇAĞRI SORGU SONUÇLARI",
            "ULUSLARARASI CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI"
    );

    // Section → tablo adı (postgres)
    private static final Map<String,String> SECTION_TABLE = Map.ofEntries(
            Map.entry("ABONE BİLGİLERİ","abonebilgileri"),
            Map.entry("GSM GÖRÜŞME SORGU SONUÇLARI","gsmgorusme"),
            Map.entry("GSM CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI","gsmgorusme"),
            Map.entry("SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI","sabittelefongorusme"),
            Map.entry("SABİT TELEFON CEVAPSIZ / BASARISIZ ÇAĞRI SORGU SONUÇLARI","sabittelefongorusme"),
            Map.entry("ULUSLARARASI GÖRÜŞME SORGU SONUÇLARI","uluslararasigorusme"),
            Map.entry("ULUSLARARASI CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI","uluslararasigorusme"),
            Map.entry("MESAJ BİLGİLERİ (MMS ve SMS) SORGU SONUÇLARI","mesajbilgileri"),
            Map.entry("İNTERNET BAĞLANTI (GPRS) İLETİŞİM SORGU SONUÇLARI","gprs"),
            Map.entry("İNTERNET BAĞLANTI (WAP) İLETİŞİM SORGU SONUÇLARI","wap"),
            Map.entry("STH GÖRÜŞME SORGU SONUÇLARI","sthgorusme"),
            Map.entry("STH CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI","sthgorusme")
    );

    // Her section için kolon listesi (dataların sırası)
    private static final Map<String,List<String>> COPY_COLUMNS = new LinkedHashMap<>();
    static {
        COPY_COLUMNS.put("ABONE BİLGİLERİ", List.of(
                "sira_no","numara","durum","ad","soyad","adres","dogum_tarihi","dogum_yeri",
                "ilce","il","tc_kimlik_no","anne_adi","baba_adi","abone_sorgu_araligi",
                "abone_baslangic","abone_bitis","operator","excel_file_id","baz_kaynak","excel_name"
        ));
        COPY_COLUMNS.put("GSM GÖRÜŞME SORGU SONUÇLARI", List.of(
                "sira_no","numara","tip","diger_numara","tarih","sure","isim_soyisim",
                "tc_kimlik_no","imei","baz","excel_file_id","baz_kaynak",
                "enlem","boylam","baz_id","durum","excel_name"
        ));
        COPY_COLUMNS.put("GSM CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI",
                COPY_COLUMNS.get("GSM GÖRÜŞME SORGU SONUÇLARI"));
        COPY_COLUMNS.put("SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI", List.of(
                "sira_no","numara","tip","diger_numara","tarih","sure",
                "isim_soyisim","tc_kimlik_no","excel_file_id","baz_kaynak","durum","excel_name"
        ));
        COPY_COLUMNS.put("SABİT TELEFON CEVAPSIZ / BASARISIZ ÇAĞRI SORGU SONUÇLARI",
                COPY_COLUMNS.get("SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI"));
        COPY_COLUMNS.put("ULUSLARARASI GÖRÜŞME SORGU SONUÇLARI",
                COPY_COLUMNS.get("SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI"));
        COPY_COLUMNS.put("ULUSLARARASI CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI",
                COPY_COLUMNS.get("SABİT TELEFON GÖRÜŞME SORGU SONUÇLARI"));
        COPY_COLUMNS.put("MESAJ BİLGİLERİ (MMS ve SMS) SORGU SONUÇLARI", List.of(
                "sira_no","numara","tip","diger_numara","tarih","sure","isim_soyisim",
                "tc_kimlik_no","mesaj_boyutu","mesaj_icerik_tipi",
                "excel_file_id","baz_kaynak","excel_name"
        ));
        COPY_COLUMNS.put("İNTERNET BAĞLANTI (GPRS) İLETİŞİM SORGU SONUÇLARI", List.of(
                "sira_no","numara","tip","tarih","sure","imei","kaynak_ip",
                "gonderme_boyutu","indirme_boyutu","baz",
                "excel_file_id","baz_kaynak","enlem","boylam","baz_id","excel_name"
        ));
        COPY_COLUMNS.put("İNTERNET BAĞLANTI (WAP) İLETİŞİM SORGU SONUÇLARI", List.of(
                "sira_no","numara","tip","tarih","sure","imei","kaynak_ip",
                "hedef_ip","erisilen_sayfa","gonderme_boyutu","indirme_boyutu","baz",
                "excel_file_id","baz_kaynak","enlem","boylam","baz_id","excel_name"
        ));
        COPY_COLUMNS.put("STH GÖRÜŞME SORGU SONUÇLARI", List.of(
                "sira_no","numara","tip","diger_numara","tarih","sure","operator",
                "isim_soyisim","tc_kimlik_no","data_tip","durum","pin_no",
                "basl_gateway","sonl_gateway","basl_santral","sonl_santral",
                "excel_file_id","baz_kaynak","excel_name"
        ));
        COPY_COLUMNS.put("STH CEVAPSIZ / BAŞARISIZ ÇAĞRI SORGU SONUÇLARI",
                COPY_COLUMNS.get("STH GÖRÜŞME SORGU SONUÇLARI"));
    }

    public DatabaseWriter(
            @Qualifier("postgresDataSource") DataSource pgDs,
            @Qualifier("hanaJdbcTemplate") JdbcTemplate hana
    ) {
        this.pgDs = pgDs;
        this.pgNamed = new NamedParameterJdbcTemplate(pgDs);
        this.hana = hana;
    }

    /** baz.excellistesi upsert (Postgres) **/
    public Long upsertExcelList(
            Long excelFileId,
            String fileName,
            String sicil,
            String role,
            List<String> excelNames
    ) {
        if (excelFileId != null) {
            Integer cnt = pgNamed.queryForObject(
                    "SELECT count(*) FROM baz.excellistesi WHERE id=:id",
                    Map.of("id", excelFileId),
                    Integer.class
            );
            if (cnt != null && cnt > 0) {
                List<String> existing = pgNamed.queryForObject(
                        "SELECT excel_names FROM baz.excellistesi WHERE id=:id",
                        Map.of("id", excelFileId),
                        List.class
                );
                var merged = new ArrayList<>(existing);
                merged.addAll(excelNames);
                pgNamed.update(
                        "UPDATE baz.excellistesi SET excel_names=:names WHERE id=:id",
                        new MapSqlParameterSource()
                                .addValue("names", merged.toArray(new String[0]))
                                .addValue("id", excelFileId)
                );
                return excelFileId;
            }
        }
        var params = new MapSqlParameterSource()
                .addValue("fileName",   fileName)
                .addValue("uploadedBy", sicil)
                .addValue("role",       role)
                .addValue("names",      excelNames.toArray(new String[0]));
        return pgNamed.queryForObject(
                "INSERT INTO baz.excellistesi(file_name,uploaded_by,role,excel_names) " +
                        "VALUES(:fileName,:uploadedBy,:role,:names) RETURNING id",
                params,
                Long.class
        );
    }

    /** CSV batch hazırlık **/
    public void beginBatch() {
        writers.values().forEach(w -> { try { w.close(); } catch(IOException ignored){} });
        writers.clear();
        csvFiles.values().forEach(File::delete);
        csvFiles.clear();
    }

    /** Her row’u geçici CSV’e ekle **/
    public void appendRowCsv(
            Long recordId,
            String source,
            String excelName,
            String section,
            Map<String,String> data
    ) throws IOException {
        BufferedWriter bw = writers.computeIfAbsent(section, sec -> {
            try {
                File tmp = Files.createTempFile("bulk_"+sec.replaceAll("\\W","_"),".csv").toFile();
                csvFiles.put(sec, tmp);
                BufferedWriter w = new BufferedWriter(new FileWriter(tmp));
                w.write(String.join(",", COPY_COLUMNS.get(sec)));
                w.newLine();
                return w;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });

        List<String> vals = new ArrayList<>();
        for (String col : COPY_COLUMNS.get(section)) {
            String v;
            switch (col) {
                case "excel_file_id": v = recordId.toString(); break;
                case "baz_kaynak":    v = source;            break;
                case "excel_name":    v = excelName;         break;
                case "durum":
                    if (BASARILI.contains(section))   v = "BAŞARILI";
                    else if (BASARISIZ.contains(section)) v = "BAŞARISIZ";
                    else v = data.getOrDefault(col,"");
                    break;
                case "baz_id":
                    String raw = data.get("baz");
                    v = (raw!=null && raw.contains(" - "))
                            ? raw.split(" - ")[0]
                            : Optional.ofNullable(raw).orElse("");
                    break;
                case "enlem": case "boylam":
                    String bz = data.get("baz");
                    String bid = (bz!=null && bz.contains(" - "))
                            ? bz.split(" - ")[0] : bz;
                    YearMonth ym = YearMonth.parse(data.get("tarih"), fmt);
                    Map<String,Object> ll = hana.queryForMap(
                            "SELECT ENLEM, BOYLAM FROM BAZ WHERE ID = ? AND DONEM = ?",
                            bid, ym.format(DateTimeFormatter.ofPattern("yyyyMM"))
                    );
                    v = ll.getOrDefault(col.toUpperCase(), "").toString();
                    break;
                default:
                    v = data.getOrDefault(col, "");
            }
            vals.add(csvEscape(v));
        }
        bw.write(String.join(",", vals));
        bw.newLine();
    }

    /** Tüm CSV’leri COPY ile Postgres’e yolla **/
    public void executeCopyAll() throws Exception {
        // tüm açılmış writer'ları kapat
        writers.values().forEach(w -> { try { w.close(); } catch(IOException ignored){} });

        try (Connection conn = pgDs.getConnection()) {
            BaseConnection pg = conn.unwrap(BaseConnection.class);
            CopyManager cm = new CopyManager(pg);

            for (var e : csvFiles.entrySet()) {
                String section = e.getKey();
                File f         = e.getValue();
                String table   = "baz." + SECTION_TABLE.get(section);
                String cols    = String.join(",", COPY_COLUMNS.get(section));
                String sql     = "COPY " + table + "(" + cols + ") FROM STDIN WITH CSV HEADER";

                try (Reader r = new FileReader(f)) {
                    cm.copyIn(sql, r);
                }
                f.delete();
            }
        }
    }

    private static String csvEscape(String s) {
        if (s == null) return "";
        String noNl = s.replaceAll("[\r\n]+"," ");
        String esc  = noNl.replace("\"","\"\"");
        return "\"" + esc + "\"";
    }
}