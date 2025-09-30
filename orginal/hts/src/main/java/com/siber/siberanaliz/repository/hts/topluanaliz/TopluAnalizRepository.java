package com.siber.siberanaliz.repository.hts.topluanaliz;

import com.siber.siberanaliz.model.hts.topluanaliz.*;
import com.siber.siberanaliz.model.hts.topluanaliz.request.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Repository
public class TopluAnalizRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<KendiAralarindaModel> getTopluAralarindaOrtaklik(String table, Long excelFileId) {
        String sql = """
                    SELECT
                        g.numara AS hedef_numara,
                        STRING_AGG(g.diger_numara || ' (' || g.sayi || ')', ', ') AS diger_hedef_numaralar,
                        COUNT(DISTINCT g.diger_numara) AS gorusulen_hedef_numara_sayisi,
                        SUM(g.toplam_sure) AS toplam_gorusme_suresi
                    FROM (
                        SELECT
                            numara,
                            diger_numara,
                            COUNT(*) AS sayi,
                            SUM(CAST(regexp_replace(sure, '[^0-9]', '', 'g') AS INTEGER)) AS toplam_sure
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'baz'
                          AND numara IN (
                              SELECT DISTINCT numara 
                              FROM baz.%s 
                              WHERE excel_file_id = :excelFileId 
                                AND baz_kaynak = 'baz' 
                                AND tip != 'Arandı Yönlendirme'
                          )
                          AND diger_numara IN (
                              SELECT DISTINCT numara 
                              FROM baz.%s 
                              WHERE excel_file_id = :excelFileId 
                                AND baz_kaynak = 'baz' 
                                AND tip != 'Arandı Yönlendirme'
                          )
                          AND tarih IS NOT NULL AND tarih <> ''
                        GROUP BY numara, diger_numara
                    ) AS g
                    GROUP BY g.numara
                    ORDER BY g.numara
                """.formatted(table, table, table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);

