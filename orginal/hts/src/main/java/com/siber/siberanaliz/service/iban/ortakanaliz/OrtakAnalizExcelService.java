package com.siber.siberanaliz.service.iban.ortakanaliz;

import com.siber.siberanaliz.model.iban.ortakanaliz.request.HesapOzetiRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;
import org.hibernate.ScrollMode;
import org.hibernate.ScrollableResults;
import org.hibernate.Session;
import org.hibernate.query.NativeQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.BufferedWriter;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.io.*;
import java.sql.Timestamp;

@Service("IbanOrtakAnalizExcelService")
@Transactional(readOnly = true)
public class OrtakAnalizExcelService {

    @Autowired
    private EntityManager entityManager;

    public void getOrtakHesapOzetiExcel(HesapOzetiRequest request, HttpServletResponse response) throws IOException {
        Logger logger = LoggerFactory.getLogger(getClass());

        // SQL inşası aynı (önceki kodunuzdaki sqlBuilder)
        StringBuilder sqlBuilder = new StringBuilder();
        sqlBuilder.append(String.format("""
        WITH kullanici_verisi AS (
            SELECT
                g.sicil,
                g.workspace_name,
                g.sorgulanan_kisi_tckn_vkn,
                g.sorgulanan_kisi,
                g.karsi_taraf_tckn_vkn,
                g.karsi_taraf,
                g.islemin_yonu,
                ( CASE
                    WHEN g.islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')
                    WHEN g.islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')
                    WHEN g.islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                        THEN TO_TIMESTAMP(g.islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')
                    WHEN g.islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                        THEN TO_TIMESTAMP(g.islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')
                    WHEN g.islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'
                        THEN TO_TIMESTAMP(translate(g.islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')
                    WHEN g.islem_tarihi ~ '^[0-9]{8}$'
                        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYYMMDD')
                    WHEN g.islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'
                        THEN DATE '1899-12-30' + g.islem_tarihi::NUMERIC * INTERVAL '1 day'
                    ELSE NULL
                END )::timestamp AS parsed_ts,
                CASE
                    WHEN trim(g.islem_tutari_tl) ~ '^-?[0-9]+(\\.[0-9]+)?$' THEN ABS(trim(g.islem_tutari_tl)::NUMERIC)
                    ELSE 0
                END AS tutar
            FROM baz.hesap_hareketleri g
            WHERE g.sicil = :sicil
                AND g.workspace_name = :workspaceName
                AND g.islemin_yonu = :isleminYonu
                AND g.islem_tarihi NOT IN ('', ' ')
        """));

        if (request.getTarih1() != null && request.getTarih2() != null) {
            sqlBuilder.append("""
                AND (
                    CASE
                        WHEN g.islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                            THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')
                        WHEN g.islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                            THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')
                        WHEN g.islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                            THEN TO_TIMESTAMP(g.islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')
                        WHEN g.islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                            THEN TO_TIMESTAMP(g.islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')
                        WHEN g.islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'
                            THEN TO_TIMESTAMP(translate(g.islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')
                        WHEN g.islem_tarihi ~ '^[0-9]{8}$'
                            THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYYMMDD')
                        WHEN g.islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'
                            THEN DATE '1899-12-30' + g.islem_tarihi::NUMERIC * INTERVAL '1 day'
                        ELSE NULL
                    END
                ) BETWEEN :tarih1 AND :tarih2
            """);
        }

        if (request.getIslemTuru() != null && !request.getIslemTuru().isEmpty()) {
            sqlBuilder.append(" AND islem_turu IN (:islemTuru) ");
        }

        sqlBuilder.append("""
         )
        SELECT
            sicil,
            workspace_name,
            sorgulanan_kisi_tckn_vkn,
            STRING_AGG(DISTINCT sorgulanan_kisi, ' - ') AS sorgulanan_kisi,
            karsi_taraf_tckn_vkn,
            STRING_AGG(DISTINCT karsi_taraf, ' - ') AS karsi_taraf,
            STRING_AGG(DISTINCT islemin_yonu, ' - ') AS islemin_yonu,
            MIN(parsed_ts) AS ilk_islem_tarihi,
            MAX(parsed_ts) AS son_islem_tarihi,
            COUNT(*) AS toplam_transfer_sayisi,
            SUM(tutar) AS toplam_transfer_tutari
         FROM kullanici_verisi
         GROUP BY sicil, workspace_name, sorgulanan_kisi_tckn_vkn, karsi_taraf_tckn_vkn
         HAVING SUM(tutar) >= :islemTutariTl
         ORDER BY toplam_transfer_tutari DESC, toplam_transfer_sayisi DESC
        """);

        String fullSql = sqlBuilder.toString();
        String sqlWithoutOrder = fullSql.substring(0, fullSql.lastIndexOf("ORDER BY"));
        String countSql = "SELECT COUNT(*) FROM (" + sqlWithoutOrder + ") AS sub";

        Query countQuery = entityManager.createNativeQuery(countSql);
        setQueryParameters(countQuery, request);
        long total = ((Number) countQuery.getSingleResult()).longValue();
        logger.info("Toplam satır sayısı: {}", total);

        int maxRowsPerFile = 1000000; // Excel sınırı için
        int numFiles = (int) Math.ceil((double) total / maxRowsPerFile);
        if (total == 0) numFiles = 1; // Boş dosya için

        String baseName = "hesap_ozeti";
        response.setContentType("application/gzip");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + baseName + ".tar.gz\"");

