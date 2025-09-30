package com.siber.siberanaliz.repository.hts.karsiliklianaliz;

import com.siber.siberanaliz.model.hts.karsiliklianaliz.KarsilikliTemasModel;
import com.siber.siberanaliz.model.hts.karsiliklianaliz.request.KarsilikliTemasRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Repository
public class KarsilikliAnalizRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<String> getKarsiNumara(Long excelFileId, String numara, String bazKaynak) {
        String sql;

        if ("baz".equalsIgnoreCase(bazKaynak)) {
            sql = """
            SELECT DISTINCT numara
            FROM baz.gsmgorusme
            WHERE excel_file_id = :excelFileId
              AND baz_kaynak = 'baz'
              AND tip != 'Arandı Yönlendirme'
              AND numara IS NOT NULL
              AND numara <> ''
        """;
        } else if ("karsiBaz".equalsIgnoreCase(bazKaynak)) {
            sql = """
            SELECT numara
            FROM baz.gsmgorusme
            WHERE excel_file_id = :excelFileId
              AND baz_kaynak = 'karsiBaz'
              AND diger_numara = :numara
              AND tip != 'Arandı Yönlendirme'
              AND numara IS NOT NULL
              AND numara <> ''
            GROUP BY numara
            ORDER BY COUNT(*) DESC
        """;
        } else {
            throw new IllegalArgumentException("Geçersiz bazKaynak: " + bazKaynak);
        }

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);

        if ("karsiBaz".equalsIgnoreCase(bazKaynak)) {
            query.setParameter("numara", numara);
        }

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    @Transactional
    public List<KarsilikliTemasModel> getKarsilikliTemas(KarsilikliTemasRequest request) {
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
          AND numara = :numara
          AND diger_numara = :digerNumara
          AND tarih IS NOT NULL AND tarih <> ''
    """, tmpBazTable, request.getTable()));

        if (request.getTarih1() != null && request.getTarih2() != null) {
            createTmpBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            createTmpBazSql.append("""
          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
          BETWEEN :saat1 AND :saat2
        """);
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            createTmpBazSql.append(" AND tip NOT IN (:tipler) ");
        }

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("numara", request.getNumara());
        tmpBazQuery.setParameter("digerNumara", request.getDigerNumara());
        if (request.getTarih1() != null && request.getTarih2() != null) {
            tmpBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            tmpBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            tmpBazQuery.setParameter("saat1", request.getSaat1().toString());
            tmpBazQuery.setParameter("saat2", request.getSaat2().toString());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            tmpBazQuery.setParameter("tipler", request.getTip());
        }
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        if ("baz".equalsIgnoreCase(request.getBazKaynak())) {
            createTmpKarsiBazSql.append(String.format("""
                        CREATE TEMP TABLE %s AS
                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'baz'
                          AND numara = :digerNumara
                          AND diger_numara = :numara
                          AND tarih IS NOT NULL AND tarih <> ''
                    """, tmpKarsiBazTable, request.getTable()));
        } else if ("karsiBaz".equalsIgnoreCase(request.getBazKaynak())) {
            createTmpKarsiBazSql.append(String.format("""
                        CREATE TEMP TABLE %s AS
                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'karsiBaz'
                          AND numara = :digerNumara
                          AND diger_numara = :numara
                          AND tarih IS NOT NULL AND tarih <> ''
                    """, tmpKarsiBazTable, request.getTable()));
        } else {
            throw new IllegalArgumentException("Geçersiz bazKaynak: " + request.getBazKaynak());
        }

        if (request.getTarih1() != null && request.getTarih2() != null) {
            createTmpKarsiBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            createTmpKarsiBazSql.append("""
          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
          BETWEEN :saat1 AND :saat2
        """);
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            createTmpKarsiBazSql.append(" AND tip NOT IN (:tipler) ");
        }

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("numara", request.getNumara());
        tmpKarsiBazQuery.setParameter("digerNumara", request.getDigerNumara());
        if (request.getTarih1() != null && request.getTarih2() != null) {
            tmpKarsiBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            tmpKarsiBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            tmpKarsiBazQuery.setParameter("saat1", request.getSaat1().toString());
            tmpKarsiBazQuery.setParameter("saat2", request.getSaat2().toString());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            tmpKarsiBazQuery.setParameter("tipler", request.getTip());
        }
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
                        b.isim_soyisim AS karsibaz_isim,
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
                        b.isim_soyisim AS karsibaz_isim,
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
            KarsilikliTemasModel model = new KarsilikliTemasModel();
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

    public List<String> getKarsilikliTemasTipler(String table, Long excelFileId, String numara, String bazKaynak){
        String sql = String.format("""
        SELECT DISTINCT tip
        FROM baz.%s
        WHERE excel_file_id = :excelFileId
          AND numara = :numara
          AND baz_kaynak = :bazKaynak
    """, table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("numara", numara);
        query.setParameter("bazKaynak", bazKaynak);

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

    @Transactional
    public String getKarsilikliTemasHarita(KarsilikliTemasRequest request) {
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
          AND numara = :numara
          AND diger_numara = :digerNumara
          AND tarih IS NOT NULL AND tarih <> ''
    """, tmpBazTable, request.getTable()));

        if (request.getTarih1() != null && request.getTarih2() != null) {
            createTmpBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            createTmpBazSql.append("""
          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
          BETWEEN :saat1 AND :saat2
        """);
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            createTmpBazSql.append(" AND tip NOT IN (:tipler) ");
        }

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("numara", request.getNumara());
        tmpBazQuery.setParameter("digerNumara", request.getDigerNumara());
        if (request.getTarih1() != null && request.getTarih2() != null) {
            tmpBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            tmpBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            tmpBazQuery.setParameter("saat1", request.getSaat1().toString());
            tmpBazQuery.setParameter("saat2", request.getSaat2().toString());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            tmpBazQuery.setParameter("tipler", request.getTip());
        }
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        if ("baz".equalsIgnoreCase(request.getBazKaynak())) {
            createTmpKarsiBazSql.append(String.format("""
                        CREATE TEMP TABLE %s AS
                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'baz'
                          AND numara = :digerNumara
                          AND diger_numara = :numara
                          AND tarih IS NOT NULL AND tarih <> ''
                    """, tmpKarsiBazTable, request.getTable()));
        } else if ("karsiBaz".equalsIgnoreCase(request.getBazKaynak())) {
            createTmpKarsiBazSql.append(String.format("""
                        CREATE TEMP TABLE %s AS
                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'karsiBaz'
                          AND numara = :digerNumara
                          AND diger_numara = :numara
                          AND tarih IS NOT NULL AND tarih <> ''
                    """, tmpKarsiBazTable, request.getTable()));
        } else {
            throw new IllegalArgumentException("Geçersiz bazKaynak: " + request.getBazKaynak());
        }

        if (request.getTarih1() != null && request.getTarih2() != null) {
            createTmpKarsiBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            createTmpKarsiBazSql.append("""
          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
          BETWEEN :saat1 AND :saat2
        """);
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            createTmpKarsiBazSql.append(" AND tip NOT IN (:tipler) ");
        }

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("numara", request.getNumara());
        tmpKarsiBazQuery.setParameter("digerNumara", request.getDigerNumara());
        if (request.getTarih1() != null && request.getTarih2() != null) {
            tmpKarsiBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            tmpKarsiBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            tmpKarsiBazQuery.setParameter("saat1", request.getSaat1().toString());
            tmpKarsiBazQuery.setParameter("saat2", request.getSaat2().toString());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            tmpKarsiBazQuery.setParameter("tipler", request.getTip());
        }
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

