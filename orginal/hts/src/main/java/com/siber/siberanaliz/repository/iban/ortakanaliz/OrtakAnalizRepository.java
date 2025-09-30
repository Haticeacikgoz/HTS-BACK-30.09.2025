package com.siber.siberanaliz.repository.iban.ortakanaliz;

import com.siber.siberanaliz.model.iban.ortakanaliz.AralarindaOrtaklikModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.KarsiTarafOrtaklikModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.OrtaklikGraphModel;
import com.siber.siberanaliz.model.iban.ortakanaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.ortakanaliz.request.IslemAciklamaAramaRequest;
import com.siber.siberanaliz.model.iban.tekilanaliz.AramaSonucuModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiDetayModel;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Repository("IbanOrtakAnalizRepository")
public class OrtakAnalizRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public List<Map<String, Object>> getOrtakIcmal(String sicil, String workspaceName) {
        // 1. Önce distinct islemin_yonu kolonlarını al
        List<String> yonler = entityManager.createNativeQuery("""
                            SELECT DISTINCT islemin_yonu
                            FROM baz.hesap_hareketleri
                            WHERE 
                                sicil = :sicil AND 
                                workspace_name = :workspace AND 
                                islemin_yonu IS NOT NULL AND
                                islemin_yonu <> '' AND
                                islemin_yonu <> 'NULL' AND
                                REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                        """)
                .setParameter("sicil", sicil)
                .setParameter("workspace", workspaceName)
                .getResultList();

        // 2. Dinamik kolonları oluştur
        StringBuilder dynamicColumns = new StringBuilder();
        for (String yon : yonler) {
            String key = yon.toLowerCase().replace(" ", "_");
            dynamicColumns.append(String.format("""
                        , SUM(CASE
                                WHEN islemin_yonu = '%s' AND REPLACE(islem_tutari_tl, ',', '.') ~ '^[-+]?[0-9]+(\\.[0-9]+)?$'
                                THEN ABS(REPLACE(islem_tutari_tl, ',', '.')::numeric)
                                ELSE 0
                            END) AS toplam_%s
                        , COUNT(CASE WHEN islemin_yonu = '%s' THEN 1 END) AS islem_sayisi_%s
                        , COUNT(DISTINCT CASE WHEN islemin_yonu = '%s' THEN karsi_taraf_tckn_vkn END) AS farkli_sahis_%s
                    """, yon, key, yon, key, yon, key));
        }


        // 3. Tam SELECT sorgusunu hazırla
        String finalSql = String.format("""
                    SELECT 
                        sorgulanan_kisi_tckn_vkn,
                        STRING_AGG(DISTINCT sorgulanan_kisi, ' - ') AS sorgulanan_kisi_adlar
                        %s
                    FROM baz.hesap_hareketleri
                    WHERE 
                        sicil = :sicil AND 
                        workspace_name = :workspace AND 
                        REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                    GROUP BY sorgulanan_kisi_tckn_vkn
                    ORDER BY sorgulanan_kisi_tckn_vkn
                """, dynamicColumns.toString());

        // 4. Query'yi çalıştır ve sonucu Tuple olarak al
        Query query = entityManager.createNativeQuery(finalSql, Tuple.class)
                .setParameter("sicil", sicil)
                .setParameter("workspace", workspaceName);

        List<Tuple> tuples = query.getResultList();
        List<Map<String, Object>> result = new ArrayList<>();