        List<Object[]> results = query.getResultList();
        List<KendiAralarindaModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KendiAralarindaModel model = new KendiAralarindaModel();
            model.setHedefNumara((String) row[0]);
            model.setDigerHedefNumaralar((String) row[1]);
            model.setGorusulenHedefNumaraSayisi(((Number) row[2]).intValue());
            model.setToplamGorusmeSuresi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public List<KendiAralarindaDetayModel> getTopluAralarindaOrtaklikDetay(KendiAralarindaDetayRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz";
        String tmpKarsiBazTable = "tmp_karsibaz";

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
                    CREATE TEMP TABLE %s AS
                    SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
                    FROM baz.%s
                    WHERE excel_file_id = :excelFileId
                      AND baz_kaynak = 'baz'
                      AND numara = :hedefNumara
                      AND diger_numara IN (:digerHedefNumaralar)
                      AND tarih IS NOT NULL AND tarih <> ''
                """, tmpBazTable, request.getTable()));

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefNumara", request.getHedefNumara());
        tmpBazQuery.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        createTmpKarsiBazSql.append(String.format("""
                    CREATE TEMP TABLE %s AS
                    SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                    FROM baz.%s
                    WHERE excel_file_id = :excelFileId
                      AND baz_kaynak = 'karsiBaz'
                      AND numara IN (:digerHedefNumaralar)
                      AND diger_numara = :hedefNumara
                      AND tarih IS NOT NULL AND tarih <> ''
                """, tmpKarsiBazTable, request.getTable()));

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefNumara", request.getHedefNumara());
        tmpKarsiBazQuery.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());
        tmpKarsiBazQuery.executeUpdate();

        boolean bazColumn = isBazColumn(entityManager, "tmp_baz");

        String bazSelect = bazColumn ? "b.baz AS baz," : "NULL AS baz,";
        String karsibazSelect = bazColumn ? "k.baz AS karsibaz," : "NULL AS karsibaz,";

        // 3. Eşleşme sorgusu
        String eslesenSql = String.format("""
                            WITH isim_tamamlayici AS (
                                SELECT numara, MAX(isim_soyisim) AS dolu_isim
                                FROM (
                                    SELECT numara, isim_soyisim FROM tmp_baz
                                    UNION ALL
                                    SELECT numara, isim_soyisim FROM tmp_karsibaz
                                ) t
                                WHERE isim_soyisim IS NOT NULL
                                GROUP BY numara
                            ),
                            eslesen_baz_merkezli AS (
                                SELECT DISTINCT ON (b.id)
                                    b.baz_ts AS baz_tarih,
                                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
                                    b.sure AS baz_sure,
                                    b.tip AS baz_tip,
                                    %s
                                    b.durum AS baz_durum,
                                    (SELECT DISTINCT ad || ' ' || soyad\s
                                     FROM baz.abonebilgileri ab\s
                                     WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                                     LIMIT 1) AS baz_isim,
                
                                    k.karsibaz_ts AS karsibaz_tarih,
                                    COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                                    k.sure AS karsibaz_sure,
                                    k.tip AS karsibaz_tip,
                                    %s
                                    COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                                    k.durum AS karsibaz_durum
                                FROM tmp_baz b
                                LEFT JOIN tmp_karsibaz k
                                    ON b.diger_numara = k.numara
                                    AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                                    AND b.durum = k.durum
                                    AND b.tip IS DISTINCT FROM k.tip
                                LEFT JOIN isim_tamamlayici it
                                    ON COALESCE(k.numara, b.diger_numara) = it.numara
                                ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                            ),
                            eslesen_karsibaz_merkezli AS (
                                SELECT DISTINCT ON (k.id)
                                    b.baz_ts AS baz_tarih,
                                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
                                    b.sure AS baz_sure,
                                    b.tip AS baz_tip,
                                    %s
                                    b.durum AS baz_durum,
                                    (SELECT DISTINCT ad || ' ' || soyad\s
                                     FROM baz.abonebilgileri ab\s
                                     WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                                     LIMIT 1) AS baz_isim,
                
                                    k.karsibaz_ts AS karsibaz_tarih,
                                    COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                                    k.sure AS karsibaz_sure,
                                    k.tip AS karsibaz_tip,
                                    %s
                                    COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                                    k.durum AS karsibaz_durum
                                FROM tmp_karsibaz k
                                LEFT JOIN tmp_baz b
                                    ON k.diger_numara = b.numara
                                    AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                                    AND b.durum = k.durum
                                    AND b.tip IS DISTINCT FROM k.tip
                                LEFT JOIN isim_tamamlayici it
                                    ON COALESCE(k.numara, b.diger_numara) = it.numara
                                ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                            )
                            SELECT *\s
                            FROM (
                                SELECT * FROM eslesen_baz_merkezli
                                UNION
                                SELECT * FROM eslesen_karsibaz_merkezli
                            ) final
                            ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST;
                """, bazSelect, karsibazSelect, bazSelect, karsibazSelect);

        Query resultQuery = entityManager.createNativeQuery(eslesenSql);
        List<Object[]> rawResults = resultQuery.getResultList();

        return rawResults.stream().map(row -> {
            KendiAralarindaDetayModel model = new KendiAralarindaDetayModel();
            model.setBazTarih(convertToLocalDateTime(row[0]));
            model.setBazNumara((String) row[1]);
            model.setBazSure((String) row[2]);
            model.setBazTip((String) row[3]);
            model.setBaz((String) row[4]);
            model.setBazDurum((String) row[5]);
            model.setBazIsim((String) row[6]);

            model.setKarsibazTarih(convertToLocalDateTime(row[7]));
            model.setKarsibazNumara((String) row[8]);
            model.setKarsibazSure((String) row[9]);
            model.setKarsibazTip((String) row[10]);
            model.setKarsibaz((String) row[11]);
            model.setKarsibazIsim((String) row[12]);
            model.setKarsibazDurum((String) row[13]);

            return model;
        }).toList();
    }

    @Transactional
    public List<KendiAralarindaGraphModel> getTopluAralarindaOrtaklikGraph(KendiAralarindaDetayRequest request) {
        String sql = """
                 SELECT numara AS hedef_numara,
                        diger_numara AS diger_hedef_numaralar,\s
                        tip,\s
                        count(*) as toplam_gorusme_sayisi
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'baz'
                          AND numara = :hedefNumara
                          AND diger_numara IN (:digerHedefNumaralar)
                          AND tarih IS NOT NULL AND tarih <> ''
                        group by numara, diger_numara, tip
                        order by numara\s
                """.formatted(request.getTable());

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("hedefNumara", request.getHedefNumara());
        query.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());

        List<Object[]> results = query.getResultList();
        List<KendiAralarindaGraphModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KendiAralarindaGraphModel model = new KendiAralarindaGraphModel();
            model.setHedefNumara((String) row[0]);
            model.setDigerHedefNumaralar((String) row[1]);
            model.setTip((String) row[2]);
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public String getTopluAralarindaOrtaklikHarita(KendiAralarindaDetayRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz_harita";
        String tmpKarsiBazTable = "tmp_karsibaz_harita";

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
                    CREATE TEMP TABLE %s AS
                    SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
                    FROM baz.%s
                    WHERE excel_file_id = :excelFileId
                      AND baz_kaynak = 'baz'
                      AND numara = :hedefNumara
                      AND diger_numara IN (:digerHedefNumaralar)
                      AND tarih IS NOT NULL AND tarih <> ''
                """, tmpBazTable, request.getTable()));

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefNumara", request.getHedefNumara());
        tmpBazQuery.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        createTmpKarsiBazSql.append(String.format("""
                    CREATE TEMP TABLE %s AS
                    SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                    FROM baz.%s
                    WHERE excel_file_id = :excelFileId
                      AND baz_kaynak = 'karsiBaz'
                      AND numara IN (:digerHedefNumaralar)
                      AND diger_numara = :hedefNumara
                      AND tarih IS NOT NULL AND tarih <> ''
                """, tmpKarsiBazTable, request.getTable()));

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefNumara", request.getHedefNumara());
        tmpKarsiBazQuery.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());
        tmpKarsiBazQuery.executeUpdate();

        // 3. Eşleşme sorgusu
        String eslesenGeoJsonSql = """
                            WITH isim_tamamlayici AS (
                                SELECT numara, MAX(isim_soyisim) AS dolu_isim
                                FROM (
                                    SELECT numara, isim_soyisim FROM tmp_baz_harita
                                    UNION ALL
                                    SELECT numara, isim_soyisim FROM tmp_karsibaz_harita
                                ) t
                                WHERE isim_soyisim IS NOT NULL
                                GROUP BY numara
                            ),
                            eslesen_baz_merkezli AS (
                                SELECT DISTINCT ON (b.id)
                                    b.baz_ts AS baz_tarih,
                                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
                                    b.sure AS baz_sure,
                                    b.tip AS baz_tip,
                                    b.baz AS baz,
                                    b.durum AS baz_durum,
                                    (SELECT DISTINCT ad || ' ' || soyad\s
                                     FROM baz.abonebilgileri ab\s
                                     WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                                     LIMIT 1) AS baz_isim,
                                    b.geom AS baz_geom,
                
                                    k.karsibaz_ts AS karsibaz_tarih,
                                    COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                                    k.sure AS karsibaz_sure,
                                    k.tip AS karsibaz_tip,
                                    k.baz AS karsibaz,
                                    COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                                    k.durum AS karsibaz_durum,
                                    k.geom AS karsibaz_geom
                                FROM tmp_baz_harita b
                                LEFT JOIN tmp_karsibaz_harita k
                                    ON b.diger_numara = k.numara
                                    AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                                    AND b.durum = k.durum
                                    AND b.tip IS DISTINCT FROM k.tip
                                LEFT JOIN isim_tamamlayici it
                                    ON COALESCE(k.numara, b.diger_numara) = it.numara
                                ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                            ),
                            eslesen_karsibaz_merkezli AS (
                                SELECT DISTINCT ON (k.id)
                                    b.baz_ts AS baz_tarih,
                                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
                                    b.sure AS baz_sure,
                                    b.tip AS baz_tip,
                                    b.baz AS baz,
                                    b.durum AS baz_durum,
                                    (SELECT DISTINCT ad || ' ' || soyad\s
                                     FROM baz.abonebilgileri ab\s
                                     WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                                     LIMIT 1) AS baz_isim,
                                     b.geom AS baz_geom,
                
                                    k.karsibaz_ts AS karsibaz_tarih,
                                    COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                                    k.sure AS karsibaz_sure,
                                    k.tip AS karsibaz_tip,
                                    k.baz AS karsibaz,
                                    COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                                    k.durum AS karsibaz_durum,
                                    k.geom AS karsibaz_geom       \s
                                FROM tmp_karsibaz_harita k
                                LEFT JOIN tmp_baz_harita b
                                    ON k.diger_numara = b.numara
                                    AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                                    AND b.durum = k.durum
                                    AND b.tip IS DISTINCT FROM k.tip
                                LEFT JOIN isim_tamamlayici it
                                    ON COALESCE(k.numara, b.diger_numara) = it.numara
                                ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                            ), matched AS (
                              SELECT * FROM (SELECT * FROM eslesen_baz_merkezli
                                              UNION
                                             SELECT * FROM eslesen_karsibaz_merkezli
                                             ) final
                              ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST
                            )
                            SELECT jsonb_build_object(
                              'type', 'FeatureCollection',
                              'features', jsonb_agg(
                                jsonb_build_object(
                                  'type', 'Feature',
                                  'geometry', NULL,
                                  'properties', jsonb_build_object(
                                    'baz_coord', ST_AsGeoJSON(baz_geom)::jsonb,
                                    'baz_color', '#1f77b4',
                                    'karsibaz_coord', ST_AsGeoJSON(karsibaz_geom)::jsonb,
                                    'karsibaz_color', '#ff7f0e',
                                    'baz_numara', baz_numara,
                                    'baz_isim', baz_isim,
                                    'baz_tip', baz_tip,
                                    'baz', baz,
                                    'baz_sure', baz_sure,
                                    'baz_durum', baz_durum,
                                    'karsibaz_numara', karsibaz_numara,
                                    'karsibaz_isim', karsibaz_isim,
                                    'karsibaz_tip', karsibaz_tip,
                                    'karsibaz', karsibaz,
                                    'karsibaz_sure', karsibaz_sure,
                                    'karsibaz_durum', karsibaz_durum,
                                    'baz_tarih', to_char(baz_tarih, 'YYYY-MM-DD HH24:MI:SS'),
                                    'karsibaz_tarih', to_char(karsibaz_tarih, 'YYYY-MM-DD HH24:MI:SS')
                                  )
                                )
                              )
                            ) AS geojson
                            FROM matched;
                """;

        Query query = entityManager.createNativeQuery(eslesenGeoJsonSql);
        Object result = query.getSingleResult();

        return result != null ? result.toString() : "{}";

    }

    public List<KendiAralarindaOrtakBazModel> getTopluAralarindaOrtakBaz(String table, Long excelFileId) {
        String sql = """
                SELECT\s
                    STRING_AGG(DISTINCT g1.numara, ', ') AS hedef_numaralar,
                    COUNT(DISTINCT g1.numara) AS hedef_numara_sayisi,
                    COUNT(DISTINCT g1.id) AS toplam_gorusme_sayisi,
                    STRING_AGG(DISTINCT g1.baz_id, ', ') AS ortak_baz_idler,
                    TO_CHAR(TO_TIMESTAMP(g1.tarih, 'DD.MM.YYYY HH24:MI:SS'), 'YYYY-MM-DD HH24') AS gorusme_saati
                FROM baz.%s g1
                JOIN baz.%s g2
                  ON g1.excel_file_id = g2.excel_file_id
                 AND g1.baz_kaynak = g2.baz_kaynak
                 AND g1.tip != 'Arandı Yönlendirme'
                 AND g2.tip != 'Arandı Yönlendirme'
                 AND g1.numara <> g2.numara
                 AND TO_CHAR(TO_TIMESTAMP(g1.tarih, 'DD.MM.YYYY HH24:MI:SS'), 'YYYY-MM-DD HH24')
                     = TO_CHAR(TO_TIMESTAMP(g2.tarih, 'DD.MM.YYYY HH24:MI:SS'), 'YYYY-MM-DD HH24')
                 AND g1.geom IS NOT NULL AND g2.geom IS NOT NULL
                 AND ST_DistanceSphere(g1.geom, g2.geom) < 1000
                WHERE g1.excel_file_id = :excelFileId
                  AND g1.baz_kaynak = 'baz'
                  AND g1.numara IS NOT NULL
                  AND g1.baz_id IS NOT NULL
                GROUP BY TO_CHAR(TO_TIMESTAMP(g1.tarih, 'DD.MM.YYYY HH24:MI:SS'), 'YYYY-MM-DD HH24')
                HAVING COUNT(DISTINCT g1.numara) > 1
                ORDER BY hedef_numara_sayisi DESC
                """.formatted(table, table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);

        List<Object[]> results = query.getResultList();
        List<KendiAralarindaOrtakBazModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KendiAralarindaOrtakBazModel model = new KendiAralarindaOrtakBazModel();
            model.setHedefNumaralar((String) row[0]);
            model.setHedefNumaraSayisi(((Number) row[1]).intValue());
            model.setToplamGorusmeSayisi(((Number) row[2]).intValue());
            model.setOrtakBazlar((String) row[3]);
            model.setGorusmeSaati((String) row[4]);
            list.add(model);
        }

        return list;
    }

    public List<KendiAralarindaOrtakBazDetayModel> getTopluAralarindaOrtakBazDetay(String table, Long excelFileId, String tarih) {
        String sql = """
                SELECT DISTINCT
                    g1.numara,
                    g1.tip,
                    g1.diger_numara,
                    g1.tarih,
                    g1.sure,
                    g1.isim_soyisim,
                    g1.tc_kimlik_no,
                    g1.imei,
                    g1.baz,
                    g1.durum,
                    ST_AsText(g1.geom) AS geom_text
                FROM baz.%s g1
                JOIN baz.%s g2
                  ON g1.excel_file_id = g2.excel_file_id
                 AND g1.baz_kaynak = g2.baz_kaynak
                 AND g1.tip != 'Arandı Yönlendirme'
                 AND g2.tip != 'Arandı Yönlendirme'
                 AND g1.numara <> g2.numara
                 AND TO_CHAR(TO_TIMESTAMP(g1.tarih, 'DD.MM.YYYY HH24:MI:SS'), 'YYYY-MM-DD HH24')
                     = :tarih
                 AND TO_CHAR(TO_TIMESTAMP(g2.tarih, 'DD.MM.YYYY HH24:MI:SS'), 'YYYY-MM-DD HH24')
                     = :tarih
                 AND g1.geom IS NOT NULL AND g2.geom IS NOT NULL
                 AND ST_DistanceSphere(g1.geom, g2.geom) < 1000
                WHERE g1.excel_file_id = :excelFileId
                AND g1.baz_kaynak = 'baz'
                ORDER BY g1.tarih;
                """.formatted(table, table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("tarih", tarih);

        List<Object[]> results = query.getResultList();
        List<KendiAralarindaOrtakBazDetayModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KendiAralarindaOrtakBazDetayModel model = new KendiAralarindaOrtakBazDetayModel();
            model.setNumara((String) row[0]);
            model.setTip((String) row[1]);
            model.setDigerNumara((String) row[2]);
            model.setTarih((String) row[3]);
            model.setSure((String) row[4]);
            model.setIsimSoyisim((String) row[5]);
            model.setTcKimlikNo((String) row[6]);
            model.setImei((String) row[7]);
            model.setBaz((String) row[8]);
            model.setDurum((String) row[9]);
            list.add(model);
        }

        return list;
    }

    public String getTopluAralarindaOrtakBazHarita(String table, Long excelFileId, String tarih) {
        String sql = """
                WITH matched AS (
                SELECT DISTINCT
                    g1.*
                FROM baz.gsmgorusme g1
                JOIN baz.gsmgorusme g2
                  ON g1.excel_file_id = g2.excel_file_id
                 AND g1.baz_kaynak = g2.baz_kaynak
                 AND g1.tip != 'Arandı Yönlendirme'
                 AND g2.tip != 'Arandı Yönlendirme'
                 AND g1.numara <> g2.numara
                 AND TO_CHAR(TO_TIMESTAMP(g1.tarih, 'DD.MM.YYYY HH24:MI:SS'), 'YYYY-MM-DD HH24')
                     = :tarih
                 AND TO_CHAR(TO_TIMESTAMP(g2.tarih, 'DD.MM.YYYY HH24:MI:SS'), 'YYYY-MM-DD HH24')
                     = :tarih
                 AND g1.geom IS NOT NULL AND g2.geom IS NOT NULL
                 AND ST_DistanceSphere(g1.geom, g2.geom) < 1000
                WHERE g1.excel_file_id = :excelFileId
                AND g2.excel_file_id = :excelFileId
                AND g1.baz_kaynak = 'baz'
                AND g2.baz_kaynak = 'baz'
                ORDER BY g1.tarih
                )
                SELECT jsonb_build_object(
                              'type', 'FeatureCollection',
                              'features', jsonb_agg(
                                jsonb_build_object(
                                  'type', 'Feature',
                                  'geometry', NULL,
                                  'properties', jsonb_build_object(
                                    'baz_coord', ST_AsGeoJSON(geom)::jsonb,
                                    'baz_color', '#1f77b4',
                                    'karsibaz_coord', null,
                                    'karsibaz_color', null,
                                    'baz_numara', numara,
                                    'baz_isim', isim_soyisim,
                                    'baz_tip', tip,
                                    'baz', baz,
                                    'baz_sure', sure,
                                    'baz_durum', durum,
                                    'karsibaz_numara', null,
                                    'karsibaz_isim', null,
                                    'karsibaz_tip', null,
                                    'karsibaz', null,
                                    'karsibaz_sure', null,
                                    'karsibaz_durum', null,
                                    'baz_tarih', tarih,
                                    'karsibaz_tarih', null
                                  )
                                )
                              )
                            ) AS geojson
                            FROM matched;
                """.formatted(table, table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("tarih", tarih);
        Object result = query.getSingleResult();

        return result != null ? result.toString() : "{}";
    }

    public List<KendiAralarindaOrtakImeiModel> getTopluAralarindaOrtakImei(String table, Long excelFileId) {
        String sql = """
                SELECT
                   STRING_AGG(DISTINCT numara, ', ') AS hedef_numaralar,
                   imei AS ortak_imei,
                   COUNT(DISTINCT numara) AS hedef_imei_sayisi,
                   COUNT(*) AS toplam_gorusme_sayisi
                FROM baz.%s
                  WHERE excel_file_id = :excelFileId
                     AND baz_kaynak = 'baz'
                     AND tip != 'Arandı Yönlendirme'
                     AND numara IS NOT NULL
                     AND imei IS NOT NULL
                     AND imei !=''
                  GROUP BY imei
                  HAVING COUNT(DISTINCT numara) > 1
                  ORDER BY hedef_imei_sayisi desc
                """.formatted(table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);

        List<Object[]> results = query.getResultList();
        List<KendiAralarindaOrtakImeiModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KendiAralarindaOrtakImeiModel model = new KendiAralarindaOrtakImeiModel();
            model.setHedefNumaralar((String) row[0]);
            model.setOrtakImei((String) row[1]);
            model.setHedefImeiSayisi(((Number) row[2]).intValue());
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public List<KendiAralarindaDetayModel> getTopluAralarindaOrtakImeiDetay(KendiAralarindaOrtakImeiDetayRequest request) {

        if(request.getHedefImei() == null || request.getHedefImei().isBlank()){
            return Collections.emptyList();
        }

        String tmpBazTable = "tmp_baz";
        String tmpKarsiBazTable = "tmp_karsibaz";

        boolean isGsm = request.getTable().equalsIgnoreCase("gsmgorusme");

        // DROP TEMP TABLES
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        // CREATE tmp_baz TABLE
        String createTmpBazSql;
        if (isGsm) {
            createTmpBazSql = String.format("""
            CREATE TEMP TABLE %s AS
            SELECT *,
                to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
            FROM baz.gsmgorusme
            WHERE excel_file_id = :excelFileId
              AND baz_kaynak = 'baz'
              AND imei = :hedefImei
              AND numara IN (:digerHedefNumaralar)
              AND tarih IS NOT NULL AND tarih <> ''
            """, tmpBazTable);
        } else {
            createTmpBazSql = String.format("""
            CREATE TEMP TABLE %s AS
            SELECT
                id,
                numara,
                NULL AS diger_numara,
                tip,
                tarih,
                sure,
                '' AS isim_soyisim,
                '' AS durum,
                imei,
                kaynak_ip,
                gonderme_boyutu,
                indirme_boyutu,
                baz,
                baz_id,
                to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
            FROM baz.gprs
            WHERE excel_file_id = :excelFileId
              AND baz_kaynak = 'baz'
              AND imei = :hedefImei
              AND numara IN (:digerHedefNumaralar)
              AND tarih IS NOT NULL AND tarih <> ''
            """, tmpBazTable);
        }

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql);
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefImei", request.getHedefImei());
        tmpBazQuery.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());
        tmpBazQuery.executeUpdate();

        // CREATE tmp_karsibaz TABLE
        String createTmpKarsiBazSql;
        if (isGsm) {
            createTmpKarsiBazSql = String.format("""
            CREATE TEMP TABLE %s AS
            SELECT *,
                to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
            FROM baz.gsmgorusme
            WHERE excel_file_id = :excelFileId
              AND baz_kaynak = 'karsiBaz'
              AND numara IN (:digerHedefNumaralar)
              AND imei = :hedefImei
              AND tarih IS NOT NULL AND tarih <> ''
            """, tmpKarsiBazTable);
        } else {
            createTmpKarsiBazSql = String.format("""
            CREATE TEMP TABLE %s AS
            SELECT
                id,
                numara,
                NULL AS diger_numara,
                tip,
                tarih,
                sure,
                '' AS isim_soyisim,
                '' AS durum,
                imei,
                kaynak_ip,
                gonderme_boyutu,
                indirme_boyutu,
                baz,
                baz_id,
                to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
            FROM baz.gprs
            WHERE excel_file_id = :excelFileId
              AND baz_kaynak = 'karsiBaz'
              AND numara IN (:digerHedefNumaralar)
              AND imei = :hedefImei
              AND tarih IS NOT NULL AND tarih <> ''
            """, tmpKarsiBazTable);
        }

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql);
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefImei", request.getHedefImei());
        tmpKarsiBazQuery.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());
        tmpKarsiBazQuery.executeUpdate();

        // Kolonlar ve JOIN şartları
        String bazSelect, karsibazSelect, joinCondition, durumCondition;
        if (isGsm) {
            bazSelect = "b.baz AS baz, b.durum AS baz_durum,";
            karsibazSelect = "k.baz AS karsibaz, k.durum AS karsibaz_durum,";
            joinCondition = "b.diger_numara = k.numara";
            durumCondition = "AND b.durum = k.durum";
        } else {
            bazSelect = "NULL AS baz, NULL AS baz_durum,";
            karsibazSelect = "NULL AS karsibaz, NULL AS karsibaz_durum,";
            joinCondition = "b.numara = k.numara";
            durumCondition = "";
        }

        // Eşleşme sorgusu
        String eslesenSql = String.format("""
        WITH isim_tamamlayici AS (
            SELECT numara,
                MAX(COALESCE(isim_soyisim, '')) AS dolu_isim
            FROM (
                SELECT numara, isim_soyisim FROM tmp_baz
                UNION ALL
                SELECT numara, isim_soyisim FROM tmp_karsibaz
            ) t
            WHERE isim_soyisim IS NOT NULL
            GROUP BY numara
        ),
        eslesen_baz_merkezli AS (
            SELECT DISTINCT ON (b.id)
                b.baz_ts AS baz_tarih,
                COALESCE(b.numara, k.diger_numara) AS baz_numara,
                b.sure AS baz_sure,
                b.tip AS baz_tip,
                %s
                (SELECT DISTINCT ad || ' ' || soyad
                 FROM baz.abonebilgileri ab
                 WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                 LIMIT 1) AS baz_isim,
                k.karsibaz_ts AS karsibaz_tarih,
                COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                k.sure AS karsibaz_sure,
                k.tip AS karsibaz_tip,
                %s
                COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim
            FROM tmp_baz b
            LEFT JOIN tmp_karsibaz k
                ON %s
                AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                %s
                AND b.tip IS DISTINCT FROM k.tip
            LEFT JOIN isim_tamamlayici it
                ON COALESCE(k.numara, b.diger_numara) = it.numara
            ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
        ),
        eslesen_karsibaz_merkezli AS (
            SELECT DISTINCT ON (k.id)
                b.baz_ts AS baz_tarih,
                COALESCE(b.numara, k.diger_numara) AS baz_numara,
                b.sure AS baz_sure,
                b.tip AS baz_tip,
                %s
                (SELECT DISTINCT ad || ' ' || soyad
                 FROM baz.abonebilgileri ab
                 WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                 LIMIT 1) AS baz_isim,
                k.karsibaz_ts AS karsibaz_tarih,
                COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                k.sure AS karsibaz_sure,
                k.tip AS karsibaz_tip,
                %s
                COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim
            FROM tmp_karsibaz k
            LEFT JOIN tmp_baz b
                ON %s
                AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                %s
                AND b.tip IS DISTINCT FROM k.tip
            LEFT JOIN isim_tamamlayici it
                ON COALESCE(k.numara, b.diger_numara) = it.numara
            ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
        )
        SELECT *
        FROM (
            SELECT * FROM eslesen_baz_merkezli
            UNION
            SELECT * FROM eslesen_karsibaz_merkezli
        ) final
        ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST;
        """,
                bazSelect,
                karsibazSelect,
                joinCondition,
                durumCondition,
                bazSelect,
                karsibazSelect,
                joinCondition,
                durumCondition
        );

        Query resultQuery = entityManager.createNativeQuery(eslesenSql);
        List<Object[]> rawResults = resultQuery.getResultList();

        if (isGsm) {
            return rawResults.stream()
                    .map(this::mapGsmToModel)
                    .toList();
        } else {
            return rawResults.stream()
                    .map(this::mapGprsToModel)
                    .toList();
        }
    }

    private KendiAralarindaDetayModel mapGsmToModel(Object[] row) {
        KendiAralarindaDetayModel m = new KendiAralarindaDetayModel();
        m.setBazTarih(convertToLocalDateTime(row[0]));
        m.setBazNumara((String) row[1]);
        m.setBazSure((String) row[2]);
        m.setBazTip((String) row[3]);
        m.setBaz((String) row[4]);
        m.setBazDurum((String) row[5]);
        m.setBazIsim((String) row[6]);
        m.setKarsibazTarih(convertToLocalDateTime(row[7]));
        m.setKarsibazNumara((String) row[8]);
        m.setKarsibazSure((String) row[9]);
        m.setKarsibazTip((String) row[10]);
        m.setKarsibaz((String) row[11]);
        m.setKarsibazDurum((String) row[12]);
        m.setKarsibazIsim((String) row[13]);
        return m;
    }

    private KendiAralarindaDetayModel mapGprsToModel(Object[] row) {
        KendiAralarindaDetayModel m = new KendiAralarindaDetayModel();
        m.setBazTarih(convertToLocalDateTime(row[0]));
        m.setBazNumara((String) row[1]);
        m.setBazSure((String) row[2]);
        m.setBazTip((String) row[3]);
        m.setBaz(null);
        m.setBazDurum(null);
        m.setBazIsim("");
        m.setKarsibazTarih(convertToLocalDateTime(row[7]));
        m.setKarsibazNumara((String) row[8]);
        m.setKarsibazSure((String) row[9]);
        m.setKarsibazTip((String) row[10]);
        m.setKarsibaz(null);
        m.setKarsibazDurum(null);
        m.setKarsibazIsim("");
        return m;
    }

