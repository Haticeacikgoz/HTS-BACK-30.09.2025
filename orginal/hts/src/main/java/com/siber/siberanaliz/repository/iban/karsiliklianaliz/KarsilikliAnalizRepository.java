package com.siber.siberanaliz.repository.iban.karsiliklianaliz;

import com.siber.siberanaliz.model.iban.karsiliklianaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.karsiliklianaliz.request.IslemAciklamaAramaRequest;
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

@Repository("IbanKarsilikliAnalizRepository")
public class KarsilikliAnalizRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<String> getKarsiTC(String sicil, String workspaceName, String sorgulananKisiTcknVkn) {
        String sql = String.format("""
                SELECT karsi_taraf_tckn_vkn FROM baz.hesap_hareketleri g
                  WHERE g.sicil = :sicil
                    AND g.workspace_name = :workspaceName
                    AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
                    AND g.islem_tarihi NOT IN ('', ' ')
                    AND karsi_taraf_tckn_vkn IS NOT NULL\s
                    AND karsi_taraf_tckn_vkn <> ''\s
                    AND karsi_taraf_tckn_vkn <> 'NULL'\s
                    GROUP BY karsi_taraf_tckn_vkn
                    ORDER BY COUNT(*) DESC
                """);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("sicil", sicil);
        query.setParameter("workspaceName", workspaceName);
        query.setParameter("sorgulananKisiTcknVkn", sorgulananKisiTcknVkn);

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    @Transactional
    public List<Map<String, Object>> getKarsilikliIcmal(String sicil, String workspaceName, String tckn, String krstrftckn) {
        // 1. Önce distinct islemin_yonu kolonlarını al
        List<String> yonler = entityManager.createNativeQuery("""
                            SELECT DISTINCT islemin_yonu
                            FROM baz.hesap_hareketleri
                            WHERE 
                                sicil = :sicil AND 
                                workspace_name = :workspace AND 
                                sorgulanan_kisi_tckn_vkn = :tckn AND
                                karsi_taraf_tckn_vkn = :krstrftckn AND
                                islemin_yonu IS NOT NULL AND
                                islemin_yonu <> '' AND
                                islemin_yonu <> 'NULL' AND
                                REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                        """)
                .setParameter("sicil", sicil)
                .setParameter("workspace", workspaceName)
                .setParameter("tckn", tckn)
                .setParameter("krstrftckn", krstrftckn)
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
                        STRING_AGG(DISTINCT sorgulanan_kisi, ' - ') AS sorgulanan_kisi_adlar,
                        karsi_taraf_tckn_vkn,
                        STRING_AGG(DISTINCT karsi_taraf, ' - ') AS karsi_taraf_kisi_adlar
                        %s
                    FROM baz.hesap_hareketleri
                    WHERE 
                        sicil = :sicil AND 
                        workspace_name = :workspace AND 
                        sorgulanan_kisi_tckn_vkn = :tckn AND 
                        karsi_taraf_tckn_vkn = :krstrftckn AND
                        REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                    GROUP BY sorgulanan_kisi_tckn_vkn, karsi_taraf_tckn_vkn
                    ORDER BY sorgulanan_kisi_tckn_vkn
                """, dynamicColumns.toString());

        // 4. Query'yi çalıştır ve sonucu Tuple olarak al
        Query query = entityManager.createNativeQuery(finalSql, Tuple.class)
                .setParameter("sicil", sicil)
                .setParameter("workspace", workspaceName)
                .setParameter("tckn", tckn)
                .setParameter("krstrftckn", krstrftckn);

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

    public List<String> getKarsilikliIsleminYonu(String sicil, String workspaceName, String sorgulananKisiTcknVkn, String krstrftckn) {
        String sql = String.format("""
                SELECT DISTINCT islemin_yonu FROM baz.hesap_hareketleri g
                  WHERE g.sicil = :sicil 
                    AND g.workspace_name = :workspaceName
                    AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
                    AND karsi_taraf_tckn_vkn = :krstrftckn 
                    AND g.islem_tarihi NOT IN ('', ' ')
                    AND islemin_yonu IS NOT NULL\s
                    AND islemin_yonu <> ''\s
                    AND islemin_yonu <> 'NULL'\s
                    AND REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                """);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("sicil", sicil);
        query.setParameter("workspaceName", workspaceName);
        query.setParameter("sorgulananKisiTcknVkn", sorgulananKisiTcknVkn);
        query.setParameter("krstrftckn", krstrftckn);

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    public List<String> getKarsilikliIsleminTuru(String sicil, String workspaceName, String sorgulananKisiTcknVkn, String krstrftckn) {
        String sql = String.format("""
                SELECT DISTINCT islem_turu FROM baz.hesap_hareketleri g
                  WHERE g.sicil = :sicil 
                    AND g.workspace_name = :workspaceName
                    AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
                    AND karsi_taraf_tckn_vkn = :krstrftckn 
                    AND g.islem_tarihi NOT IN ('', ' ')
                    AND islem_turu IS NOT NULL\s
                    AND islem_turu <> ''\s
                    AND islem_turu <> 'NULL'\s
                    AND REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                """);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("sicil", sicil);
        query.setParameter("workspaceName", workspaceName);
        query.setParameter("sorgulananKisiTcknVkn", sorgulananKisiTcknVkn);
        query.setParameter("krstrftckn", krstrftckn);

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    public List<HesapOzetiDetayModel> getKarsilikliHesapOzeti(HesapOzetiRequest request) {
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
                      AND karsi_taraf_tckn_vkn = :karsiTarafTcknVkn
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
            nativeQuery.setParameter("islemTuru", request.getIslemTuru() );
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

    public List<AramaSonucuModel> getKarsilikliIslemAciklamaArama(IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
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
                  AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
                  AND karsi_taraf_tckn_vkn = :karsiTarafTcknVkn
            """, caseClause, ilikeConditions);

        Query nativeQuery = entityManager.createNativeQuery(sql);

        nativeQuery.setParameter("sicil", islemAciklamaAramaRequest.getSicil());
        nativeQuery.setParameter("workspaceName", islemAciklamaAramaRequest.getWorkspaceName());
        nativeQuery.setParameter("sorgulananKisiTcknVkn", islemAciklamaAramaRequest.getSorgulananKisiTcknVkn());
        nativeQuery.setParameter("karsiTarafTcknVkn", islemAciklamaAramaRequest.getKarsiTarafTcknVkn());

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


}
