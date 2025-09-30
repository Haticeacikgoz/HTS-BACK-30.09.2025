package com.siber.siberanaliz.repository.iban;

import com.siber.siberanaliz.model.iban.dto.DataEslestirmeDTO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.hibernate.Session;
import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;
import org.springframework.stereotype.Repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

@Repository
public class DataEslestirmeRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private static final String SCHEMA_NAME = "baz";

    @Transactional
    public void transferDataWithCopy(DataEslestirmeDTO sheetPairedData) {
        String dynamicTableName = SCHEMA_NAME + "." + sheetPairedData.getDynamicTableName();
        Map<String, String> mapping = sheetPairedData.getMapping();

        // CSV verisini mapping bilgisine göre oluştur
        String csvData = generateCsvData(dynamicTableName, mapping);

        // PostgreSQL COPY komutu ile veriyi aktar
        copyDataToDatabase(csvData);

        // Dinamik tabloyu sil
        dropDynamicTable(dynamicTableName);

        // Meta veriyi güncelle
        updateMetaTable(sheetPairedData.getDynamicTableName());
    }

    /**
     * Mapping bilgisine göre CSV verisini oluşturur.
     * Hedef sütun sırası sabittir:
     * [sicil, workspace_name, file_name, table_name,
     * sorgulanan_kisi_tckn_vkn, sorgulanan_kisi, karsi_taraf_tckn_vkn, karsi_taraf,
     * islemin_yonu, islem_tarihi, islem_tutari_tl,
     * sorgulanan_kisi_iban, sorgulanan_kisi_hesap_no,
     * karsi_taraf_iban, karsi_taraf_hesap_no]
     * <p>
     * İlk 4 meta sütun için dinamik tabloda aynı isimler varsayılır.
     * Diğer sütunlar için mapping: hedef kolon → dinamik tablo kolon.
     */
    private String generateCsvData(String tableName, Map<String, String> mapping) {
        // Hedef kolon sırası
        List<String> targetColumns = List.of("sicil", "workspace_name", "file_name", "table_name", "sorgulanan_kisi_tckn_vkn", "sorgulanan_kisi", "karsi_taraf_tckn_vkn", "karsi_taraf", "islemin_yonu", "islem_tarihi", "islem_tutari_tl", "sorgulanan_kisi_iban", "sorgulanan_kisi_hesap_no", "karsi_taraf_iban", "karsi_taraf_hesap_no", "islem_turu", "islem_aciklamasi");

        // SELECT sorgusunu mapping bilgisine göre oluşturuyoruz:
        // - İlk 4 kolon için direkt isimler kullanılır.
        // - Diğer kolonlar için mapping.get(hedefKolon) değeri kullanılır.
        StringBuilder selectClause = new StringBuilder();
        for (int i = 0; i < targetColumns.size(); i++) {
            String targetCol = targetColumns.get(i);
            String colExpression;
            if (i < 4) {
                colExpression = targetCol;
            } else {
                String dynamicCol = mapping.get(targetCol);
                if (dynamicCol == null || dynamicCol.isEmpty()) {
                    colExpression = "''";
                } else {
                    switch (targetCol) {
                        case "karsi_taraf_tckn_vkn":
                            String karsiTaraf = mapping.get("karsi_taraf");
                            colExpression = "CASE WHEN " + dynamicCol + " IS NULL OR " + dynamicCol + " = '' OR " + dynamicCol + " = '0' THEN " + karsiTaraf + " ELSE " + dynamicCol + " END";
                            break;
                        case "sorgulanan_kisi_iban":
                            String sorgulananHesapNo = mapping.get("sorgulanan_kisi_hesap_no");
                            colExpression = "CASE WHEN " + dynamicCol + " IS NULL OR " + dynamicCol + " = '' OR " + dynamicCol + " = '0' THEN " + sorgulananHesapNo + " ELSE " + dynamicCol + " END";
                            break;
                        case "karsi_taraf_iban":
                            String karsiHesapNo = mapping.get("karsi_taraf_hesap_no");
                            colExpression = "CASE WHEN " + dynamicCol + " IS NULL OR " + dynamicCol + " = '' OR " + dynamicCol + " = '0' THEN " + karsiHesapNo + " ELSE " + dynamicCol + " END";
                            break;
                        default:
                            colExpression = dynamicCol;
                    }
                }
            }
            // Alias kullanarak hedef kolon ismiyle çekelim
            selectClause.append(colExpression).append(" AS ").append(targetCol);
            if (i < targetColumns.size() - 1) {
                selectClause.append(", ");
            }
        }

        String sql = "SELECT " + selectClause.toString() + " FROM " + tableName;
        List<Object[]> rows = entityManager.createNativeQuery(sql).getResultList();

        StringBuilder csvData = new StringBuilder();
        // CSV başlığı
        csvData.append(String.join(",", targetColumns)).append("\n");

        for (Object[] row : rows) {
            String[] values = new String[targetColumns.size()];
            for (int i = 0; i < row.length; i++) {
                values[i] = escapeCsvValue(row[i] != null ? row[i].toString() : "");
            }
            csvData.append(String.join(",", values)).append("\n");
        }
        return csvData.toString();
    }


    private void copyDataToDatabase(String csvData) {
        Session session = entityManager.unwrap(Session.class);
        session.doWork(connection -> {
            try (BufferedReader reader = new BufferedReader(new StringReader(csvData))) {
                CopyManager copyManager = new CopyManager((BaseConnection) connection.unwrap(BaseConnection.class));
                String copySql = "COPY " + SCHEMA_NAME + ".hesap_hareketleri(sicil, workspace_name, file_name, table_name, " + "sorgulanan_kisi_tckn_vkn, sorgulanan_kisi, karsi_taraf_tckn_vkn, karsi_taraf, " + "islemin_yonu, islem_tarihi, islem_tutari_tl, sorgulanan_kisi_iban, " + "sorgulanan_kisi_hesap_no, karsi_taraf_iban, karsi_taraf_hesap_no, islem_turu, islem_aciklamasi) " + "FROM STDIN WITH (FORMAT csv, DELIMITER ',', NULL '', HEADER true)";
                copyManager.copyIn(copySql, reader);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private void dropDynamicTable(String tableName) {
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tableName).executeUpdate();
    }

    private void updateMetaTable(String tableName) {
        entityManager.createNativeQuery("UPDATE " + SCHEMA_NAME + ".kullanici_excel_listesi SET status = TRUE WHERE table_name = :tableName").setParameter("tableName", tableName).executeUpdate();
    }

    private String escapeCsvValue(String value) {
        if (value == null) return "";
        value = value.replace("\"", "\"\"");
        return value.contains(",") || value.contains("\n") || value.contains("\r") ? "\"" + value + "\"" : value;
    }
}