//    @Transactional
//    public List<KarsilikliTemasModel> getOrtakKarsilikliTemas(KarsilikliTemasRequest request) {
//        // Geçici tablo isimleri
//        String tmpBazTable = "tmp_baz";
//        String tmpKarsiBazTable = "tmp_karsibaz";
//
//        // 1. tmp_baz tablo işlemleri
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();
//
//        StringBuilder createTmpBazSql = new StringBuilder();
//        createTmpBazSql.append(String.format("""
//        CREATE TEMP TABLE %s AS
//        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
//        FROM baz.%s
//        WHERE excel_file_id = :excelFileId
//          AND baz_kaynak = 'baz'
//          AND numara = :numara
//          AND diger_numara = :digerNumara
//          AND tarih IS NOT NULL AND tarih <> ''
//    """, tmpBazTable, request.getTable()));
//
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            createTmpBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
//        }
//        if (request.getSaat1() != null && request.getSaat2() != null) {
//            createTmpBazSql.append("""
//          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
//          BETWEEN :saat1 AND :saat2
//        """);
//        }
//        if (request.getTip() != null && !request.getTip().isEmpty()) {
//            createTmpBazSql.append(" AND tip NOT IN (:tipler) ");
//        }
//
//        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
//        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
//        tmpBazQuery.setParameter("numara", request.getNumara());
//        tmpBazQuery.setParameter("digerNumara", request.getDigerNumara());
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            tmpBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
//            tmpBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
//        }
//        if (request.getSaat1() != null && request.getSaat2() != null) {
//            tmpBazQuery.setParameter("saat1", request.getSaat1().toString());
//            tmpBazQuery.setParameter("saat2", request.getSaat2().toString());
//        }
//        if (request.getTip() != null && !request.getTip().isEmpty()) {
//            tmpBazQuery.setParameter("tipler", request.getTip());
//        }
//        tmpBazQuery.executeUpdate();
//
//        // 2. tmp_karsibaz tablo işlemleri
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();
//
//        StringBuilder createTmpKarsiBazSql = new StringBuilder();
//        if ("baz".equalsIgnoreCase(request.getBazKaynak())) {
//            createTmpKarsiBazSql.append(String.format("""
//                        CREATE TEMP TABLE %s AS
//                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
//                        FROM baz.%s
//                        WHERE excel_file_id = :excelFileId
//                          AND baz_kaynak = 'baz'
//                          AND numara = :digerNumara
//                          AND diger_numara = :numara
//                          AND tarih IS NOT NULL AND tarih <> ''
//                    """, tmpKarsiBazTable, request.getTable()));
//        } else if ("karsiBaz".equalsIgnoreCase(request.getBazKaynak())) {
//            createTmpKarsiBazSql.append(String.format("""
//                        CREATE TEMP TABLE %s AS
//                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
//                        FROM baz.%s
//                        WHERE excel_file_id = :excelFileId
//                          AND baz_kaynak = 'karsiBaz'
//                          AND numara = :digerNumara
//                          AND diger_numara = :numara
//                          AND tarih IS NOT NULL AND tarih <> ''
//                    """, tmpKarsiBazTable, request.getTable()));
//        } else {
//            throw new IllegalArgumentException("Geçersiz bazKaynak: " + request.getBazKaynak());
//        }
//
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            createTmpKarsiBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
//        }
//        if (request.getSaat1() != null && request.getSaat2() != null) {
//            createTmpKarsiBazSql.append("""
//          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
//          BETWEEN :saat1 AND :saat2
//        """);
//        }
//        if (request.getTip() != null && !request.getTip().isEmpty()) {
//            createTmpKarsiBazSql.append(" AND tip NOT IN (:tipler) ");
//        }
//
//        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
//        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
//        tmpKarsiBazQuery.setParameter("numara", request.getNumara());
//        tmpKarsiBazQuery.setParameter("digerNumara", request.getDigerNumara());
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            tmpKarsiBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
//            tmpKarsiBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
//        }
//        if (request.getSaat1() != null && request.getSaat2() != null) {
//            tmpKarsiBazQuery.setParameter("saat1", request.getSaat1().toString());
//            tmpKarsiBazQuery.setParameter("saat2", request.getSaat2().toString());
//        }
//        if (request.getTip() != null && !request.getTip().isEmpty()) {
//            tmpKarsiBazQuery.setParameter("tipler", request.getTip());
//        }
//        tmpKarsiBazQuery.executeUpdate();
//
//        boolean bazColumn = isBazColumn(entityManager, "tmp_baz");
//
//        String bazSelect = bazColumn ? "b.baz AS baz," : "NULL AS baz,";
//        String karsibazSelect = bazColumn ? "k.baz AS karsibaz," : "NULL AS karsibaz,";
//
//        // 3. Eşleşme sorgusu
//        String eslesenSql = String.format("""
//                WITH isim_tamamlayici AS (
//                    SELECT numara, MAX(isim_soyisim) AS dolu_isim
//                    FROM (
//                        SELECT numara, isim_soyisim FROM tmp_baz
//                        UNION ALL
//                        SELECT numara, isim_soyisim FROM tmp_karsibaz
//                    ) t
//                    WHERE isim_soyisim IS NOT NULL
//                    GROUP BY numara
//                ),
//                eslesen_baz_merkezli AS (
//                    SELECT DISTINCT ON (b.id)
//                        b.baz_ts AS baz_tarih,
//                        COALESCE(b.numara, k.diger_numara) AS baz_numara,
//                        b.sure AS baz_sure,
//                        b.tip AS baz_tip,
//                        %s
//                        b.durum AS baz_durum,
//                        (SELECT DISTINCT ad || ' ' || soyad\s
//                         FROM baz.abonebilgileri ab\s
//                         WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
//                         LIMIT 1) AS baz_isim,
//                         b.geom AS baz_geom,
//
//                        k.karsibaz_ts AS karsibaz_tarih,
//                        COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
//                        k.sure AS karsibaz_sure,
//                        k.tip AS karsibaz_tip,
//                        %s
//                        COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
//                        k.durum AS karsibaz_durum,
//                        k.geom AS karsibaz_geom
//                    FROM tmp_baz b
//                    LEFT JOIN tmp_karsibaz k
//                        ON b.diger_numara = k.numara
//                        AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
//                        AND b.durum = k.durum
//                        AND b.tip IS DISTINCT FROM k.tip
//                    LEFT JOIN isim_tamamlayici it
//                        ON COALESCE(k.numara, b.diger_numara) = it.numara
//                    ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
//                ),
//                eslesen_karsibaz_merkezli AS (
//                    SELECT DISTINCT ON (k.id)
//                        b.baz_ts AS baz_tarih,
//                        COALESCE(b.numara, k.diger_numara) AS baz_numara,
//                        b.sure AS baz_sure,
//                        b.tip AS baz_tip,
//                        %s
//                        b.durum AS baz_durum,
//                        (SELECT DISTINCT ad || ' ' || soyad\s
//                         FROM baz.abonebilgileri ab\s
//                         WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
//                         LIMIT 1) AS baz_isim,
//                         b.geom AS baz_geom,
//
//                        k.karsibaz_ts AS karsibaz_tarih,
//                        COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
//                        k.sure AS karsibaz_sure,
//                        k.tip AS karsibaz_tip,
//                        %s
//                        COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
//                        k.durum AS karsibaz_durum,
//                        k.geom AS karsibaz_geom
//                    FROM tmp_karsibaz k
//                    LEFT JOIN tmp_baz b
//                        ON k.diger_numara = b.numara
//                        AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
//                        AND b.durum = k.durum
//                        AND b.tip IS DISTINCT FROM k.tip
//                    LEFT JOIN isim_tamamlayici it
//                        ON COALESCE(k.numara, b.diger_numara) = it.numara
//                    ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
//                )
//                SELECT *\s
//                FROM (
//                    SELECT * FROM eslesen_baz_merkezli
//                    UNION
//                    SELECT * FROM eslesen_karsibaz_merkezli
//                ) final
//                WHERE\s
//                    baz_geom IS NOT NULL AND
//                    karsibaz_geom IS NOT NULL AND
//                    ST_DWithin(baz_geom::geography, karsibaz_geom::geography, 5000) -- 5000 metre
//                ORDER BY\s
//                    COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST;
//    """, bazSelect, karsibazSelect, bazSelect, karsibazSelect);
//
//        Query resultQuery = entityManager.createNativeQuery(eslesenSql);
//        List<Object[]> rawResults = resultQuery.getResultList();
//
//        return rawResults.stream().map(row -> {
//            KarsilikliTemasModel model = new KarsilikliTemasModel();
//            model.setBazTarih(convertToLocalDateTime(row[0]));
//            model.setBazNumara((String) row[1]);
//            model.setBazSure((String) row[2]);
//            model.setBazTip((String) row[3]);
//            model.setBaz((String) row[4]);
//            model.setBazDurum((String) row[5]);
//            model.setBazIsim((String) row[6]);
//
//            model.setKarsibazTarih(convertToLocalDateTime(row[8]));
//            model.setKarsibazNumara((String) row[9]);
//            model.setKarsibazSure((String) row[10]);
//            model.setKarsibazTip((String) row[11]);
//            model.setKarsibaz((String) row[12]);
//            model.setKarsibazIsim((String) row[13]);
//            model.setKarsibazDurum((String) row[14]);
//
//            return model;
//        }).toList();
//    }

    @Transactional
    public List<KarsilikliTemasModel> getOrtakKarsilikliTemas(KarsilikliTemasRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz";
        String tmpKarsiBazTable = "tmp_karsibaz";

        int mesafe = (request.getMesafeMetre() != null) ? request.getMesafeMetre() : 5000;

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
        CREATE TEMP TABLE %s AS
        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
        FROM baz.%s
        WHERE excel_file_id = :excelFileId
          AND baz_kaynak = 'baz'
          AND numara = :numara
          AND diger_numara = :digerNumara
          AND tarih IS NOT NULL AND tarih <> ''
    """, tmpBazTable, request.getTable()));

        if (request.getTarih1() != null && request.getTarih2() != null) {
            createTmpBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            createTmpBazSql.append("""
          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
          BETWEEN :saat1 AND :saat2
        """);
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            createTmpBazSql.append(" AND tip NOT IN (:tipler) ");
        }

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("numara", request.getNumara());
        tmpBazQuery.setParameter("digerNumara", request.getDigerNumara());
        if (request.getTarih1() != null && request.getTarih2() != null) {
            tmpBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            tmpBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            tmpBazQuery.setParameter("saat1", request.getSaat1().toString());
            tmpBazQuery.setParameter("saat2", request.getSaat2().toString());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            tmpBazQuery.setParameter("tipler", request.getTip());
        }
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        if ("baz".equalsIgnoreCase(request.getBazKaynak())) {
            createTmpKarsiBazSql.append(String.format("""
                        CREATE TEMP TABLE %s AS
                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'baz'
                          AND numara = :digerNumara
                          AND diger_numara = :numara
                          AND tarih IS NOT NULL AND tarih <> ''
                    """, tmpKarsiBazTable, request.getTable()));
        } else if ("karsiBaz".equalsIgnoreCase(request.getBazKaynak())) {
            createTmpKarsiBazSql.append(String.format("""
                        CREATE TEMP TABLE %s AS
                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'karsiBaz'
                          AND numara = :digerNumara
                          AND diger_numara = :numara
                          AND tarih IS NOT NULL AND tarih <> ''
                    """, tmpKarsiBazTable, request.getTable()));
        } else {
            throw new IllegalArgumentException("Geçersiz bazKaynak: " + request.getBazKaynak());
        }

        if (request.getTarih1() != null && request.getTarih2() != null) {
            createTmpKarsiBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            createTmpKarsiBazSql.append("""
          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
          BETWEEN :saat1 AND :saat2
        """);
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            createTmpKarsiBazSql.append(" AND tip NOT IN (:tipler) ");
        }

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("numara", request.getNumara());
        tmpKarsiBazQuery.setParameter("digerNumara", request.getDigerNumara());
        if (request.getTarih1() != null && request.getTarih2() != null) {
            tmpKarsiBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            tmpKarsiBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            tmpKarsiBazQuery.setParameter("saat1", request.getSaat1().toString());
            tmpKarsiBazQuery.setParameter("saat2", request.getSaat2().toString());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            tmpKarsiBazQuery.setParameter("tipler", request.getTip());
        }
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
                         b.geom AS baz_geom,

                        k.karsibaz_ts AS karsibaz_tarih,
                        COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                        k.sure AS karsibaz_sure,
                        k.tip AS karsibaz_tip,
                        %s
                        b.isim_soyisim AS karsibaz_isim,
                        k.durum AS karsibaz_durum,
                        k.geom AS karsibaz_geom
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
                         b.geom AS baz_geom,

                        k.karsibaz_ts AS karsibaz_tarih,
                        COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
                        k.sure AS karsibaz_sure,
                        k.tip AS karsibaz_tip,
                        %s
                        b.isim_soyisim AS karsibaz_isim,
                        k.durum AS karsibaz_durum,
                        k.geom AS karsibaz_geom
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
                WHERE\s
                    baz_geom IS NOT NULL AND
                    karsibaz_geom IS NOT NULL AND
                    ST_DWithin(baz_geom::geography, karsibaz_geom::geography, :mesafe) -- 5000 metre
                ORDER BY\s
                    COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST;
    """, bazSelect, karsibazSelect, bazSelect, karsibazSelect);

        Query resultQuery = entityManager.createNativeQuery(eslesenSql);
        resultQuery.setParameter("mesafe", mesafe);
        List<Object[]> rawResults = resultQuery.getResultList();

        return rawResults.stream().map(row -> {
            KarsilikliTemasModel model = new KarsilikliTemasModel();
            model.setBazTarih(convertToLocalDateTime(row[0]));
            model.setBazNumara((String) row[1]);
            model.setBazSure((String) row[2]);
            model.setBazTip((String) row[3]);
            model.setBaz((String) row[4]);
            model.setBazDurum((String) row[5]);
            model.setBazIsim((String) row[6]);

            model.setKarsibazTarih(convertToLocalDateTime(row[8]));
            model.setKarsibazNumara((String) row[9]);
            model.setKarsibazSure((String) row[10]);
            model.setKarsibazTip((String) row[11]);
            model.setKarsibaz((String) row[12]);
            model.setKarsibazIsim((String) row[13]);
            model.setKarsibazDurum((String) row[14]);

            return model;
        }).toList();
    }


    public List<String> getOrtakKarsilikliTemasTipler(String table, Long excelFileId, String numara, String bazKaynak){
        String sql = String.format("""
        SELECT DISTINCT tip
        FROM baz.%s
        WHERE excel_file_id = :excelFileId
          AND numara = :numara
          AND baz_kaynak = :bazKaynak
    """, table);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("numara", numara);
        query.setParameter("bazKaynak", bazKaynak);

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }

