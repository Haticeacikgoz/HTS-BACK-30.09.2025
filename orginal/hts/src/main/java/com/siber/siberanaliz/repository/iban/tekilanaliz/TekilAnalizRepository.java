package com.siber.siberanaliz.repository.iban.tekilanaliz;

import com.siber.siberanaliz.model.iban.tekilanaliz.AramaSonucuModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiDetayModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.HesapOzetiModel;
import com.siber.siberanaliz.model.iban.tekilanaliz.request.HesapOzetiRequest;
import com.siber.siberanaliz.model.iban.tekilanaliz.request.IslemAciklamaAramaRequest;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Repository;


import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository("IbanTekilAnalizRepository")
public class TekilAnalizRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public List<Map<String, Object>> getIcmal(String sicil, String workspaceName, String tckn) {
        // 1. Önce distinct islemin_yonu kolonlarını al
        List<String> yonler = entityManager.createNativeQuery("""
                            SELECT DISTINCT islemin_yonu
                            FROM baz.hesap_hareketleri
                            WHERE 
                                sicil = :sicil AND 
                                workspace_name = :workspace AND 
                                sorgulanan_kisi_tckn_vkn = :tckn AND
                                islemin_yonu IS NOT NULL AND
                                islemin_yonu <> '' AND
                                islemin_yonu <> 'NULL' AND
                                REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                        """)
                .setParameter("sicil", sicil)
                .setParameter("workspace", workspaceName)
                .setParameter("tckn", tckn)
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
                        sorgulanan_kisi_tckn_vkn = :tckn AND 
                        REPLACE(islem_tutari_tl, ',', '.') ~ '^-?[0-9.]+$'
                    GROUP BY sorgulanan_kisi_tckn_vkn
                    ORDER BY sorgulanan_kisi_tckn_vkn
                """, dynamicColumns.toString());

        // 4. Query'yi çalıştır ve sonucu Tuple olarak al
        Query query = entityManager.createNativeQuery(finalSql, Tuple.class)
                .setParameter("sicil", sicil)
                .setParameter("workspace", workspaceName)
                .setParameter("tckn", tckn);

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

    public List<String> getIsleminYonu(String sicil, String workspaceName, String sorgulananKisiTcknVkn) {
        String sql = String.format("""
                SELECT DISTINCT islemin_yonu FROM baz.hesap_hareketleri g
                  WHERE g.sicil = :sicil 
                    AND g.workspace_name = :workspaceName
                    AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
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

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    public List<String> getIsleminTuru(String sicil, String workspaceName, String sorgulananKisiTcknVkn) {
        String sql = String.format("""
                SELECT DISTINCT islem_turu FROM baz.hesap_hareketleri g
                  WHERE g.sicil = :sicil 
                    AND g.workspace_name = :workspaceName
                    AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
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

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    public List<HesapOzetiModel> getHesapOzeti(HesapOzetiRequest request) {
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
                       -- YYYY-MM-DD HH:MI:SS(.MS)
                       WHEN g.islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                         THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')
                       -- YYYY.MM.DD HH:MI:SS(.MS)
                       WHEN g.islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                         THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')
                       -- DD.MM.YYYY HH:MI:SS(.MS)
                       WHEN g.islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                         THEN TO_TIMESTAMP(g.islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')
                       -- DD/MM/YYYY HH:MI:SS(.MS)
                       WHEN g.islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'
                         THEN TO_TIMESTAMP(g.islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')
                       -- Virgülle ayrılmış DD,MM,YYYY[ HH:MI:SS]
                       WHEN g.islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'
                         THEN TO_TIMESTAMP(translate(g.islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')
                       -- Kompakt YYYYMMDD
                       WHEN g.islem_tarihi ~ '^[0-9]{8}$'
                         THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYYMMDD')
                       -- EN SON: Excel seri numarası
                       WHEN g.islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'
                         THEN DATE '1899-12-30' + g.islem_tarihi::NUMERIC * INTERVAL '1 day'
                       ELSE NULL  -- yanlış formatlar için NULL
                         END
                       )::timestamp AS parsed_ts,
                       CASE
                         WHEN trim(g.islem_tutari_tl) ~ '^-?[0-9]+(\\.[0-9]+)?$' THEN ABS(trim(g.islem_tutari_tl)::NUMERIC)
                         ELSE 0
                       END AS tutar
                  FROM baz.hesap_hareketleri g
                  WHERE g.sicil = :sicil
                   AND g.workspace_name = :workspaceName
                   AND g.islemin_yonu = :isleminYonu
                   AND sorgulanan_kisi_tckn_vkn = :sorgulananKisiTcknVkn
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

        Query query = entityManager.createNativeQuery(sqlBuilder.toString());
        query.setParameter("sicil", request.getSicil());
        query.setParameter("workspaceName", request.getWorkspaceName());
        query.setParameter("isleminYonu", request.getIsleminYonu());
        query.setParameter("sorgulananKisiTcknVkn", request.getSorgulananKisiTcknVkn());
        query.setParameter("islemTutariTl", request.getIslemTutariTl());

        if (request.getTarih1() != null && request.getTarih2() != null) {
            query.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            query.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }

        if (request.getIslemTuru() != null && !request.getIslemTuru().isEmpty()) {
            query.setParameter("islemTuru", request.getIslemTuru());
        }

        List<Object[]> rawResults = query.getResultList();

        return rawResults.stream().map(row -> {
            HesapOzetiModel model = new HesapOzetiModel();
            model.setSicil((String) row[0]);
            model.setWorkspaceName((String) row[1]);
            model.setSorgulananKisiTcknVkn((String) row[2]);
            model.setSorgulananKisi((String) row[3]);
            model.setKarsiTarafTcknVkn((String) row[4]);
            model.setKarsiTaraf((String) row[5]);
            model.setIsleminYonu((String) row[6]);

            // parsed_ts artık kesin java.sql.Timestamp
            Object o5 = row[7];
            LocalDateTime ilk;
            if (o5 instanceof Timestamp) {
                ilk = ((Timestamp) o5).toLocalDateTime();
            } else if (o5 instanceof Instant) {
                ilk = LocalDateTime.ofInstant((Instant) o5, ZoneId.systemDefault());
            } else {
                ilk = null;
            }
            model.setIlkIslemTarihi(ilk);

            Object o6 = row[8];
            LocalDateTime son;
            if (o6 instanceof Timestamp) {
                son = ((Timestamp) o6).toLocalDateTime();
            } else if (o6 instanceof Instant) {
                son = LocalDateTime.ofInstant((Instant) o6, ZoneId.systemDefault());
            } else {
                son = null;
            }
            model.setSonIslemTarihi(son);

            model.setToplamTransferSayisi(((Number) row[9]).intValue());
            model.setToplamTransferTutari(((Number) row[10]).doubleValue());
            return model;
        }).toList();
    }

    public List<HesapOzetiDetayModel> getHesapOzetiDetay(HesapOzetiRequest request) {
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

    public List<AramaSonucuModel> getIslemAciklamaArama(IslemAciklamaAramaRequest islemAciklamaAramaRequest) {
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
            """, caseClause, ilikeConditions);

        Query nativeQuery = entityManager.createNativeQuery(sql);

        nativeQuery.setParameter("sicil", islemAciklamaAramaRequest.getSicil());
        nativeQuery.setParameter("workspaceName", islemAciklamaAramaRequest.getWorkspaceName());
        nativeQuery.setParameter("sorgulananKisiTcknVkn", islemAciklamaAramaRequest.getSorgulananKisiTcknVkn());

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