        OutputStream os = response.getOutputStream();
        GzipCompressorOutputStream gzos = new GzipCompressorOutputStream(os);
        TarArchiveOutputStream taos = new TarArchiveOutputStream(gzos);
        taos.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);

        Session session = entityManager.unwrap(Session.class);
        NativeQuery<?> hibQuery = session.createNativeQuery(fullSql);
        setQueryParameters(hibQuery, request);
        hibQuery.setFetchSize(10000);
        logger.info("Sorgu başlatılıyor: {}", fullSql);

        ScrollableResults sr = hibQuery.scroll(ScrollMode.FORWARD_ONLY);

        int fileIndex = 0;
        int rowCount = 0;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(baos, "UTF-8"), 8192);
        writer.write("\uFEFF"); // UTF-8 BOM
        writeHeader(writer);

        try {
            while (sr.next()) {
                if (rowCount >= maxRowsPerFile) {
                    writer.flush();
                    addCsvToTar(taos, baseName, fileIndex, baos.toByteArray());
                    logger.info("Dosya {} eklendi, satır sayısı: {}", fileIndex + 1, rowCount);

                    fileIndex++;
                    baos = new ByteArrayOutputStream();
                    writer = new BufferedWriter(new OutputStreamWriter(baos, "UTF-8"), 8192);
                    writer.write("\uFEFF"); // UTF-8 BOM
                    writeHeader(writer);
                    rowCount = 0;
                }
                writeCsvRow(writer, (Object[]) sr.get());
                rowCount++;
                if (rowCount % 100000 == 0) {
                    logger.info("Yazılan satır (dosya {}): {}", fileIndex + 1, rowCount);
                    writer.flush();
                }
            }

            writer.flush();
            addCsvToTar(taos, baseName, fileIndex, baos.toByteArray());
            logger.info("Dosya {} eklendi, satır sayısı: {}", fileIndex + 1, rowCount);
        } catch (Exception e) {
            logger.error("CSV yazma hatası, dosya: {}, satır: {}", fileIndex + 1, rowCount, e);
            throw new IOException("CSV yazma hatası: " + e.getMessage(), e);
        } finally {
            sr.close();
            writer.close();
            taos.finish();
            taos.close();
        }
    }

    private void addCsvToTar(TarArchiveOutputStream taos, String baseName, int fileIndex, byte[] csvBytes) throws IOException {
        TarArchiveEntry entry = new TarArchiveEntry(baseName + "_part" + (fileIndex + 1) + ".csv");
        entry.setSize(csvBytes.length);
        taos.putArchiveEntry(entry);
        taos.write(csvBytes);
        taos.closeArchiveEntry();
    }

    private void writeHeader(BufferedWriter writer) throws IOException {
        writer.write("Sicil;Workspace Name;Sorgulanan Kisi Tckn Vkn;Sorgulanan Kisi;Karsi Taraf Tckn Vkn;Karsi Taraf;Islemin Yonu;Ilk Islem Tarihi;Son Islem Tarihi;Toplam Transfer Sayisi;Toplam Transfer Tutari");
        writer.newLine();
    }

    private void writeCsvRow(BufferedWriter writer, Object[] row) throws IOException {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        DecimalFormat decimalFormat = new DecimalFormat("#,##0.00", new DecimalFormatSymbols(new Locale("tr", "TR")));

        StringBuilder sb = new StringBuilder();
        sb.append(escapeCsv(row[0] != null ? (String) row[0] : "")).append(";");
        sb.append(escapeCsv(row[1] != null ? (String) row[1] : "")).append(";");
        sb.append(escapeCsv(row[2] != null ? (String) row[2] : "")).append(";");
        sb.append(escapeCsv(row[3] != null ? (String) row[3] : "")).append(";");
        sb.append(escapeCsv(row[4] != null ? (String) row[4] : "")).append(";");
        sb.append(escapeCsv(row[5] != null ? (String) row[5] : "")).append(";");
        sb.append(escapeCsv(row[6] != null ? (String) row[6] : "")).append(";");
        sb.append(escapeCsv(row[7] != null ? dateFormat.format((Timestamp) row[7]) : "")).append(";");
        sb.append(escapeCsv(row[8] != null ? dateFormat.format((Timestamp) row[8]) : "")).append(";");
        sb.append(row[9] != null ? ((Number) row[9]).toString() : "0").append(";");
        sb.append(row[10] != null ? decimalFormat.format(((Number) row[10]).doubleValue()) : "0,00");
        writer.write(sb.toString());
        writer.newLine();
    }

    private String escapeCsv(String value) {
        if (value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private void setQueryParameters(Query query, HesapOzetiRequest request) {
        query.setParameter("sicil", request.getSicil());
        query.setParameter("workspaceName", request.getWorkspaceName());
        query.setParameter("isleminYonu", request.getIsleminYonu());
        query.setParameter("islemTutariTl", request.getIslemTutariTl());

        if (request.getTarih1() != null && request.getTarih2() != null) {
            query.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            query.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }

        if (request.getIslemTuru() != null && !request.getIslemTuru().isEmpty()) {
            query.setParameter("islemTuru", request.getIslemTuru());
        }
    }
}