//    @Transactional
//    public String getOrtakKarsilikliTemasHarita(KarsilikliTemasRequest request) {
//        // Geçici tablo isimleri
//        String tmpBazTable = "tmp_baz_harita";
//        String tmpKarsiBazTable = "tmp_karsibaz_harita";
//
//        // 1. tmp_baz tablo işlemleri
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();
//
//        StringBuilder createTmpBazSql = new StringBuilder();
//        createTmpBazSql.append(String.format("""
//        CREATE TEMP TABLE %s AS
//        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
//        FROM baz.%s
//        WHERE excel_file_id = :excelFileId
//          AND baz_kaynak = 'baz'
//          AND numara = :numara
//          AND diger_numara = :digerNumara
//          AND tarih IS NOT NULL AND tarih <> ''
//    """, tmpBazTable, request.getTable()));
//
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            createTmpBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
//        }
//        if (request.getSaat1() != null && request.getSaat2() != null) {
//            createTmpBazSql.append("""
//          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
//          BETWEEN :saat1 AND :saat2
//        """);
//        }
//        if (request.getTip() != null && !request.getTip().isEmpty()) {
//            createTmpBazSql.append(" AND tip NOT IN (:tipler) ");
//        }
//
//        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
//        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
//        tmpBazQuery.setParameter("numara", request.getNumara());
//        tmpBazQuery.setParameter("digerNumara", request.getDigerNumara());
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            tmpBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
//            tmpBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
//        }
//        if (request.getSaat1() != null && request.getSaat2() != null) {
//            tmpBazQuery.setParameter("saat1", request.getSaat1().toString());
//            tmpBazQuery.setParameter("saat2", request.getSaat2().toString());
//        }
//        if (request.getTip() != null && !request.getTip().isEmpty()) {
//            tmpBazQuery.setParameter("tipler", request.getTip());
//        }
//        tmpBazQuery.executeUpdate();
//
//        // 2. tmp_karsibaz tablo işlemleri
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();
//
//        StringBuilder createTmpKarsiBazSql = new StringBuilder();
//        if ("baz".equalsIgnoreCase(request.getBazKaynak())) {
//            createTmpKarsiBazSql.append(String.format("""
//                        CREATE TEMP TABLE %s AS
//                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
//                        FROM baz.%s
//                        WHERE excel_file_id = :excelFileId
//                          AND baz_kaynak = 'baz'
//                          AND numara = :digerNumara
//                          AND diger_numara = :numara
//                          AND tarih IS NOT NULL AND tarih <> ''
//                    """, tmpKarsiBazTable, request.getTable()));
//        } else if ("karsiBaz".equalsIgnoreCase(request.getBazKaynak())) {
//            createTmpKarsiBazSql.append(String.format("""
//                        CREATE TEMP TABLE %s AS
//                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
//                        FROM baz.%s
//                        WHERE excel_file_id = :excelFileId
//                          AND baz_kaynak = 'karsiBaz'
//                          AND numara = :digerNumara
//                          AND diger_numara = :numara
//                          AND tarih IS NOT NULL AND tarih <> ''
//                    """, tmpKarsiBazTable, request.getTable()));
//        } else {
//            throw new IllegalArgumentException("Geçersiz bazKaynak: " + request.getBazKaynak());
//        }
//
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            createTmpKarsiBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
//        }
//        if (request.getSaat1() != null && request.getSaat2() != null) {
//            createTmpKarsiBazSql.append("""
//          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
//          BETWEEN :saat1 AND :saat2
//        """);
//        }
//        if (request.getTip() != null && !request.getTip().isEmpty()) {
//            createTmpKarsiBazSql.append(" AND tip NOT IN (:tipler) ");
//        }
//
//        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
//        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
//        tmpKarsiBazQuery.setParameter("numara", request.getNumara());
//        tmpKarsiBazQuery.setParameter("digerNumara", request.getDigerNumara());
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            tmpKarsiBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
//            tmpKarsiBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
//        }
//        if (request.getSaat1() != null && request.getSaat2() != null) {
//            tmpKarsiBazQuery.setParameter("saat1", request.getSaat1().toString());
//            tmpKarsiBazQuery.setParameter("saat2", request.getSaat2().toString());
//        }
//        if (request.getTip() != null && !request.getTip().isEmpty()) {
//            tmpKarsiBazQuery.setParameter("tipler", request.getTip());
//        }
//        tmpKarsiBazQuery.executeUpdate();
//
//        // 3. Eşleşme sorgusu
//        String eslesenGeoJsonSql = """
//                WITH isim_tamamlayici AS (
//                    SELECT numara, MAX(isim_soyisim) AS dolu_isim
//                    FROM (
//                        SELECT numara, isim_soyisim FROM tmp_baz_harita
//                        UNION ALL
//                        SELECT numara, isim_soyisim FROM tmp_karsibaz_harita
//                    ) t
//                    WHERE isim_soyisim IS NOT NULL
//                    GROUP BY numara
//                ),
//                eslesen_baz_merkezli AS (
//                    SELECT DISTINCT ON (b.id)
//                        b.baz_ts AS baz_tarih,
//                        COALESCE(b.numara, k.diger_numara) AS baz_numara,
//                        b.sure AS baz_sure,
//                        b.tip AS baz_tip,
//                        b.baz AS baz,
//                        b.durum AS baz_durum,
//                        (SELECT DISTINCT ad || ' ' || soyad\s
//                         FROM baz.abonebilgileri ab\s
//                         WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
//                         LIMIT 1) AS baz_isim,
//                        b.geom AS baz_geom,
//
//                        k.karsibaz_ts AS karsibaz_tarih,
//                        COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
//                        k.sure AS karsibaz_sure,
//                        k.tip AS karsibaz_tip,
//                        k.baz AS karsibaz,
//                        COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
//                        k.durum AS karsibaz_durum,
//                        k.geom AS karsibaz_geom
//                    FROM tmp_baz_harita b
//                    LEFT JOIN tmp_karsibaz_harita k
//                        ON b.diger_numara = k.numara
//                        AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
//                        AND b.durum = k.durum
//                        AND b.tip IS DISTINCT FROM k.tip
//                    LEFT JOIN isim_tamamlayici it
//                        ON COALESCE(k.numara, b.diger_numara) = it.numara
//                    ORDER BY b.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
//                ),
//                eslesen_karsibaz_merkezli AS (
//                    SELECT DISTINCT ON (k.id)
//                        b.baz_ts AS baz_tarih,
//                        COALESCE(b.numara, k.diger_numara) AS baz_numara,
//                        b.sure AS baz_sure,
//                        b.tip AS baz_tip,
//                        b.baz AS baz,
//                        b.durum AS baz_durum,
//                        (SELECT DISTINCT ad || ' ' || soyad\s
//                         FROM baz.abonebilgileri ab\s
//                         WHERE ab.numara = COALESCE(b.numara, k.diger_numara)
//                         LIMIT 1) AS baz_isim,
//                         b.geom AS baz_geom,
//
//                        k.karsibaz_ts AS karsibaz_tarih,
//                        COALESCE(k.numara, b.diger_numara) AS karsibaz_numara,
//                        k.sure AS karsibaz_sure,
//                        k.tip AS karsibaz_tip,
//                        k.baz AS karsibaz,
//                        COALESCE(k.isim_soyisim, it.dolu_isim) AS karsibaz_isim,
//                        k.durum AS karsibaz_durum,
//                        k.geom AS karsibaz_geom       \s
//                    FROM tmp_karsibaz_harita k
//                    LEFT JOIN tmp_baz_harita b
//                        ON k.diger_numara = b.numara
//                        AND abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts))) <= 300
//                        AND b.durum = k.durum
//                        AND b.tip IS DISTINCT FROM k.tip
//                    LEFT JOIN isim_tamamlayici it
//                        ON COALESCE(k.numara, b.diger_numara) = it.numara
//                    ORDER BY k.id, abs(extract(epoch FROM (b.baz_ts - k.karsibaz_ts)))
//                ), matched AS (
//                SELECT *\s
//                FROM (
//                    SELECT * FROM eslesen_baz_merkezli
//                    UNION
//                    SELECT * FROM eslesen_karsibaz_merkezli
//                ) final
//                WHERE\s
//                    baz_geom IS NOT NULL AND
//                    karsibaz_geom IS NOT NULL AND
//                    ST_DWithin(baz_geom::geography, karsibaz_geom::geography, 5000) -- 50 metre
//                ORDER BY\s
//                    COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST
//                )
//                SELECT jsonb_build_object(
//                  'type', 'FeatureCollection',
//                  'features', jsonb_agg(
//                    jsonb_build_object(
//                      'type', 'Feature',
//                      'geometry', NULL,
//                      'properties', jsonb_build_object(
//                        'baz_coord', ST_AsGeoJSON(baz_geom)::jsonb,
//                        'baz_color', '#1f77b4',
//                        'karsibaz_coord', ST_AsGeoJSON(karsibaz_geom)::jsonb,
//                        'karsibaz_color', '#ff7f0e',
//                        'baz_numara', baz_numara,
//                        'baz_isim', baz_isim,
//                        'baz_tip', baz_tip,
//                        'baz', baz,
//                        'baz_sure', baz_sure,
//                        'baz_durum', baz_durum,
//                        'karsibaz_numara', karsibaz_numara,
//                        'karsibaz_isim', karsibaz_isim,
//                        'karsibaz_tip', karsibaz_tip,
//                        'karsibaz', karsibaz,
//                        'karsibaz_sure', karsibaz_sure,
//                        'karsibaz_durum', karsibaz_durum,
//                        'baz_tarih', to_char(baz_tarih, 'YYYY-MM-DD HH24:MI:SS'),
//                        'karsibaz_tarih', to_char(karsibaz_tarih, 'YYYY-MM-DD HH24:MI:SS')
//                      )
//                    )
//                  )
//                ) AS geojson
//                FROM matched;
//    """;
//
//        Query query = entityManager.createNativeQuery(eslesenGeoJsonSql);
//        Object result = query.getSingleResult();
//
//        return result != null ? result.toString() : "{}";
//
//    }


    @Transactional
    public String getOrtakKarsilikliTemasHarita(KarsilikliTemasRequest request) {
        // Geçici tablo isimleri
        String tmpBazTable = "tmp_baz_harita";
        String tmpKarsiBazTable = "tmp_karsibaz_harita";

        int mesafe = (request.getMesafeMetre() != null) ? request.getMesafeMetre() : 5000;

        // 1. tmp_baz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpBazTable).executeUpdate();

        StringBuilder createTmpBazSql = new StringBuilder();
        createTmpBazSql.append(String.format("""
        CREATE TEMP TABLE %s AS
        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS baz_ts
        FROM baz.%s
        WHERE excel_file_id = :excelFileId
          AND baz_kaynak = 'baz'
          AND numara = :numara
          AND diger_numara = :digerNumara
          AND tarih IS NOT NULL AND tarih <> ''
    """, tmpBazTable, request.getTable()));

        if (request.getTarih1() != null && request.getTarih2() != null) {
            createTmpBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            createTmpBazSql.append("""
          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
          BETWEEN :saat1 AND :saat2
        """);
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            createTmpBazSql.append(" AND tip NOT IN (:tipler) ");
        }

        Query tmpBazQuery = entityManager.createNativeQuery(createTmpBazSql.toString());
        tmpBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpBazQuery.setParameter("numara", request.getNumara());
        tmpBazQuery.setParameter("digerNumara", request.getDigerNumara());
        if (request.getTarih1() != null && request.getTarih2() != null) {
            tmpBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            tmpBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            tmpBazQuery.setParameter("saat1", request.getSaat1().toString());
            tmpBazQuery.setParameter("saat2", request.getSaat2().toString());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            tmpBazQuery.setParameter("tipler", request.getTip());
        }
        tmpBazQuery.executeUpdate();

        // 2. tmp_karsibaz tablo işlemleri
        entityManager.createNativeQuery("DROP TABLE IF EXISTS " + tmpKarsiBazTable).executeUpdate();

        StringBuilder createTmpKarsiBazSql = new StringBuilder();
        if ("baz".equalsIgnoreCase(request.getBazKaynak())) {
            createTmpKarsiBazSql.append(String.format("""
                        CREATE TEMP TABLE %s AS
                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'baz'
                          AND numara = :digerNumara
                          AND diger_numara = :numara
                          AND tarih IS NOT NULL AND tarih <> ''
                    """, tmpKarsiBazTable, request.getTable()));
        } else if ("karsiBaz".equalsIgnoreCase(request.getBazKaynak())) {
            createTmpKarsiBazSql.append(String.format("""
                        CREATE TEMP TABLE %s AS
                        SELECT *, to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS karsibaz_ts
                        FROM baz.%s
                        WHERE excel_file_id = :excelFileId
                          AND baz_kaynak = 'karsiBaz'
                          AND numara = :digerNumara
                          AND diger_numara = :numara
                          AND tarih IS NOT NULL AND tarih <> ''
                    """, tmpKarsiBazTable, request.getTable()));
        } else {
            throw new IllegalArgumentException("Geçersiz bazKaynak: " + request.getBazKaynak());
        }

        if (request.getTarih1() != null && request.getTarih2() != null) {
            createTmpKarsiBazSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            createTmpKarsiBazSql.append("""
          AND to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS')
          BETWEEN :saat1 AND :saat2
        """);
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            createTmpKarsiBazSql.append(" AND tip NOT IN (:tipler) ");
        }

        Query tmpKarsiBazQuery = entityManager.createNativeQuery(createTmpKarsiBazSql.toString());
        tmpKarsiBazQuery.setParameter("excelFileId", request.getExcelFileId());
        tmpKarsiBazQuery.setParameter("numara", request.getNumara());
        tmpKarsiBazQuery.setParameter("digerNumara", request.getDigerNumara());
        if (request.getTarih1() != null && request.getTarih2() != null) {
            tmpKarsiBazQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            tmpKarsiBazQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            tmpKarsiBazQuery.setParameter("saat1", request.getSaat1().toString());
            tmpKarsiBazQuery.setParameter("saat2", request.getSaat2().toString());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            tmpKarsiBazQuery.setParameter("tipler", request.getTip());
        }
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
                SELECT *\s
                FROM (
                    SELECT * FROM eslesen_baz_merkezli
                    UNION
                    SELECT * FROM eslesen_karsibaz_merkezli
                ) final
                WHERE\s
                    baz_geom IS NOT NULL AND
                    karsibaz_geom IS NOT NULL AND
                    ST_DWithin(baz_geom::geography, karsibaz_geom::geography, :mesafe) -- 50 metre
                ORDER BY\s
                    COALESCE(baz_tarih, karsibaz_tarih) NULLS LAST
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
        query.setParameter("mesafe", mesafe);
        Object result = query.getSingleResult();

        return result != null ? result.toString() : "{}";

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


}