//    @Transactional
//    public List<KendiAralarindaDetayModel> getTopluAralarindaOrtakImeiDetay(KendiAralarindaOrtakImeiDetayRequest request) {
//
//        if(request.getHedefImei() == null || request.getHedefImei().isBlank()){
//            return Collections.emptyList();
//        }
//
//        // Geçici tablo isimleri
//        String tmpBazTable = "tmp_baz";
//        String tmpKarsiBazTable = "tmp_karsibaz";
//
//        // 1. tmp_baz tablo işlemleri
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();
//
//        StringBuilder createTmpBazSql = new StringBuilder();
//        createTmpBazSql.append(String.format("""
//                CREATE TEMP TABLE %s AS
//                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
//                FROM baz.%s
//                WHERE excel_file_id = :excelFileId
//                  AND baz_kaynak = 'baz'
//                  AND imei = :hedefImei
//                  AND diger_numara IN (:digerHedefNumaralar)
//                  AND tarih IS NOT NULL AND tarih <> ''
//                """, tmpBazTable, request.getTable()));
//
//        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
//        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
//        tmpBazQuery.setParameter("hedefImei", request.getHedefImei());
//        tmpBazQuery.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());
//        tmpBazQuery.executeUpdate();
//
//        // 2. tmp_karsibaz tablo işlemleri
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();
//
//        StringBuilder createTmpKarsiBazSql = new StringBuilder();
//        createTmpKarsiBazSql.append(String.format("""
//                CREATE TEMP TABLE %s AS
//                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
//                FROM baz.%s
//                WHERE excel_file_id = :excelFileId
//                  AND baz_kaynak = 'karsiBaz'
//                  AND numara IN (:digerHedefNumaralar)
//                  AND imei = :hedefImei
//                  AND tarih IS NOT NULL AND tarih <> ''
//                """, tmpKarsiBazTable, request.getTable()));
//
//        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
//        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
//        tmpKarsiBazQuery.setParameter("hedefImei", request.getHedefImei());
//        tmpKarsiBazQuery.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());
//        tmpKarsiBazQuery.executeUpdate();
//
//        boolean bazColumn = isBazColumn(entityManager, "tmp_baz");
//        boolean bazColumnDurum = isBazColumnDurum(entityManager, "tmp_baz");
//
//        String bazSelect = bazColumn ? "b.baz AS baz," : "NULL AS baz,";
//        String karsibazSelect = bazColumn ? "k.baz AS karsibaz," : "NULL AS karsibaz,";
//        String bazSelectDurum = bazColumnDurum ? "b.durum AS baz_durum," : "NULL AS baz_durum,";
//        String karsibazSelectDurum = bazColumnDurum ? "k.durum AS karsibaz_durum," : "NULL AS karsibaz_durum,";
//        String andDurum = bazColumnDurum ? "AND b.durum = k.durum" : "";
//
//        // 3. Eşleşme sorgusu
//        String eslesenSql = String.format("""
//                WITH isim_tamamlayici AS (
//                 SELECT numara, MAX(isim_soyisim) AS dolu_isim
//                 FROM (
//                  SELECT numara, isim_soyisim FROM tmp_baz
//                  UNION ALL
//                  SELECT numara, isim_soyisim FROM tmp_karsibaz
//                ) t
//                 WHERE isim_soyisim IS NOT NULL
//                 GROUP BY numara
//                ),
//                eslesen_baz_merkezli AS (
//                 SELECT DISTINCT ON (b.id)
//                   b.baz_ts AS baz_tarih,
//                   COALESCE(b.numara, k.diger_numara) AS baz_numara,
//                   b.sure AS baz_sure,
//                   b.tip AS baz_tip,
//                   %s
//                   %s
//                   (SELECT DISTINCT ad || ' ' || soyad\s
//                   FROM baz.abonebilgileri ab\s
//                   WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
//                   LIMIT 1) AS baz_isim,
//
//                   k.karsibaz_ts AS karsibaz_tarih,
//                   COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
//                   k.sure AS karsibaz_sure,
//                   k.tip AS karsibaz_tip,
//                   %s
//                   %s
//                   COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim
//                 FROM tmp_baz b
//                 LEFT JOIN tmp_karsibaz k
//                   ON b.diger_numara = k.numara
//                   AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
//                   %s
//                   AND b.tip IS DISTINCT FROM k.tip
//                 LEFT JOIN isim_tamamlayici it
//                                     ON COALESCE(k.numara, b.diger_numara) = it.numara
//                 ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
//                ),
//                eslesen_karsibaz_merkezli AS (
//                 SELECT DISTINCT ON (k.id)
//                    b.baz_ts AS baz_tarih,
//                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
//                    b.sure AS baz_sure,
//                    b.tip AS baz_tip,
//                    %s
//                    %s
//                    (SELECT DISTINCT ad || ' ' || soyad\s
//                    FROM baz.abonebilgileri ab\s
//                    WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
//                    LIMIT 1) AS baz_isim,
//
//                   k.karsibaz_ts AS karsibaz_tarih,
//                   COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
//                   k.sure AS karsibaz_sure,
//                   k.tip AS karsibaz_tip,
//                   %s
//                   %s
//                   COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim
//                 FROM tmp_karsibaz k
//                 LEFT JOIN tmp_baz b
//                   ON k.diger_numara = b.numara
//                   AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
//                   %s
//                   AND b.tip IS DISTINCT FROM k.tip
//                 LEFT JOIN isim_tamamlayici it
//                   ON COALESCE(k.numara, b.diger_numara) = it.numara
//                 ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
//                )
//                SELECT *\s
//                FROM (
//                 SELECT * FROM eslesen_baz_merkezli
//                 UNION
//                 SELECT * FROM eslesen_karsibaz_merkezli
//                ) final
//                ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST;
//                """, bazSelect, bazSelectDurum, karsibazSelect, karsibazSelectDurum, andDurum, bazSelect, bazSelectDurum, karsibazSelect, karsibazSelectDurum, andDurum);
//
//
//        Query resultQuery = entityManager.createNativeQuery(eslesenSql);
//        List<Object[]> rawResults = resultQuery.getResultList();
//
//        return rawResults.stream().map(row -> {
//            KendiAralarindaDetayModel model = new KendiAralarindaDetayModel();
//            model.setBazTarih(convertToLocalDateTime(row[0]));
//            model.setBazNumara((String) row[1]);
//            model.setBazSure((String) row[2]);
//            model.setBazTip((String) row[3]);
//            model.setBaz((String) row[4]);
//            model.setBazDurum((String) row[5]);
//            model.setBazIsim((String) row[6]);
//
//            model.setKarsibazTarih(convertToLocalDateTime(row[7]));
//            model.setKarsibazNumara((String) row[8]);
//            model.setKarsibazSure((String) row[9]);
//            model.setKarsibazTip((String) row[10]);
//            model.setKarsibaz((String) row[11]);
//            model.setKarsibazDurum((String) row[12]);
//            model.setKarsibazIsim((String) row[13]);
//
//            return model;
//        }).toList();
//    }

    @Transactional
    public List<KendiAralarindaOrtakImeiGraphModel> getTopluAralarindaOrtakImeiGraph(KendiAralarindaOrtakImeiDetayRequest request) {
        String sql = """
                SELECT imei AS hedef_imei,
                   numara AS diger_hedef_numaralar,\s
                   tip,\s
                   count(*) as toplam_gorusme_sayisi
                   FROM baz.%s
                   WHERE excel_file_id = :excelFileId
                     AND baz_kaynak = 'baz'
                     AND imei = :hedefImei
                     AND numara IN (:digerHedefNumaralar)
                     AND tarih IS NOT NULL AND tarih <> ''
                   group by imei, numara, tip
                   order by imei\s
                """.formatted(request.getTable());

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("hedefImei", request.getHedefImei());
        query.setParameter("digerHedefNumaralar", request.getDigerHedefNumaralar());

        List<Object[]> results = query.getResultList();
        List<KendiAralarindaOrtakImeiGraphModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KendiAralarindaOrtakImeiGraphModel model = new KendiAralarindaOrtakImeiGraphModel();
            model.setHedefImei((String) row[0]);
            model.setDigerHedefNumara((String) row[1]);
            model.setTip((String) row[2]);
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    public List<KarsiTarafOrtakIrtibatModel> getTopluKarsiTarafOrtakIrtibat(String table, Long excelFileId) {
        String sql = """
                SELECT
                    STRING_AGG(DISTINCT numara, ', ') AS hedef_numaralar,
                    diger_numara AS ortak_numara,
                    COUNT(DISTINCT numara) AS hedef_numara_sayisi,
                    COUNT(*) AS toplam_gorusme_sayisi
                FROM baz.%s\s
                WHERE excel_file_id = :excelFileId
                     AND baz_kaynak = 'baz'
                     AND tip != 'Arandı Yönlendirme'
                     AND numara IS NOT NULL
                     AND diger_numara IS NOT NULL
                GROUP BY diger_numara
                HAVING COUNT(DISTINCT numara) > 1
                ORDER BY hedef_numara_sayisi desc
                """.formatted(table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);

        List<Object[]> results = query.getResultList();
        List<KarsiTarafOrtakIrtibatModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KarsiTarafOrtakIrtibatModel model = new KarsiTarafOrtakIrtibatModel();
            model.setHedefNumaralar((String) row[0]);
            model.setOrtakNumara((String) row[1]);
            model.setHedefNumaraSayisi(((Number) row[2]).intValue());
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public List<KendiAralarindaDetayModel> getTopluKarsiTarafOrtakIrtibatDetay(KarsiTarafOrtakIrtibatDetayRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz";
        String tmpKarsiBazTable = "tmp_karsibaz";

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'baz'
                  AND numara IN (:hedefNumaralar)
                  AND diger_numara = :ortakNumara
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpBazTable, request.getTable()));

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefNumaralar", request.getHedefNumaralar());
        tmpBazQuery.setParameter("ortakNumara", request.getOrtakNumara());
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        createTmpKarsiBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'karsiBaz'
                  AND numara = :ortakNumara
                  AND diger_numara IN (:hedefNumaralar)
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpKarsiBazTable, request.getTable()));

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefNumaralar", request.getHedefNumaralar());
        tmpKarsiBazQuery.setParameter("ortakNumara", request.getOrtakNumara());
        tmpKarsiBazQuery.executeUpdate();

        boolean bazColumn = isBazColumn(entityManager, "tmp_baz");
        boolean bazColumnDurum = isBazColumnDurum(entityManager, "tmp_baz");

        String bazSelect = bazColumn ? "b.baz AS baz," : "NULL AS baz,";
        String karsibazSelect = bazColumn ? "k.baz AS karsibaz," : "NULL AS karsibaz,";
        String bazSelectDurum = bazColumnDurum ? "b.durum AS baz_durum," : "NULL AS baz_durum,";
        String karsibazSelectDurum = bazColumnDurum ? "k.durum AS karsibaz_durum," : "NULL AS karsibaz_durum,";
        String andDurum = bazColumnDurum ? "AND b.durum = k.durum" : "";

        // 3. Eşleşme sorgusu
        StringBuilder eslesenSql = new StringBuilder();
        eslesenSql.append(String.format("""
                WITH isim_tamamlayici AS (
                 SELECT numara, MAX(isim_soyisim) AS dolu_isim
                 FROM (
                  SELECT numara, isim_soyisim FROM tmp_baz
                  UNION ALL
                  SELECT numara, isim_soyisim FROM tmp_karsibaz
                ) t
                 WHERE isim_soyisim IS NOT NULL
                 GROUP BY numara
                ),
                eslesen_baz_merkezli AS (
                 SELECT DISTINCT ON (b.id)
                   b.baz_ts AS baz_tarih,
                   COALESCE(b.numara, k.diger_numara) AS baz_numara,
                   b.sure AS baz_sure,
                   b.tip AS baz_tip,
                   %s
                   %s
                   (SELECT DISTINCT ad || ' ' || soyad\s
                   FROM baz.abonebilgileri ab\s
                   WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                   LIMIT 1) AS baz_isim,
                
                   k.karsibaz_ts AS karsibaz_tarih,
                   COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                   k.sure AS karsibaz_sure,
                   k.tip AS karsibaz_tip,
                   %s
                   %s
                   COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim
                 FROM tmp_baz b
                 LEFT JOIN tmp_karsibaz k
                   ON b.diger_numara = k.numara
                   AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                   %s
                   AND b.tip IS DISTINCT FROM k.tip
                 LEFT JOIN isim_tamamlayici it
                                     ON COALESCE(k.numara, b.diger_numara) = it.numara
                 ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ),
                eslesen_karsibaz_merkezli AS (
                 SELECT DISTINCT ON (k.id)
                    b.baz_ts AS baz_tarih,
                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
                    b.sure AS baz_sure,
                    b.tip AS baz_tip,
                    %s
                    %s
                    (SELECT DISTINCT ad || ' ' || soyad\s
                    FROM baz.abonebilgileri ab\s
                    WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                    LIMIT 1) AS baz_isim,
                
                   k.karsibaz_ts AS karsibaz_tarih,
                   COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                   k.sure AS karsibaz_sure,
                   k.tip AS karsibaz_tip,
                   %s
                   %s
                   COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim
                 FROM tmp_karsibaz k
                 LEFT JOIN tmp_baz b
                   ON k.diger_numara = b.numara
                   AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                   %s
                   AND b.tip IS DISTINCT FROM k.tip
                 LEFT JOIN isim_tamamlayici it
                   ON COALESCE(k.numara, b.diger_numara) = it.numara
                 ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                )
                SELECT *\s
                FROM (
                 SELECT * FROM eslesen_baz_merkezli
                 UNION
                 SELECT * FROM eslesen_karsibaz_merkezli
                ) final
                ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST;
                """, bazSelect, bazSelectDurum, karsibazSelect, karsibazSelectDurum, andDurum, bazSelect, bazSelectDurum, karsibazSelect, karsibazSelectDurum, andDurum));

        Query resultQuery = entityManager.createNativeQuery(String.valueOf(eslesenSql));
        List<Object[]> rawResults = resultQuery.getResultList();

        return rawResults.stream().map(row -> {
            KendiAralarindaDetayModel model = new KendiAralarindaDetayModel();
            model.setBazTarih(convertToLocalDateTime(row[0]));
            model.setBazNumara((String) row[1]);
            model.setBazSure((String) row[2]);
            model.setBazTip((String) row[3]);
            model.setBaz((String) row[4]);
            model.setBazDurum((String) row[5]);
            model.setBazIsim((String) row[6]);

            model.setKarsibazTarih(convertToLocalDateTime(row[7]));
            model.setKarsibazNumara((String) row[8]);
            model.setKarsibazSure((String) row[9]);
            model.setKarsibazTip((String) row[10]);
            model.setKarsibaz((String) row[11]);
            model.setKarsibazDurum((String) row[12]);
            model.setKarsibazIsim((String) row[13]);


            return model;
        }).toList();
    }

    @Transactional
    public List<KarsiTarafOrtakIrtibatGraphModel> getTopluKarsiTarafOrtakIrtibatGraph(KarsiTarafOrtakIrtibatDetayRequest request) {
        String sql = """
                SELECT diger_numara AS ortak_numara,
                   numara AS hedef_numara,
                   tip,
                   count(*) as toplam_gorusme_sayisi
                   FROM baz.gsmgorusme
                   WHERE excel_file_id = :excelFileId
                      AND baz_kaynak = 'baz'
                      AND diger_numara = :ortakNumara
                      AND numara IN (:hedefNumaralar)
                      AND tarih IS NOT NULL AND tarih <> ''
                   group by diger_numara, numara, tip
                   order by diger_numara
                """.formatted(request.getTable());

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("hedefNumaralar", request.getHedefNumaralar());
        query.setParameter("ortakNumara", request.getOrtakNumara());

        List<Object[]> results = query.getResultList();
        List<KarsiTarafOrtakIrtibatGraphModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KarsiTarafOrtakIrtibatGraphModel model = new KarsiTarafOrtakIrtibatGraphModel();
            model.setOrtakNumara((String) row[0]);
            model.setHedefNumara((String) row[1]);
            model.setTip((String) row[2]);
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public String getTopluKarsiTarafOrtakIrtibatHarita(KarsiTarafOrtakIrtibatDetayRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz_harita";
        String tmpKarsiBazTable = "tmp_karsibaz_harita";

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'baz'
                  AND numara IN (:hedefNumaralar)
                  AND diger_numara = :ortakNumara
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpBazTable, request.getTable()));

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefNumaralar", request.getHedefNumaralar());
        tmpBazQuery.setParameter("ortakNumara", request.getOrtakNumara());
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        createTmpKarsiBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                   AND baz_kaynak = 'karsiBaz'
                   AND numara = :ortakNumara
                   AND diger_numara IN (:hedefNumaralar)
                   AND tarih IS NOT NULL AND tarih <> ''
                """, tmpKarsiBazTable, request.getTable()));

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefNumaralar", request.getHedefNumaralar());
        tmpKarsiBazQuery.setParameter("ortakNumara", request.getOrtakNumara());
        tmpKarsiBazQuery.executeUpdate();

        // 3. Eşleşme sorgusu
        String eslesenGeoJsonSql = """
                WITH isim_tamamlayici AS (
                  SELECT numara, MAX(isim_soyisim) AS dolu_isim
                  FROM (
                     SELECT numara, isim_soyisim FROM tmp_baz_harita
                     UNION ALL
                     SELECT numara, isim_soyisim FROM tmp_karsibaz_harita
                  ) t
                  WHERE isim_soyisim IS NOT NULL
                  GROUP BY numara
                ),
                eslesen_baz_merkezli AS (
                   SELECT DISTINCT ON (b.id)
                      b.baz_ts AS baz_tarih,
                      COALESCE(b.numara, k.diger_numara) AS baz_numara,
                      b.sure AS baz_sure,
                      b.tip AS baz_tip,
                      b.baz AS baz,
                      b.durum AS baz_durum,
                      (SELECT DISTINCT ad || ' ' || soyad\s
                      FROM baz.abonebilgileri ab\s
                      WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                      LIMIT 1) AS baz_isim,
                      b.geom AS baz_geom,
                
                      k.karsibaz_ts AS karsibaz_tarih,
                      COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                      k.sure AS karsibaz_sure,
                      k.tip AS karsibaz_tip,
                      k.baz AS karsibaz,
                      COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                      k.durum AS karsibaz_durum,
                      k.geom AS karsibaz_geom
                   FROM tmp_baz_harita b
                   LEFT JOIN tmp_karsibaz_harita k
                      ON b.diger_numara = k.numara
                      AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                      AND b.durum = k.durum
                      AND b.tip IS DISTINCT FROM k.tip
                   LEFT JOIN isim_tamamlayici it
                       ON COALESCE(k.numara, b.diger_numara) = it.numara
                   ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ),
                eslesen_karsibaz_merkezli AS (
                   SELECT DISTINCT ON (k.id)
                       b.baz_ts AS baz_tarih,
                       COALESCE(b.numara, k.diger_numara) AS baz_numara,
                       b.sure AS baz_sure,
                       b.tip AS baz_tip,
                       b.baz AS baz,
                       b.durum AS baz_durum,
                       (SELECT DISTINCT ad || ' ' || soyad\s
                       FROM baz.abonebilgileri ab\s
                       WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                       LIMIT 1) AS baz_isim,
                       b.geom AS baz_geom,
                
                       k.karsibaz_ts AS karsibaz_tarih,
                       COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                       k.sure AS karsibaz_sure,
                       k.tip AS karsibaz_tip,
                       k.baz AS karsibaz,
                       COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                       k.durum AS karsibaz_durum,
                       k.geom AS karsibaz_geom       \s
                   FROM tmp_karsibaz_harita k
                   LEFT JOIN tmp_baz_harita b
                       ON k.diger_numara = b.numara
                       AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                       AND b.durum = k.durum
                       AND b.tip IS DISTINCT FROM k.tip
                   LEFT JOIN isim_tamamlayici it
                       ON COALESCE(k.numara, b.diger_numara) = it.numara
                   ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ), matched AS (
                   SELECT * FROM (SELECT * FROM eslesen_baz_merkezli
                       UNION
                          SELECT * FROM eslesen_karsibaz_merkezli
                          ) final
                       ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST
                )
                SELECT jsonb_build_object(
                       'type', 'FeatureCollection',
                       'features', jsonb_agg(
                         jsonb_build_object(
                          'type', 'Feature',
                          'geometry', NULL,
                          'properties', jsonb_build_object(
                             'baz_coord', ST_AsGeoJSON(baz_geom)::jsonb,
                             'baz_color', '#1f77b4',
                             'karsibaz_coord', ST_AsGeoJSON(karsibaz_geom)::jsonb,
                             'karsibaz_color', '#ff7f0e',
                             'baz_numara', baz_numara,
                             'baz_isim', baz_isim,
                             'baz_tip', baz_tip,
                             'baz', baz,
                             'baz_sure', baz_sure,
                             'baz_durum', baz_durum,
                             'karsibaz_numara', karsibaz_numara,
                             'karsibaz_isim', karsibaz_isim,
                             'karsibaz_tip', karsibaz_tip,
                             'karsibaz', karsibaz,
                             'karsibaz_sure', karsibaz_sure,
                             'karsibaz_durum', karsibaz_durum,
                             'baz_tarih', to_char(baz_tarih, 'YYYY-MM-DD HH24:MI:SS'),
                             'karsibaz_tarih', to_char(karsibaz_tarih, 'YYYY-MM-DD HH24:MI:SS')
                          )
                         )
                       )
                ) AS geojson
                FROM matched;
                """;

        Query query = entityManager.createNativeQuery(eslesenGeoJsonSql);
        Object result = query.getSingleResult();

        return result != null ? result.toString() : "{}";

    }

    public List<KarsiTarafOrtakTcModel> getTopluKarsiTarafOrtakTc(String table, Long excelFileId) {
        String sql = """
                SELECT
                 STRING_AGG(DISTINCT numara, ', ') AS hedef_numaralar,
                   tc_kimlik_no AS ortak_tcler,
                   COUNT(DISTINCT numara) AS hedef_numara_sayisi,
                   COUNT(*) AS toplam_gorusme_sayisi
                 FROM baz.%s\s
                 WHERE excel_file_id = :excelFileId
                    AND baz_kaynak = 'baz'
                    AND tip != 'Arandı Yönlendirme'
                    AND numara IS NOT NULL
                    AND tc_kimlik_no IS NOT NULL
                 GROUP BY tc_kimlik_no
                 HAVING COUNT(DISTINCT numara) > 1
                 ORDER BY hedef_numara_sayisi desc
                """.formatted(table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);

        List<Object[]> results = query.getResultList();
        List<KarsiTarafOrtakTcModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KarsiTarafOrtakTcModel model = new KarsiTarafOrtakTcModel();
            model.setHedefNumaralar((String) row[0]);
            model.setOrtakTcler((String) row[1]);
            model.setHedefNumaraSayisi(((Number) row[2]).intValue());
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public List<KendiAralarindaDetayModel> getTopluKarsiTarafOrtakTcDetay(KarsiTarafOrtakTcDetayRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz";
        String tmpKarsiBazTable = "tmp_karsibaz";

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'baz'
                  AND numara IN (:hedefNumaralar)
                  AND tc_kimlik_no = :ortakTcler
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpBazTable, request.getTable()));

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefNumaralar", request.getHedefNumaralar());
        tmpBazQuery.setParameter("ortakTcler", request.getOrtakTcler());
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        createTmpKarsiBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'karsiBaz'
                  AND tc_kimlik_no = :ortakTcler
                  AND diger_numara IN (:hedefNumaralar)
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpKarsiBazTable, request.getTable()));

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefNumaralar", request.getHedefNumaralar());
        tmpKarsiBazQuery.setParameter("ortakTcler", request.getOrtakTcler());
        tmpKarsiBazQuery.executeUpdate();

        boolean bazColumn = isBazColumn(entityManager, "tmp_baz");
        boolean bazColumnDurum = isBazColumnDurum(entityManager, "tmp_baz");

        String bazSelect = bazColumn ? "b.baz AS baz," : "NULL AS baz,";
        String karsibazSelect = bazColumn ? "k.baz AS karsibaz," : "NULL AS karsibaz,";
        String bazSelectDurum = bazColumnDurum ? "b.durum AS baz_durum," : "NULL AS baz_durum,";
        String karsibazSelectDurum = bazColumnDurum ? "k.durum AS karsibaz_durum," : "NULL AS karsibaz_durum,";
        String andDurum = bazColumnDurum ? "AND b.durum = k.durum" : "";

        // 3. Eşleşme sorgusu
        StringBuilder eslesenSql = new StringBuilder();
        eslesenSql.append(String.format("""
                WITH isim_tamamlayici AS (
                 SELECT numara, MAX(isim_soyisim) AS dolu_isim
                 FROM (
                  SELECT numara, isim_soyisim FROM tmp_baz
                  UNION ALL
                  SELECT numara, isim_soyisim FROM tmp_karsibaz
                ) t
                 WHERE isim_soyisim IS NOT NULL
                 GROUP BY numara
                ),
                eslesen_baz_merkezli AS (
                 SELECT DISTINCT ON (b.id)
                   b.baz_ts AS baz_tarih,
                   COALESCE(b.numara, k.diger_numara) AS baz_numara,
                   b.sure AS baz_sure,
                   b.tip AS baz_tip,
                   %s
                   %s
                   (SELECT DISTINCT ad || ' ' || soyad\s
                   FROM baz.abonebilgileri ab\s
                   WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                   LIMIT 1) AS baz_isim,
                
                   k.karsibaz_ts AS karsibaz_tarih,
                   COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                   k.sure AS karsibaz_sure,
                   k.tip AS karsibaz_tip,
                   %s
                   %s
                   COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim
                 FROM tmp_baz b
                 LEFT JOIN tmp_karsibaz k
                   ON b.diger_numara = k.numara
                   AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                   %s
                   AND b.tip IS DISTINCT FROM k.tip
                 LEFT JOIN isim_tamamlayici it
                                     ON COALESCE(k.numara, b.diger_numara) = it.numara
                 ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ),
                eslesen_karsibaz_merkezli AS (
                 SELECT DISTINCT ON (k.id)
                    b.baz_ts AS baz_tarih,
                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
                    b.sure AS baz_sure,
                    b.tip AS baz_tip,
                    %s
                    %s
                    (SELECT DISTINCT ad || ' ' || soyad\s
                    FROM baz.abonebilgileri ab\s
                    WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                    LIMIT 1) AS baz_isim,
                
                   k.karsibaz_ts AS karsibaz_tarih,
                   COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                   k.sure AS karsibaz_sure,
                   k.tip AS karsibaz_tip,
                   %s
                   %s
                   COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim
                 FROM tmp_karsibaz k
                 LEFT JOIN tmp_baz b
                   ON k.diger_numara = b.numara
                   AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                   %s
                   AND b.tip IS DISTINCT FROM k.tip
                 LEFT JOIN isim_tamamlayici it
                   ON COALESCE(k.numara, b.diger_numara) = it.numara
                 ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                )
                SELECT *\s
                FROM (
                 SELECT * FROM eslesen_baz_merkezli
                 UNION
                 SELECT * FROM eslesen_karsibaz_merkezli
                ) final
                ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST;
                """, bazSelect, bazSelectDurum, karsibazSelect, karsibazSelectDurum, andDurum, bazSelect, bazSelectDurum, karsibazSelect, karsibazSelectDurum, andDurum));

        Query resultQuery = entityManager.createNativeQuery(String.valueOf(eslesenSql));
        List<Object[]> rawResults = resultQuery.getResultList();

        return rawResults.stream().map(row -> {
            KendiAralarindaDetayModel model = new KendiAralarindaDetayModel();
            model.setBazTarih(convertToLocalDateTime(row[0]));
            model.setBazNumara((String) row[1]);
            model.setBazSure((String) row[2]);
            model.setBazTip((String) row[3]);
            model.setBaz((String) row[4]);
            model.setBazDurum((String) row[5]);
            model.setBazIsim((String) row[6]);

            model.setKarsibazTarih(convertToLocalDateTime(row[7]));
            model.setKarsibazNumara((String) row[8]);
            model.setKarsibazSure((String) row[9]);
            model.setKarsibazTip((String) row[10]);
            model.setKarsibaz((String) row[11]);
            model.setKarsibazDurum((String) row[12]);
            model.setKarsibazIsim((String) row[13]);

            return model;
        }).toList();
    }

    @Transactional
    public List<KarsiTarafOrtakTcGraphModel> getTopluKarsiTarafOrtakTcGraph(KarsiTarafOrtakTcDetayRequest request) {
        String sql = """
                SELECT tc_kimlik_no AS ortak_tc,
                numara AS hedef_numara,
                tip,
                count(*) as toplam_gorusme_sayisi
                FROM baz.gsmgorusme
                WHERE excel_file_id = :excelFileId
                   AND baz_kaynak = 'baz'
                   AND tc_kimlik_no = :ortakTcler
                   AND numara IN (:hedefNumaralar)
                   AND tarih IS NOT NULL AND tarih <> ''
                group by tc_kimlik_no, numara, tip
                order by tc_kimlik_no
                """.formatted(request.getTable());

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("hedefNumaralar", request.getHedefNumaralar());
        query.setParameter("ortakTcler", request.getOrtakTcler());

        List<Object[]> results = query.getResultList();
        List<KarsiTarafOrtakTcGraphModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KarsiTarafOrtakTcGraphModel model = new KarsiTarafOrtakTcGraphModel();
            model.setOrtakTc((String) row[0]);
            model.setHedefNumara((String) row[1]);
            model.setTip((String) row[2]);
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public String getTopluKarsiTarafOrtakTcHarita(KarsiTarafOrtakTcDetayRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz_harita";
        String tmpKarsiBazTable = "tmp_karsibaz_harita";

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                   AND baz_kaynak = 'baz'
                   AND numara IN (:hedefNumaralar)
                   AND tc_kimlik_no = :ortakTcler
                   AND tarih IS NOT NULL AND tarih <> ''
                """, tmpBazTable, request.getTable()));

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefNumaralar", request.getHedefNumaralar());
        tmpBazQuery.setParameter("ortakTcler", request.getOrtakTcler());
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        createTmpKarsiBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'karsiBaz'
                  AND tc_kimlik_no = :ortakTcler
                  AND diger_numara IN (:hedefNumaralar)
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpKarsiBazTable, request.getTable()));

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefNumaralar", request.getHedefNumaralar());
        tmpKarsiBazQuery.setParameter("ortakTcler", request.getOrtakTcler());
        tmpKarsiBazQuery.executeUpdate();

        // 3. Eşleşme sorgusu
        String eslesenGeoJsonSql = """
                WITH isim_tamamlayici AS (
                  SELECT numara, MAX(isim_soyisim) AS dolu_isim
                  FROM (
                     SELECT numara, isim_soyisim FROM tmp_baz_harita
                     UNION ALL
                     SELECT numara, isim_soyisim FROM tmp_karsibaz_harita
                  ) t
                  WHERE isim_soyisim IS NOT NULL
                  GROUP BY numara
                ),
                eslesen_baz_merkezli AS (
                   SELECT DISTINCT ON (b.id)
                      b.baz_ts AS baz_tarih,
                      COALESCE(b.numara, k.diger_numara) AS baz_numara,
                      b.sure AS baz_sure,
                      b.tip AS baz_tip,
                      b.baz AS baz,
                      b.durum AS baz_durum,
                      (SELECT DISTINCT ad || ' ' || soyad\s
                      FROM baz.abonebilgileri ab\s
                      WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                      LIMIT 1) AS baz_isim,
                      b.geom AS baz_geom,
                
                      k.karsibaz_ts AS karsibaz_tarih,
                      COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                      k.sure AS karsibaz_sure,
                      k.tip AS karsibaz_tip,
                      k.baz AS karsibaz,
                      COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                      k.durum AS karsibaz_durum,
                      k.geom AS karsibaz_geom
                   FROM tmp_baz_harita b
                   LEFT JOIN tmp_karsibaz_harita k
                      ON b.diger_numara = k.numara
                      AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                      AND b.durum = k.durum
                      AND b.tip IS DISTINCT FROM k.tip
                   LEFT JOIN isim_tamamlayici it
                      ON COALESCE(k.numara, b.diger_numara) = it.numara
                   ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ),
                eslesen_karsibaz_merkezli AS (
                   SELECT DISTINCT ON (k.id)
                      b.baz_ts AS baz_tarih,
                      COALESCE(b.numara, k.diger_numara) AS baz_numara,
                      b.sure AS baz_sure,
                      b.tip AS baz_tip,
                      b.baz AS baz,
                      b.durum AS baz_durum,
                      (SELECT DISTINCT ad || ' ' || soyad\s
                      FROM baz.abonebilgileri ab\s
                      WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                      LIMIT 1) AS baz_isim,
                      b.geom AS baz_geom,
                
                      k.karsibaz_ts AS karsibaz_tarih,
                      COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                      k.sure AS karsibaz_sure,
                      k.tip AS karsibaz_tip,
                      k.baz AS karsibaz,
                      COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                      k.durum AS karsibaz_durum,
                      k.geom AS karsibaz_geom       \s
                   FROM tmp_karsibaz_harita k
                   LEFT JOIN tmp_baz_harita b
                      ON k.diger_numara = b.numara
                      AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                      AND b.durum = k.durum
                      AND b.tip IS DISTINCT FROM k.tip
                   LEFT JOIN isim_tamamlayici it
                      ON COALESCE(k.numara, b.diger_numara) = it.numara
                   ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ), matched AS (
                   SELECT * FROM (SELECT * FROM eslesen_baz_merkezli
                     UNION
                   SELECT * FROM eslesen_karsibaz_merkezli
                     ) final
                   ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST
                )
                SELECT jsonb_build_object(
                  'type', 'FeatureCollection',
                  'features', jsonb_agg(
                    jsonb_build_object(
                       'type', 'Feature',
                       'geometry', NULL,
                       'properties', jsonb_build_object(
                          'baz_coord', ST_AsGeoJSON(baz_geom)::jsonb,
                          'baz_color', '#1f77b4',
                          'karsibaz_coord', ST_AsGeoJSON(karsibaz_geom)::jsonb,
                          'karsibaz_color', '#ff7f0e',
                          'baz_numara', baz_numara,
                          'baz_isim', baz_isim,
                          'baz_tip', baz_tip,
                          'baz', baz,
                          'baz_sure', baz_sure,
                          'baz_durum', baz_durum,
                          'karsibaz_numara', karsibaz_numara,
                          'karsibaz_isim', karsibaz_isim,
                          'karsibaz_tip', karsibaz_tip,
                          'karsibaz', karsibaz,
                          'karsibaz_sure', karsibaz_sure,
                          'karsibaz_durum', karsibaz_durum,
                          'baz_tarih', to_char(baz_tarih, 'YYYY-MM-DD HH24:MI:SS'),
                          'karsibaz_tarih', to_char(karsibaz_tarih, 'YYYY-MM-DD HH24:MI:SS')
                       )
                    )
                  )
                ) AS geojson
                FROM matched;
                """;

        Query query = entityManager.createNativeQuery(eslesenGeoJsonSql);
        Object result = query.getSingleResult();

        return result != null ? result.toString() : "{}";

    }

    public List<KarsiTarafOrtakImeiModel> getTopluKarsiTarafOrtakImei(String table, Long excelFileId) {
        String sql = """
                SELECT
                 STRING_AGG(DISTINCT diger_numara, ', ') AS hedef_numara,
                    imei AS ortak_imei,
                    COUNT(DISTINCT diger_numara) AS hedef_imei_sayisi,
                    COUNT(*) AS toplam_gorusme_sayisi
                 FROM baz.gsmgorusme\s
                 WHERE excel_file_id = :excelFileId
                    AND baz_kaynak = 'karsiBaz'
                    AND tip != 'Arandı Yönlendirme'
                    AND diger_numara IS NOT NULL
                    AND imei IS NOT NULL
                 GROUP BY imei
                 HAVING COUNT(DISTINCT diger_numara) > 1
                 ORDER BY hedef_imei_sayisi desc
                """.formatted(table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);

        List<Object[]> results = query.getResultList();
        List<KarsiTarafOrtakImeiModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KarsiTarafOrtakImeiModel model = new KarsiTarafOrtakImeiModel();
            model.setHedefNumaralar((String) row[0]);
            model.setOrtakImei((String) row[1]);
            model.setHedefNumaraSayisi(((Number) row[2]).intValue());
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public List<KendiAralarindaDetayModel> getTopluKarsiTarafOrtakImeiDetay(KarsiTarafOrtakImeiDetayRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz";
        String tmpKarsiBazTable = "tmp_karsibaz";

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'baz'
                  AND numara IN (:hedefNumara)
                  AND imei = :ortakImei
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpBazTable, request.getTable()));

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefNumara", request.getHedefNumara());
        tmpBazQuery.setParameter("ortakImei", request.getOrtakImei());
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        createTmpKarsiBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                   AND baz_kaynak = 'karsiBaz'
                   AND imei = :ortakImei
                   AND diger_numara IN (:hedefNumara)
                   AND tarih IS NOT NULL AND tarih <> ''
                """, tmpKarsiBazTable, request.getTable()));

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefNumara", request.getHedefNumara());
        tmpKarsiBazQuery.setParameter("ortakImei", request.getOrtakImei());
        tmpKarsiBazQuery.executeUpdate();

        boolean bazColumn = isBazColumn(entityManager, "tmp_baz");

        String bazSelect = bazColumn ? "b.baz AS baz," : "NULL AS baz,";
        String karsibazSelect = bazColumn ? "k.baz AS karsibaz," : "NULL AS karsibaz,";

        // 3. Eşleşme sorgusu
        String eslesenSql = String.format("""
                WITH isim_tamamlayici AS (
                  SELECT numara, MAX(isim_soyisim) AS dolu_isim
                  FROM (
                     SELECT numara, isim_soyisim FROM tmp_baz
                     UNION ALL
                     SELECT numara, isim_soyisim FROM tmp_karsibaz
                  ) t
                  WHERE isim_soyisim IS NOT NULL
                  GROUP BY numara
                ),
                eslesen_baz_merkezli AS (
                  SELECT DISTINCT ON (b.id)
                     b.baz_ts AS baz_tarih,
                     COALESCE(b.numara, k.diger_numara) AS baz_numara,
                     b.sure AS baz_sure,
                     b.tip AS baz_tip,
                     %s
                     b.durum AS baz_durum,
                     (SELECT DISTINCT ad || ' ' || soyad\s
                     FROM baz.abonebilgileri ab\s
                     WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                     LIMIT 1) AS baz_isim,
                
                     k.karsibaz_ts AS karsibaz_tarih,
                     COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                     k.sure AS karsibaz_sure,
                     k.tip AS karsibaz_tip,
                     %s
                     COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                     k.durum AS karsibaz_durum
                  FROM tmp_baz b
                  LEFT JOIN tmp_karsibaz k
                     ON b.diger_numara = k.numara
                     AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                     AND b.durum = k.durum
                     AND b.tip IS DISTINCT FROM k.tip
                  LEFT JOIN isim_tamamlayici it
                     ON COALESCE(k.numara, b.diger_numara) = it.numara
                  ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ),
                eslesen_karsibaz_merkezli AS (
                   SELECT DISTINCT ON (k.id)
                      b.baz_ts AS baz_tarih,
                      COALESCE(b.numara, k.diger_numara) AS baz_numara,
                      b.sure AS baz_sure,
                      b.tip AS baz_tip,
                      %s
                      b.durum AS baz_durum,
                      (SELECT DISTINCT ad || ' ' || soyad\s
                      FROM baz.abonebilgileri ab\s
                      WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                      LIMIT 1) AS baz_isim,
                
                      k.karsibaz_ts AS karsibaz_tarih,
                      COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                      k.sure AS karsibaz_sure,
                      k.tip AS karsibaz_tip,
                      %s
                      COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                      k.durum AS karsibaz_durum
                   FROM tmp_karsibaz k
                   LEFT JOIN tmp_baz b
                      ON k.diger_numara = b.numara
                      AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                      AND b.durum = k.durum
                      AND b.tip IS DISTINCT FROM k.tip
                   LEFT JOIN isim_tamamlayici it
                       ON COALESCE(k.numara, b.diger_numara) = it.numara
                   ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                )
                SELECT *\s
                FROM (
                   SELECT * FROM eslesen_baz_merkezli
                   UNION
                   SELECT * FROM eslesen_karsibaz_merkezli
                ) final
                ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST;
                """, bazSelect, karsibazSelect, bazSelect, karsibazSelect);

        Query resultQuery = entityManager.createNativeQuery(eslesenSql);
        List<Object[]> rawResults = resultQuery.getResultList();

        return rawResults.stream().map(row -> {
            KendiAralarindaDetayModel model = new KendiAralarindaDetayModel();
            model.setBazTarih(convertToLocalDateTime(row[0]));
            model.setBazNumara((String) row[1]);
            model.setBazSure((String) row[2]);
            model.setBazTip((String) row[3]);
            model.setBaz((String) row[4]);
            model.setBazDurum((String) row[5]);
            model.setBazIsim((String) row[6]);

            model.setKarsibazTarih(convertToLocalDateTime(row[7]));
            model.setKarsibazNumara((String) row[8]);
            model.setKarsibazSure((String) row[9]);
            model.setKarsibazTip((String) row[10]);
            model.setKarsibaz((String) row[11]);
            model.setKarsibazIsim((String) row[12]);
            model.setKarsibazDurum((String) row[13]);

            return model;
        }).toList();
    }

    @Transactional
    public List<KarsiTarafOrtakImeiGraphModel> getTopluKarsiTarafOrtakImeiGraph(KarsiTarafOrtakImeiDetayRequest request) {
        String sql = """
                SELECT imei AS ortak_imei,
                diger_numara AS hedef_numara,
                tip,
                count(*) as toplam_gorusme_sayisi
                FROM baz.gsmgorusme
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'karsiBaz'
                  AND imei = :ortakImei
                  AND diger_numara IN (:hedefNumara)
                  AND tarih IS NOT NULL AND tarih <> ''
                group by imei, diger_numara, tip
                order by imei
                """.formatted(request.getTable());

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("hedefNumara", request.getHedefNumara());
        query.setParameter("ortakImei", request.getOrtakImei());

        List<Object[]> results = query.getResultList();
        List<KarsiTarafOrtakImeiGraphModel> list = new ArrayList<>();

        for (Object[] row : results) {
            KarsiTarafOrtakImeiGraphModel model = new KarsiTarafOrtakImeiGraphModel();
            model.setOrtakImei((String) row[0]);
            model.setHedefNumara((String) row[1]);
            model.setTip((String) row[2]);
            model.setToplamGorusmeSayisi(((Number) row[3]).intValue());
            list.add(model);
        }

        return list;
    }

    @Transactional
    public String getTopluKarsiTarafOrtakImeiHarita(KarsiTarafOrtakImeiDetayRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz_harita";
        String tmpKarsiBazTable = "tmp_karsibaz_harita";

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'baz'
                  AND numara IN (:hedefNumara)
                  AND imei = :ortakImei
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpBazTable, request.getTable()));

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("hedefNumara", request.getHedefNumara());
        tmpBazQuery.setParameter("ortakImei", request.getOrtakImei());
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        createTmpKarsiBazSql.append(String.format("""
                CREATE TEMP TABLE %s AS
                SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                FROM baz.%s
                WHERE excel_file_id = :excelFileId
                  AND baz_kaynak = 'karsiBaz'
                  AND imei = :ortakImei
                  AND diger_numara IN (:hedefNumara)
                  AND tarih IS NOT NULL AND tarih <> ''
                """, tmpKarsiBazTable, request.getTable()));

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("hedefNumara", request.getHedefNumara());
        tmpKarsiBazQuery.setParameter("ortakImei", request.getOrtakImei());
        tmpKarsiBazQuery.executeUpdate();

        // 3. Eşleşme sorgusu
        String eslesenGeoJsonSql = """
                WITH isim_tamamlayici AS (
                  SELECT numara, MAX(isim_soyisim) AS dolu_isim
                  FROM (
                                    SELECT numara, isim_soyisim FROM tmp_baz_harita
                                    UNION ALL
                                    SELECT numara, isim_soyisim FROM tmp_karsibaz_harita
                  ) t
                  WHERE isim_soyisim IS NOT NULL
                  GROUP BY numara
                ),
                eslesen_baz_merkezli AS (
                  SELECT DISTINCT ON (b.id)
                                    b.baz_ts AS baz_tarih,
                                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
                                    b.sure AS baz_sure,
                                    b.tip AS baz_tip,
                                    b.baz AS baz,
                                    b.durum AS baz_durum,
                                    (SELECT DISTINCT ad || ' ' || soyad\s
                                     FROM baz.abonebilgileri ab\s
                                     WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                                     LIMIT 1) AS baz_isim,
                                    b.geom AS baz_geom,
                
                                    k.karsibaz_ts AS karsibaz_tarih,
                                    COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                                    k.sure AS karsibaz_sure,
                                    k.tip AS karsibaz_tip,
                                    k.baz AS karsibaz,
                                    COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                                    k.durum AS karsibaz_durum,
                                    k.geom AS karsibaz_geom
                  FROM tmp_baz_harita b
                  LEFT JOIN tmp_karsibaz_harita k
                                    ON b.diger_numara = k.numara
                                    AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                                    AND b.durum = k.durum
                                    AND b.tip IS DISTINCT FROM k.tip
                  LEFT JOIN isim_tamamlayici it
                                    ON COALESCE(k.numara, b.diger_numara) = it.numara
                  ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ),
                eslesen_karsibaz_merkezli AS (
                  SELECT DISTINCT ON (k.id)
                                    b.baz_ts AS baz_tarih,
                                    COALESCE(b.numara, k.diger_numara) AS baz_numara,
                                    b.sure AS baz_sure,
                                    b.tip AS baz_tip,
                                    b.baz AS baz,
                                    b.durum AS baz_durum,
                                    (SELECT DISTINCT ad || ' ' || soyad\s
                                     FROM baz.abonebilgileri ab\s
                                     WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
                                     LIMIT 1) AS baz_isim,
                                     b.geom AS baz_geom,
                
                                    k.karsibaz_ts AS karsibaz_tarih,
                                    COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                                    k.sure AS karsibaz_sure,
                                    k.tip AS karsibaz_tip,
                                    k.baz AS karsibaz,
                                    COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
                                    k.durum AS karsibaz_durum,
                                    k.geom AS karsibaz_geom       \s
                  FROM tmp_karsibaz_harita k
                  LEFT JOIN tmp_baz_harita b
                                    ON k.diger_numara = b.numara
                                    AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
                                    AND b.durum = k.durum
                                    AND b.tip IS DISTINCT FROM k.tip
                  LEFT JOIN isim_tamamlayici it
                                    ON COALESCE(k.numara, b.diger_numara) = it.numara
                  ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
                ), matched AS (
                  SELECT * FROM (SELECT * FROM eslesen_baz_merkezli
                                              UNION
                                             SELECT * FROM eslesen_karsibaz_merkezli
                                             ) final
                   ORDER BY COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST
                )
                SELECT jsonb_build_object(
                   'type', 'FeatureCollection',
                   'features', jsonb_agg(
                     jsonb_build_object(
                       'type', 'Feature',
                       'geometry', NULL,
                       'properties', jsonb_build_object(
                          'baz_coord', ST_AsGeoJSON(baz_geom)::jsonb,
                          'baz_color', '#1f77b4',
                          'karsibaz_coord', ST_AsGeoJSON(karsibaz_geom)::jsonb,
                          'karsibaz_color', '#ff7f0e',
                          'baz_numara', baz_numara,
                          'baz_isim', baz_isim,
                          'baz_tip', baz_tip,
                          'baz', baz,
                          'baz_sure', baz_sure,
                          'baz_durum', baz_durum,
                          'karsibaz_numara', karsibaz_numara,
                          'karsibaz_isim', karsibaz_isim,
                          'karsibaz_tip', karsibaz_tip,
                          'karsibaz', karsibaz,
                          'karsibaz_sure', karsibaz_sure,
                          'karsibaz_durum', karsibaz_durum,
                          'baz_tarih', to_char(baz_tarih, 'YYYY-MM-DD HH24:MI:SS'),
                          'karsibaz_tarih', to_char(karsibaz_tarih, 'YYYY-MM-DD HH24:MI:SS')
                       )
                     )
                   )
                ) AS geojson
                FROM matched;
                """;

        Query query = entityManager.createNativeQuery(eslesenGeoJsonSql);
        Object result = query.getSingleResult();

        return result != null ? result.toString() : "{}";

    }

    private LocalDateTime convertToLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime();
        } else if (value instanceof Instant instant) {
            return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
        } else {
            throw new IllegalArgumentException("Unsupported time type: " + value.getClass());
        }
    }

    private boolean isBazColumn(EntityManager entityManager, String tableName) {
        String sql = """
                    SELECT column_name
                    FROM information_schema.columns
                    WHERE table_name = :tableName
                    AND column_name = 'baz'
                    LIMIT 1
                """;

        List<?> result = entityManager.createNativeQuery(sql)
                .setParameter("tableName", tableName.toLowerCase())
                .getResultList();

        return !result.isEmpty();
    }

    private boolean isBazColumnDurum(EntityManager entityManager, String tableName) {
        String sql = """
                    SELECT column_name
                    FROM information_schema.columns
                    WHERE table_name = :tableName
                    AND column_name = 'durum'
                    LIMIT 1
                """;

        List<?> result = entityManager.createNativeQuery(sql)
                .setParameter("tableName", tableName.toLowerCase())
                .getResultList();

        return !result.isEmpty();
    }

}