        for (Tuple tuple : tuples) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (TupleElement<?> element : tuple.getElements()) {
                row.put(element.getAlias(), tuple.get(element));
            }
            result.add(row);
        }

        return result;
    }

    public List<String> getOrtakIsleminYonu(String sicil, String workspaceName) {
        String sql = String.format("""
                SELECT DISTINCT islemin_yonu FROM baz.hesap_hareketleri g
                  WHERE g.sicil = :sicil 
                    AND g.workspace_name = :workspaceName
                    AND g.islem_tarihi NOT IN ('', ' ')
                    AND islemin_yonu IS NOT NULL\s
                    AND islemin_yonu <> ''\s
                    AND islemin_yonu <> 'NULL'\s
                    AND REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                """);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("sicil", sicil);
        query.setParameter("workspaceName", workspaceName);

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    public List<String> getOrtakIsleminTuru(String sicil, String workspaceName) {
        String sql = String.format("""
                SELECT DISTINCT islem_turu FROM baz.hesap_hareketleri g
                  WHERE g.sicil = :sicil 
                    AND g.workspace_name = :workspaceName
                    AND g.islem_tarihi NOT IN ('', ' ')
                    AND islem_turu IS NOT NULL\s
                    AND islem_turu <> ''\s
                    AND islem_turu <> 'NULL'\s
                    AND REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                """);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("sicil", sicil);
        query.setParameter("workspaceName", workspaceName);

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    public List<HesapOzetiDetayModel> getOrtakHesapOzetiDetay(HesapOzetiRequest request) {
        StringBuilder sqlBuilder = new StringBuilder();
        sqlBuilder.append(String.format("""
                    SELECT
                        sicil,
                        workspace_name,
                        sorgulanan_kisi_tckn_vkn,
                        sorgulanan_kisi,
                        karsi_taraf_tckn_vkn,
                        karsi_taraf,
                        islemin_yonu,
                        (
                          CASE
                            WHEN islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'
                              THEN TO_TIMESTAMP(translate(islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')
                            WHEN islem_tarihi ~ '^[0-9]{8}$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYYMMDD')
                            WHEN islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'
                              THEN DATE '1899-12-30' + islem_tarihi::NUMERIC * INTERVAL '1 day'
                            ELSE NULL
                          END
                        )::text AS parsed_ts,
                        REPLACE(islem_tutari_tl, '-', '') AS islem_tutari_tl,
                        sorgulanan_kisi_iban,
                        sorgulanan_kisi_hesap_no,
                        karsi_taraf_iban,
                        karsi_taraf_hesap_no,
                        islem_turu,
                        islem_aciklamasi
                    FROM baz.hesap_hareketleri
                    WHERE sicil = :sicil
                      AND workspace_name = :workspaceName
                      AND islemin_yonu = :isleminYonu
                      AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
                      AND (
                        (:karsiTarafTcknVkn = '' AND (karsi_taraf_tckn_vkn IS NULL OR karsi_taraf_tckn_vkn = ''))
                        OR
                        (:karsiTarafTcknVkn != '' AND karsi_taraf_tckn_vkn = :karsiTarafTcknVkn)
                      )
                      AND islem_tarihi NOT IN ('', ' ')
                """));
        if (request.getTarih1() != null && request.getTarih2() != null) {
            sqlBuilder.append("""
                        AND (
                            CASE
                                WHEN islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                                    THEN TO_TIMESTAMP(islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')
                                WHEN islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                                    THEN TO_TIMESTAMP(islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')
                                WHEN islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                                    THEN TO_TIMESTAMP(islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')
                                WHEN islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                                    THEN TO_TIMESTAMP(islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')
                                WHEN islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'
                                    THEN TO_TIMESTAMP(translate(islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')
                                WHEN islem_tarihi ~ '^[0-9]{8}$'
                                    THEN TO_TIMESTAMP(islem_tarihi, 'YYYYMMDD')
                                WHEN islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'
                                    THEN DATE '1899-12-30' + islem_tarihi::NUMERIC * INTERVAL '1 day'
                                ELSE NULL
                            END
                        ) BETWEEN :tarih1 AND :tarih2
                    """);
        }

        if (request.getIslemTuru() != null && !request.getIslemTuru().isEmpty()) {
            sqlBuilder.append(" AND islem_turu IN (:islemTuru) ");
        }

        sqlBuilder.append("""
                 ORDER BY islem_tutari_tl
                """);

        Query nativeQuery = entityManager.createNativeQuery(sqlBuilder.toString());

        nativeQuery.setParameter("sicil", request.getSicil());
        nativeQuery.setParameter("workspaceName", request.getWorkspaceName());
        nativeQuery.setParameter("isleminYonu", request.getIsleminYonu());
        nativeQuery.setParameter("sorgulananKisiTcknVkn", request.getSorgulananKisiTcknVkn());
        nativeQuery.setParameter("karsiTarafTcknVkn", request.getKarsiTarafTcknVkn());

        if (request.getTarih1() != null && request.getTarih2() != null) {
            nativeQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            nativeQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }

        if (request.getIslemTuru() != null && !request.getIslemTuru().isEmpty()) {
            nativeQuery.setParameter("islemTuru", request.getIslemTuru());
        }

        @SuppressWarnings("unchecked")
        List<Object[]> rows = nativeQuery.getResultList();

        return rows.stream().map(r -> new HesapOzetiDetayModel(
                (String) r[0], // sicil
                (String) r[1], // workspaceName
                (String) r[2], // sorgulananKisiTcknVkn
                (String) r[3], // sorgulananKisi
                (String) r[4], // karsiTarafTcknVkn
                (String) r[5], // karsiTaraf
                (String) r[6], // isleminYonu
                (String) r[7], // islemTarihi
                (String) r[8], // islemTutariTl
                (String) r[9], // sorgulananKisiIban
                (String) r[10], // sorgulananKisiHesapNo
                (String) r[11], // karsiTarafIban
                (String) r[12], // karsiTarafHesapNo
                (String) r[13], // islemTuru
                (String) r[14] // islemAciklamasi
        )).toList();
    }

    public List<AramaSonucuModel> getOrtakIslemAciklamaArama(IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
        List<String> keywords = islemAciklamaAramaRequest.getKeywords();

        if (keywords == null || keywords.isEmpty()) {
            return List.of();
        }

        // ILIKE koşulları oluştur: Her kelime için ILIKE '%kelime%'
        String ilikeConditions = keywords.stream()
                .map(k -> "islem_aciklamasi ILIKE '%" + k.replace("'", "''") + "%'")  // SQL injection önleme
                .collect(Collectors.joining(" OR "));

        // Eşleşen kelime için CASE clause (mevcut haliyle koru, ama ILIKE ile tutarlı olsun)
        String caseClause = keywords.stream()
                .map(k -> "WHEN islem_aciklamasi ILIKE '%" + k.replace("'", "''") + "%' THEN '" + k + "'")
                .collect(Collectors.joining(" "));

        String sql = String.format("""
                SELECT
                    sicil,
                    CASE %s ELSE NULL END AS eslesen_kelime,
                    workspace_name,
                    sorgulanan_kisi_tckn_vkn,
                    sorgulanan_kisi,
                    karsi_taraf_tckn_vkn,
                    karsi_taraf,
                    islemin_yonu,
                    (
                      CASE
                        WHEN islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                          THEN TO_TIMESTAMP(islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')
                        WHEN islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                          THEN TO_TIMESTAMP(islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')
                        WHEN islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                          THEN TO_TIMESTAMP(islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')
                        WHEN islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                          THEN TO_TIMESTAMP(islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')
                        WHEN islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'
                          THEN TO_TIMESTAMP(translate(islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')
                        WHEN islem_tarihi ~ '^[0-9]{8}$'
                          THEN TO_TIMESTAMP(islem_tarihi, 'YYYYMMDD')
                        WHEN islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'
                          THEN DATE '1899-12-30' + islem_tarihi::NUMERIC * INTERVAL '1 day'
                        ELSE NULL
                      END
                    )::text AS parsed_ts,
                    REPLACE(islem_tutari_tl, '-', '') AS islem_tutari_tl,
                    sorgulanan_kisi_iban,
                    sorgulanan_kisi_hesap_no,
                    karsi_taraf_iban,
                    karsi_taraf_hesap_no,
                    islem_turu,
                    islem_aciklamasi
                FROM baz.hesap_hareketleri
                WHERE (%s)  -- ILIKE koşulları buraya
                  AND sicil = :sicil
                  AND workspace_name = :workspaceName
            """, caseClause, ilikeConditions);

        Query nativeQuery = entityManager.createNativeQuery(sql);

        nativeQuery.setParameter("sicil", islemAciklamaAramaRequest.getSicil());
        nativeQuery.setParameter("workspaceName", islemAciklamaAramaRequest.getWorkspaceName());

        @SuppressWarnings("unchecked")
        List<Object[]> rows = nativeQuery.getResultList();

        return rows.stream().map(r -> new AramaSonucuModel(
                (String) r[0], // sicil
                (String) r[1], // eslesen_kelime
                (String) r[2], // workspaceName
                (String) r[3], // sorgulananKisiTcknVkn
                (String) r[4], // sorgulananKisi
                (String) r[5], // karsiTarafTcknVkn
                (String) r[6], // karsiTaraf
                (String) r[7], // isleminYonu
                (String) r[8], // islemTarihi
                (String) r[9], // islemTutariTl
                (String) r[10], // sorgulananKisiIban
                (String) r[11], // sorgulananKisiHesapNo
                (String) r[12], // karsiTarafIban
                (String) r[13], // karsiTarafHesapNo
                (String) r[14], // islemTuru
                (String) r[15]  // islemAciklamasi
        )).toList();
    }

    @Transactional
    public List<AralarindaOrtaklikModel> getAralarindaOrtaklik(String sicil, String workspaceName, String isleminYonu) {
        // 1. Drop temp table (varsa)
        entityManager.createNativeQuery("DROP TABLE IF EXISTS tmp_alt_tckn").executeUpdate();

        // 2. Create temp table
        entityManager.createNativeQuery("""
                        CREATE TEMP TABLE tmp_alt_tckn AS
                        SELECT DISTINCT sorgulanan_kisi_tckn_vkn
                        FROM baz.hesap_hareketleri
                        WHERE sicil = :sicil
                          AND workspace_name = :workspaceName
                          AND sorgulanan_kisi_tckn_vkn IS NOT NULL
                          AND islemin_yonu = :isleminYonu
                        """)
                .setParameter("sicil", sicil)
                .setParameter("workspaceName", workspaceName)
                .setParameter("isleminYonu", isleminYonu)
                .executeUpdate();

        // 3. Asıl sorguyu çalıştır
        String mainSql = """
                    SELECT
                        h1.sorgulanan_kisi_tckn_vkn AS sorgulanan_kisi_tckn_vkn,
                        STRING_AGG(DISTINCT h1.karsi_taraf_tckn_vkn, ', ') AS diger_tckn_vkn,
                        COUNT(*) AS islem_sayisi,
                        COALESCE(SUM(CASE
                            WHEN h1.islem_tutari_tl ~ '^-?[0-9]+(\\.[0-9]+)?$'
                            THEN ABS(h1.islem_tutari_tl::numeric)
                            ELSE 0
                        END), 0) AS toplam_tutar
                    FROM baz.hesap_hareketleri h1
                    JOIN tmp_alt_tckn alt ON h1.karsi_taraf_tckn_vkn = alt.sorgulanan_kisi_tckn_vkn
                    WHERE h1.sicil = :sicil
                      AND h1.workspace_name = :workspaceName
                      AND islemin_yonu = :isleminYonu
                      AND h1.sorgulanan_kisi_tckn_vkn IS NOT NULL
                      AND h1.karsi_taraf_tckn_vkn IS NOT NULL
                    GROUP BY h1.sorgulanan_kisi_tckn_vkn
                    ORDER BY islem_sayisi DESC, toplam_tutar DESC
                """;

        Query query = entityManager.createNativeQuery(mainSql);
        query.setParameter("sicil", sicil);
        query.setParameter("workspaceName", workspaceName);
        query.setParameter("isleminYonu", isleminYonu);

        List<Object[]> rawResults = query.getResultList();

        // 4. Mapping işlemi
        return rawResults.stream().map(row -> {
            AralarindaOrtaklikModel model = new AralarindaOrtaklikModel();
            model.setSorgulananKisiTcknVkn((String) row[0]);
            model.setDigerTcknVkn((String) row[1]);
            model.setIslemSayisi(((Number) row[2]).intValue());
            model.setToplamTutar(((Number) row[3]).doubleValue());
            return model;
        }).toList();
    }

    public List<HesapOzetiDetayModel> getTopluAralarindaOrtaklikDetay(String sicil, String workspaceName, String isleminYonu, String sorgulananKisiTcknVkn, List<String> karsiTarafTcknVkn) {
        String sql = String.format("""
                    SELECT
                        sicil,
                        workspace_name,
                        sorgulanan_kisi_tckn_vkn,
                        sorgulanan_kisi,
                        karsi_taraf_tckn_vkn,
                        karsi_taraf,
                        islemin_yonu,
                        (
                          CASE
                            WHEN islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'
                              THEN TO_TIMESTAMP(translate(islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')
                            WHEN islem_tarihi ~ '^[0-9]{8}$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYYMMDD')
                            WHEN islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'
                              THEN DATE '1899-12-30' + islem_tarihi::NUMERIC * INTERVAL '1 day'
                            ELSE NULL
                          END
                        )::text AS parsed_ts,
                        REPLACE(islem_tutari_tl, '-', '') AS islem_tutari_tl,
                        sorgulanan_kisi_iban,
                        sorgulanan_kisi_hesap_no,
                        karsi_taraf_iban,
                        karsi_taraf_hesap_no,
                        islem_turu,
                        islem_aciklamasi
                    FROM baz.hesap_hareketleri
                    WHERE sicil = :sicil
                      AND workspace_name = :workspaceName
                      AND islemin_yonu = :isleminYonu
                      AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
                      AND karsi_taraf_tckn_vkn IN (:karsiTarafTcknVkn)
                      AND islem_tarihi NOT IN ('', ' ')
                """);

        Query nativeQuery = entityManager.createNativeQuery(sql);

        nativeQuery.setParameter("sicil", sicil);
        nativeQuery.setParameter("workspaceName", workspaceName);
        nativeQuery.setParameter("isleminYonu", isleminYonu);
        nativeQuery.setParameter("sorgulananKisiTcknVkn", sorgulananKisiTcknVkn);
        nativeQuery.setParameter("karsiTarafTcknVkn", karsiTarafTcknVkn);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = nativeQuery.getResultList();

        return rows.stream().map(r -> new HesapOzetiDetayModel(
                (String) r[0], // sicil
                (String) r[1], // workspaceName
                (String) r[2], // sorgulananKisiTcknVkn
                (String) r[3], // sorgulananKisi
                (String) r[4], // karsiTarafTcknVkn
                (String) r[5], // karsiTaraf
                (String) r[6], // isleminYonu
                (String) r[7], // islemTarihi
                (String) r[8], // islemTutariTl
                (String) r[9], // sorgulananKisiIban
                (String) r[10], // sorgulananKisiHesapNo
                (String) r[11], // karsiTarafIban
                (String) r[12], // karsiTarafHesapNo
                (String) r[13], // islemTuru
                (String) r[14] // islemAciklamasi
        )).toList();
    }

    public List<OrtaklikGraphModel> getTopluAralarindaOrtaklikGraph(String sicil, String workspaceName, String isleminYonu, String sorgulananKisiTcknVkn, List<String> karsiTarafTcknVkn) {
        String sql = String.format("""
                    SELECT
                      h.sorgulanan_kisi_tckn_vkn AS gonderen,
                      h.karsi_taraf_tckn_vkn AS alici,
                      h.islemin_yonu,
                      COUNT(*) AS islem_sayisi,
                      COALESCE(SUM(CASE
                          WHEN h.islem_tutari_tl ~ '^-?[0-9]+(\\.[0-9]+)?$'
                          THEN ABS(h.islem_tutari_tl::numeric)
                          ELSE 0
                      END), 0) AS toplam_tutar
                    FROM baz.hesap_hareketleri h
                    WHERE h.sicil = :sicil
                      AND h.workspace_name = :workspaceName
                      AND h.islemin_yonu = :isleminYonu
                      AND h.sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
                      AND h.karsi_taraf_tckn_vkn IN (:karsiTarafTcknVkn)
                    GROUP BY h.sorgulanan_kisi_tckn_vkn, h.karsi_taraf_tckn_vkn, h.islemin_yonu
                    ORDER BY islem_sayisi DESC, toplam_tutar DESC;
                """);

        Query nativeQuery = entityManager.createNativeQuery(sql);

        nativeQuery.setParameter("sicil", sicil);
        nativeQuery.setParameter("workspaceName", workspaceName);
        nativeQuery.setParameter("isleminYonu", isleminYonu);
        nativeQuery.setParameter("sorgulananKisiTcknVkn", sorgulananKisiTcknVkn);
        nativeQuery.setParameter("karsiTarafTcknVkn", karsiTarafTcknVkn);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = nativeQuery.getResultList();

        return rows.stream().map(row -> {
            OrtaklikGraphModel model = new OrtaklikGraphModel();
            model.setGonderen((String) row[0]);
            model.setAlici((String) row[1]);
            model.setIsleminYonu((String) row[2]);
            model.setIslemSayisi(((Number) row[3]).intValue());
            model.setToplamTutar(((Number) row[4]).doubleValue());
            return model;
        }).toList();
    }

    public List<KarsiTarafOrtaklikModel> getKarsiTarafOrtaklik(String sicil, String workspaceName, String isleminYonu) {
        String sql = """
                    SELECT
                      karsi_taraf_tckn_vkn AS ortak_tckn_vkn,
                      COUNT(*) AS toplam_islem_sayisi,
                      COALESCE(SUM(CASE
                            WHEN islem_tutari_tl ~ '^-?[0-9]+(\\.[0-9]+)?$'
                            THEN ABS(islem_tutari_tl::numeric)
                            ELSE 0
                        END), 0) AS toplam_tutar,
                      STRING_AGG(DISTINCT sorgulanan_kisi_tckn_vkn, ', ') AS sorgulanan_kisi_tckn_vkn,
                      STRING_AGG(DISTINCT karsi_taraf, ', ') AS karsı_taraf_isim
                    FROM baz.hesap_hareketleri
                    WHERE sicil = :sicil
                      AND workspace_name = :workspaceName
                      AND islemin_yonu = :isleminYonu
                      AND sorgulanan_kisi_tckn_vkn IS NOT NULL
                      AND karsi_taraf_tckn_vkn IS NOT NULL
                    GROUP BY karsi_taraf_tckn_vkn
                    HAVING COUNT(DISTINCT sorgulanan_kisi_tckn_vkn) > 1
                    ORDER BY toplam_islem_sayisi DESC, toplam_tutar DESC
                """;

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("sicil", sicil);
        query.setParameter("workspaceName", workspaceName);
        query.setParameter("isleminYonu", isleminYonu);

        List<Object[]> rawResults = query.getResultList();

        return rawResults.stream().map(row -> {
            KarsiTarafOrtaklikModel model = new KarsiTarafOrtaklikModel();
            model.setOrtakTcknVkn((String) row[0]);
            model.setToplamIslemSayisi(((Number) row[1]).intValue());
            model.setToplamTutar(((Number) row[2]).doubleValue());
            model.setSorgulananKisiTcknVkn((String) row[3]);
            model.setKarsiTaraf((String) row[4]);

            return model;
        }).toList();

    }

    public List<HesapOzetiDetayModel> getTopluKarsiTarafOrtaklikDetay(String sicil, String workspaceName, String isleminYonu, List<String> sorgulananKisiTcknVkn, String karsiTarafTcknVkn) {
        String sql = String.format("""
                    SELECT
                        sicil,
                        workspace_name,
                        sorgulanan_kisi_tckn_vkn,
                        sorgulanan_kisi,
                        karsi_taraf_tckn_vkn,
                        karsi_taraf,
                        islemin_yonu,
                        (
                          CASE
                            WHEN islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')
                            WHEN islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'
                              THEN TO_TIMESTAMP(translate(islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')
                            WHEN islem_tarihi ~ '^[0-9]{8}$'
                              THEN TO_TIMESTAMP(islem_tarihi, 'YYYYMMDD')
                            WHEN islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'
                              THEN DATE '1899-12-30' + islem_tarihi::NUMERIC * INTERVAL '1 day'
                            ELSE NULL
                          END
                        )::text AS parsed_ts,
                        REPLACE(islem_tutari_tl, '-', '') AS islem_tutari_tl,
                        sorgulanan_kisi_iban,
                        sorgulanan_kisi_hesap_no,
                        karsi_taraf_iban,
                        karsi_taraf_hesap_no,
                        islem_turu,
                        islem_aciklamasi
                    FROM baz.hesap_hareketleri
                    WHERE sicil = :sicil
                      AND workspace_name = :workspaceName
                      AND islemin_yonu = :isleminYonu
                      AND sorgulanan_kisi_tckn_vkn IN (:sorgulananKisiTcknVkn)
                      AND karsi_taraf_tckn_vkn = :karsiTarafTcknVkn
                      AND islem_tarihi NOT IN ('', ' ')
                """);

        Query nativeQuery = entityManager.createNativeQuery(sql);

        nativeQuery.setParameter("sicil", sicil);
        nativeQuery.setParameter("workspaceName", workspaceName);
        nativeQuery.setParameter("isleminYonu", isleminYonu);
        nativeQuery.setParameter("sorgulananKisiTcknVkn", sorgulananKisiTcknVkn);
        nativeQuery.setParameter("karsiTarafTcknVkn", karsiTarafTcknVkn);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = nativeQuery.getResultList();

        return rows.stream().map(r -> new HesapOzetiDetayModel(
                (String) r[0], // sicil
                (String) r[1], // workspaceName
                (String) r[2], // sorgulananKisiTcknVkn
                (String) r[3], // sorgulananKisi
                (String) r[4], // karsiTarafTcknVkn
                (String) r[5], // karsiTaraf
                (String) r[6], // isleminYonu
                (String) r[7], // islemTarihi
                (String) r[8], // islemTutariTl
                (String) r[9], // sorgulananKisiIban
                (String) r[10], // sorgulananKisiHesapNo
                (String) r[11], // karsiTarafIban
                (String) r[12], // karsiTarafHesapNo
                (String) r[13], // islemTuru
                (String) r[14] // islemAciklamasi
        )).toList();
    }

    public List<OrtaklikGraphModel> getTopluKarsiTarafOrtaklikGraph(String sicil, String workspaceName, String isleminYonu, List<String> sorgulananKisiTcknVkn, String karsiTarafTcknVkn) {
        String sql = String.format("""
                    SELECT
                      h.karsi_taraf_tckn_vkn AS gonderen,
                      h.sorgulanan_kisi_tckn_vkn as  alici,
                      h.islemin_yonu,
                      COUNT(*) AS islem_sayisi,
                      COALESCE(SUM(CASE
                          WHEN h.islem_tutari_tl ~ '^-?[0-9]+(\\.[0-9]+)?$'
                          THEN ABS(h.islem_tutari_tl::numeric)
                          ELSE 0
                      END), 0) AS toplam_tutar
                    FROM baz.hesap_hareketleri h
                    WHERE h.sicil = :sicil
                      AND h.workspace_name = :workspaceName
                      AND h.islemin_yonu = :isleminYonu
                      AND h.karsi_taraf_tckn_vkn = :karsiTarafTcknVkn
                      AND h.sorgulanan_kisi_tckn_vkn IN (:sorgulananKisiTcknVkn)
                    GROUP BY h.sorgulanan_kisi_tckn_vkn, h.karsi_taraf_tckn_vkn, h.islemin_yonu
                    ORDER BY islem_sayisi DESC, toplam_tutar DESC;
                """);

        Query nativeQuery = entityManager.createNativeQuery(sql);

        nativeQuery.setParameter("sicil", sicil);
        nativeQuery.setParameter("workspaceName", workspaceName);
        nativeQuery.setParameter("isleminYonu", isleminYonu);
        nativeQuery.setParameter("sorgulananKisiTcknVkn", sorgulananKisiTcknVkn);
        nativeQuery.setParameter("karsiTarafTcknVkn", karsiTarafTcknVkn);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = nativeQuery.getResultList();

        return rows.stream().map(row -> {
            OrtaklikGraphModel model = new OrtaklikGraphModel();
            model.setGonderen((String) row[0]);
            model.setAlici((String) row[1]);
            model.setIsleminYonu((String) row[2]);
            model.setIslemSayisi(((Number) row[3]).intValue());
            model.setToplamTutar(((Number) row[4]).doubleValue());
            return model;
        }).toList();
    }


}

