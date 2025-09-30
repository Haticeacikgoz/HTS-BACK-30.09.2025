package com.siber.siberanaliz.repository.hts.tekilanaliz;

import com.siber.siberanaliz.model.hts.tekilanaliz.*;
import com.siber.siberanaliz.model.hts.tekilanaliz.request.*;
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
import java.util.Map;
import java.util.stream.Collectors;


@Repository
public class TekilAnalizRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<TemasModel> getTopTemaslar(GorusmeFiltreRequest request) {
        StringBuilder sqlBuilder = new StringBuilder();
        sqlBuilder.append(String.format("""
        SELECT
            COALESCE(isim_soyisim, '') AS isimSoyisim,
            diger_numara AS numara,
            SUM(temas_count) AS temasSayisi,
            tc_kimlik_no AS tcKimlikNo,
            MIN(ilk_tarih) AS ilkTemasTarihi,
            MAX(son_tarih) AS sonTemasTarihi,
            STRING_AGG(tip || ': ' || temas_count, ', ') AS tipler
        FROM (
            SELECT
                diger_numara,
                isim_soyisim,
                tc_kimlik_no,
                tip,
                MIN(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS ilk_tarih,
                MAX(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS son_tarih,
                COUNT(*) AS temas_count
            FROM baz.%s
            WHERE excel_file_id = :excelFileId
              AND numara        = :numara
              AND baz_kaynak    = :bazKaynak
        """, request.getTable()));

        // Tarih aralığı kontrolü
        if (request.getTarih1() != null && request.getTarih2() != null) {
            sqlBuilder.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
        }

        // Saat aralığı kontrolü (gün fark etmeksizin)
        if (request.getSaat1() != null && request.getSaat2() != null) {
            sqlBuilder.append("""
            AND (
                to_char(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS'), 'HH24:MI:SS') BETWEEN :saat1 AND :saat2
            )
        """);
        }

        // Hariç tutulacak numaralar
        if (request.getNumaraList() != null && !request.getNumaraList().isEmpty()) {
            sqlBuilder.append(" AND diger_numara NOT IN (:kaldirilacakNumaralar) ");
        }

        // Hariç tutulacak tipler
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            sqlBuilder.append(" AND tip NOT IN (:kaldirilacakTipler) ");
        }

        sqlBuilder.append("""
            GROUP BY diger_numara, isim_soyisim, tc_kimlik_no, tip
        ) sub
        GROUP BY diger_numara, isim_soyisim, tc_kimlik_no
        HAVING SUM(temas_count) >= :temasSayisi
        ORDER BY temasSayisi DESC
        LIMIT :limit
    """);

        Query query = entityManager.createNativeQuery(sqlBuilder.toString());

        // Sabit parametreler
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("bazKaynak", request.getBazKaynak());
        query.setParameter("numara", request.getNumara());
        query.setParameter("temasSayisi", request.getTemasSayisi());
        query.setParameter("limit", request.getLimit());

        // Opsiyonel parametreler
        if (request.getTarih1() != null && request.getTarih2() != null) {
            query.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
            query.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
        }
        if (request.getSaat1() != null && request.getSaat2() != null) {
            query.setParameter("saat1", request.getSaat1());
            query.setParameter("saat2", request.getSaat2());
        }
        if (request.getNumaraList() != null && !request.getNumaraList().isEmpty()) {
            query.setParameter("kaldirilacakNumaralar", request.getNumaraList());
        }
        if (request.getTip() != null && !request.getTip().isEmpty()) {
            query.setParameter("kaldirilacakTipler", request.getTip());
        }

        List<Object[]> rawResults = query.getResultList();

        return rawResults.stream().map(row -> {
            TemasModel model = new TemasModel();
            model.setIsimSoyisim((String) row[0]);
            model.setNumara((String) row[1]);
            Number countNum = (Number) row[2];
            model.setTemasSayisi(countNum.longValue());
            model.setTcKimlikNo((String) row[3]);
            model.setIlkTemasTarihi(convertToLocalDateTime(row[4]));
            model.setSonTemasTarihi(convertToLocalDateTime(row[5]));
            model.setTipler((String) row[6]);
            return model;
        }).toList();
    }

    public List<String> getTopTemaslarTipler(String table, Long excelFileId, String numara, String bazKaynak){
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

    public List<Map<String, String>> getTopTemaslarNumaralar(String table, Long excelFileId, String numara, String bazKaynak){
        String sql = String.format("""
            SELECT DISTINCT
                COALESCE(isim_soyisim , '') AS isimSoyisim,
                diger_numara AS numara
            FROM baz.%s g
            WHERE excel_file_id = :excelFileId
              AND tip != 'Arandı Yönlendirme'
              AND numara = :numara
              AND baz_kaynak = :bazKaynak
              AND diger_numara !~ '^5[0-9]{9}$'
              AND diger_numara !~ '^2[0-9]{9}$'
            GROUP BY diger_numara, isim_soyisim
        """, table);

        List<Object[]> rawResults = entityManager.createNativeQuery(sql)
                .setParameter("excelFileId", excelFileId)
                .setParameter("numara", numara)
                .setParameter("bazKaynak", bazKaynak)
                .getResultList();

        return rawResults.stream()
                .map(row -> Map.of(
                        "isimSoyisim", row[0] != null ? row[0].toString() : "",
                        "numara", row[1] != null ? row[1].toString() : ""
                ))
                .collect(Collectors.toList());
    }

    public List<Map<String, String>> getTemasliIller(String table, Long excelFileId, String numara, String bazKaynak){
        String sql = String.format("""
        SELECT distinct to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') as tarihler, baz
        FROM baz.%s
        WHERE excel_file_id = :excelFileId
          AND numara = :numara
          AND baz_kaynak = :bazKaynak
        ORDER BY tarihler
    """, table);

        List<Object[]> rawResults = entityManager.createNativeQuery(sql)
                .setParameter("excelFileId", excelFileId)
                .setParameter("numara", numara)
                .setParameter("bazKaynak", bazKaynak)
                .getResultList();

        return rawResults.stream()
                .map(row -> Map.of(
                        "tarih", row[0] != null ? row[0].toString() : "",
                        "baz", row[1] != null ? row[1].toString() : ""
                ))
                .collect(Collectors.toList());
    }

    @Transactional
    public List<TemasModelDetay> getTopTemaslarDetay(GorusmeFiltreDetayRequest request) {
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
        boolean bazColumnDurum = isBazColumnDurum(entityManager, "tmp_baz");


        String bazSelect = bazColumn ? "b.baz AS baz," : "NULL AS baz,";
        String karsibazSelect = bazColumn ? "k.baz AS karsibaz," : "NULL AS karsibaz,";
        String bazSelectDurum = bazColumnDurum ? "b.durum AS baz_durum," : "NULL AS baz_durum,";
        String karsibazSelectDurum = bazColumnDurum ? "k.durum AS karsibaz_durum," : "NULL AS karsibaz_durum,";
        String andDurum = bazColumnDurum ? "AND b.durum = k.durum" : "";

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
    """, bazSelect, bazSelectDurum,
                karsibazSelect, karsibazSelectDurum,
                andDurum,
                bazSelect, bazSelectDurum,
                karsibazSelect, karsibazSelectDurum,
                andDurum);

        Query resultQuery = entityManager.createNativeQuery(eslesenSql);
        List<Object[]> rawResults = resultQuery.getResultList();

        return rawResults.stream().map(row -> {
            TemasModelDetay model = new TemasModelDetay();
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
    public String getTopTemaslarHarita(GorusmeFiltreDetayRequest request) {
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

    @Transactional
    public List<BazTemasModel> getTopBazTemaslar(BazFiltreRequest request) {
        String rawTable = request.getTable();
        String[] tables = rawTable.split(",");
        for (int i = 0; i < tables.length; i++) {
            tables[i] = tables[i].trim().toLowerCase();
        }


        entityManager.createNativeQuery("DROP TABLE IF EXISTS temp_baz_temas").executeUpdate();
        entityManager.createNativeQuery("DROP TABLE IF EXISTS temp_baz_temas_gsmgorusme").executeUpdate();
        entityManager.createNativeQuery("DROP TABLE IF EXISTS temp_baz_temas_gprs").executeUpdate();

        if (tables.length == 1) {

            String tableName = tables[0];
            String sql = String.format("""
            CREATE TEMP TABLE temp_baz_temas AS
            SELECT DISTINCT
                to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
                baz,
                baz_id,
                geom
            FROM baz.%s
            WHERE excel_file_id = :excelFileId
              AND numara = :numara
              AND baz_kaynak = :bazKaynak
        """, tableName);

            if (request.getTarih1() != null && request.getTarih2() != null) {
                sql += " AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ";
            }
            if (request.getBazList() != null && !request.getBazList().isEmpty()) {
                sql += " AND baz NOT IN (:kaldirilacakBazlar) ";
            }

            Query tempCreateQuery = entityManager.createNativeQuery(sql);
            tempCreateQuery.setParameter("excelFileId", request.getExcelFileId());
            tempCreateQuery.setParameter("numara", request.getNumara());
            tempCreateQuery.setParameter("bazKaynak", request.getBazKaynak());

            if (request.getTarih1() != null && request.getTarih2() != null) {
                tempCreateQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
                tempCreateQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
            }
            if (request.getBazList() != null && !request.getBazList().isEmpty()) {
                tempCreateQuery.setParameter("kaldirilacakBazlar", request.getBazList());
            }

            tempCreateQuery.executeUpdate();

        } else if (tables.length == 2 &&
                   tables[0].equals("gsmgorusme") && tables[1].equals("gprs")) {

            String gsmSql = """
            CREATE TEMP TABLE temp_baz_temas_gsmgorusme AS
            SELECT DISTINCT
                to_timestamp(tarih,'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
                baz,
                baz_id,
                geom,
                'GSM'::text AS kaynak
            FROM baz.gsmgorusme
            WHERE excel_file_id = :excelFileId
              AND numara = :numara
              AND baz_kaynak = :bazKaynak
            UNION ALL
            SELECT NULL, NULL, NULL, NULL, 'GSM'::text WHERE false;
        """;
            Query gsmQuery = entityManager.createNativeQuery(gsmSql);
            gsmQuery.setParameter("excelFileId", request.getExcelFileId());
            gsmQuery.setParameter("numara", request.getNumara());
            gsmQuery.setParameter("bazKaynak", request.getBazKaynak());
            gsmQuery.executeUpdate();


            String gprsSql = """
            CREATE TEMP TABLE temp_baz_temas_gprs AS
            SELECT DISTINCT
                to_timestamp(tarih,'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
                baz,
                baz_id,
                geom,
                'GPRS'::text AS kaynak
            FROM baz.gprs
            WHERE excel_file_id = :excelFileId
              AND numara = :numara
              AND baz_kaynak = :bazKaynak
            UNION ALL
            SELECT NULL, NULL, NULL, NULL, 'GPRS'::text WHERE false;
        """;
            Query gprsQuery = entityManager.createNativeQuery(gprsSql);
            gprsQuery.setParameter("excelFileId", request.getExcelFileId());
            gprsQuery.setParameter("numara", request.getNumara());
            gprsQuery.setParameter("bazKaynak", request.getBazKaynak());
            gprsQuery.executeUpdate();


            String combinedSql = """
            CREATE TEMP TABLE temp_baz_temas AS
            SELECT * FROM temp_baz_temas_gsmgorusme
            UNION ALL
            SELECT * FROM temp_baz_temas_gprs;
        """;
            entityManager.createNativeQuery(combinedSql).executeUpdate();
        }


        StringBuilder finalSql;
        if (tables.length == 2 &&
            tables[0].equals("gsmgorusme") && tables[1].equals("gprs")) {
            finalSql = new StringBuilder("""
            SELECT
                baz,
                baz_id,
                kaynak,
                COUNT(*) AS temasSayisi,
                MIN(tarih_ts) AS ilkTemasTarihi,
                MAX(tarih_ts) AS sonTemasTarihi,
                ST_AsGeoJSON(MIN(geom)) AS geom
            FROM temp_baz_temas
            GROUP BY baz, baz_id, kaynak
            HAVING COUNT(*) >= :temasSayisi
            ORDER BY temasSayisi DESC
            LIMIT :limit
        """);
        } else {
            finalSql = new StringBuilder("""
            SELECT
                baz,
                baz_id,
                COUNT(*) AS temasSayisi,
                MIN(tarih_ts) AS ilkTemasTarihi,
                MAX(tarih_ts) AS sonTemasTarihi,
                ST_AsGeoJSON(MIN(geom)) AS geom
            FROM temp_baz_temas
            GROUP BY baz, baz_id
            HAVING COUNT(*) >= :temasSayisi
            ORDER BY temasSayisi DESC
            LIMIT :limit
        """);
        }

        Query query = entityManager.createNativeQuery(finalSql.toString());
        query.setParameter("temasSayisi", request.getTemasSayisi());
        query.setParameter("limit", request.getLimit());

        List<Object[]> rawResults = query.getResultList();

        return rawResults.stream().map(row -> {
            BazTemasModel model = new BazTemasModel();
            if (tables.length == 2 && tables[0].equals("gsmgorusme") && tables[1].equals("gprs")) {
                model.setBaz((String) row[0]);
                model.setBazId((String) row[1]);
                model.setKaynak((String) row[2]);
                model.setTemasSayisi(((Number) row[3]).longValue());
                model.setIlkTemasTarihi(convertToLocalDateTime(row[4]));
                model.setSonTemasTarihi(convertToLocalDateTime(row[5]));
                model.setGeom((String) row[6]);
            } else {
                model.setBaz((String) row[0]);
                model.setBazId((String) row[1]);
                model.setTemasSayisi(((Number) row[2]).longValue());
                model.setIlkTemasTarihi(convertToLocalDateTime(row[3]));
                model.setSonTemasTarihi(convertToLocalDateTime(row[4]));
                model.setGeom((String) row[5]);
            }
            return model;
        }).toList();
    }


    public List<Map<String, String>> getTopBazTemaslarBazlar(String table, Long excelFileId, String numara, String bazKaynak) {
        String sql;
        if ("gsmgorusme,gprs".equals(table)) {
            sql = """
                    SELECT DISTINCT baz, baz_id, kaynak
                    FROM (
                        SELECT DISTINCT baz, baz_id, 'GSM' AS kaynak 
                        FROM baz.gsmgorusme
                        WHERE excel_file_id = :excelFileId
                           AND numara = :numara
                           AND baz_kaynak = :bazKaynak
                           AND baz !~ '^[0-9]'
                        UNION ALL
                         SELECT DISTINCT baz, baz_id, 'GPRS' AS kaynak
                        FROM baz.gsmgorusme
                        WHERE excel_file_id = :excelFileId
                           AND numara = :numara
                           AND baz_kaynak = :bazKaynak
                           AND baz !~ '^[0-9]'
                    ) AS combined
                    """;
        } else {
            sql = String.format("""
                   SELECT DISTINCT baz, baz_id, '%s' AS kaynak
                   FROM baz.%s
                   WHERE excel_file_id = :excelFileId
                     AND numara = :numara
                     AND baz_kaynak = :bazKaynak
                      AND baz !~ '^[0-9]'
                """, table.equals("gsmgorusme") ? "GSM" : "GPRS", table);
        }
        List<Object[]> rawResults = entityManager.createNativeQuery(sql)
                .setParameter("excelFileId", excelFileId)
                .setParameter("numara", numara)
                .setParameter("bazKaynak", bazKaynak)
                .getResultList();

        return rawResults.stream()
                .map(row -> Map.of(
                        "baz", row[0] != null ? row[0].toString() : "",
                        "bazId", row[1] != null ? row[1].toString() : "",
                        "kaynak", row[2] != null ? row[2].toString() : ""
                ))
                .collect(Collectors.toList());
    }


    @Transactional
    public List<BazTemasDetayModel> getTopBazTemaslarDetay(BazFiltreRequestDetay request) {

        String tableName = request.getTable();

        // Eski temp tabloları düşür
        entityManager.createNativeQuery("DROP TABLE IF EXISTS temp_baz_detay").executeUpdate();

        StringBuilder createTempSql = new StringBuilder();

        if ("gprs".equals(tableName) || "GPRS".equals(request.getKaynak())) {
            createTempSql.append("""
            CREATE TEMP TABLE temp_baz_detay AS
            SELECT
                numara,
                tip,
                NULL AS diger_numara,
                tarih,
                sure,
                NULL AS isim_soyisim,
                NULL AS tc_kimlik_no,
                imei,
                NULL AS durum,
                baz,
                baz_id,
                kaynak_ip,
                gonderme_boyutu,
                indirme_boyutu,
                'GPRS' AS kaynak,
                to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
                ROW_NUMBER() OVER (
                    PARTITION BY to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')
                    ORDER BY to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') DESC
                ) AS rn
            FROM baz.gprs
            WHERE excel_file_id = :excelFileId
              AND numara = :numara
              AND baz_kaynak = :bazKaynak
              AND baz_id = :bazId
        """);
        } else if ("gsmgorusme".equals(tableName) || "GSM".equals(request.getKaynak())) {
            createTempSql.append("""
            CREATE TEMP TABLE temp_baz_detay AS
            SELECT
                numara,
                tip,
                diger_numara,
                tarih,
                sure,
                isim_soyisim,
                tc_kimlik_no,
                imei,
                durum,
                baz,
                baz_id,
                NULL AS kaynak_ip,
                NULL AS gonderme_boyutu,
                NULL AS indirme_boyutu,
                'GSM' AS kaynak,
                to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
                ROW_NUMBER() OVER (
                    PARTITION BY to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')
                    ORDER BY to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') DESC
                ) AS rn
            FROM baz.gsmgorusme
            WHERE excel_file_id = :excelFileId
              AND numara = :numara
              AND baz_kaynak = :bazKaynak
              AND baz_id = :bazId
        """);
        }

        Query tempCreateQuery = entityManager.createNativeQuery(createTempSql.toString());
        tempCreateQuery.setParameter("excelFileId", request.getExcelFileId());
        tempCreateQuery.setParameter("numara", request.getNumara());
        tempCreateQuery.setParameter("bazKaynak", request.getBazKaynak());
        tempCreateQuery.setParameter("bazId", request.getBazId());
        tempCreateQuery.executeUpdate();

        // Son sorgu
        String finalSql = """
        SELECT
            numara,
            tip,
            diger_numara,
            tarih,
            sure,
            isim_soyisim,
            tc_kimlik_no,
            imei,
            durum,
            baz,
            baz_id,
            kaynak_ip,
            gonderme_boyutu,
            indirme_boyutu,
            kaynak
        FROM temp_baz_detay
        WHERE rn = 1
        ORDER BY tarih_ts ASC
    """;

        Query query = entityManager.createNativeQuery(finalSql);
        List<Object[]> rawResults = query.getResultList();

        return rawResults.stream().map(row -> {
            BazTemasDetayModel model = new BazTemasDetayModel();
            model.setNumara((String) row[0]);
            model.setTip((String) row[1]);
            model.setDigerNumara((String) row[2]);
            model.setTarih((String) row[3]);
            model.setSure((String) row[4]);
            model.setIsimSoyisim((String) row[5]);
            model.setTcKimlikNo((String) row[6]);
            model.setImei((String) row[7]);
            model.setDurum((String) row[8]);
            model.setBaz((String) row[9]);
            model.setBazId((String) row[10]);
            model.setKaynakIp((String) row[11]);
            model.setGondermeBoyutu((String) row[12]);
            model.setIndirmeBoyutu((String) row[13]);
            model.setKaynak((String) row[14]);
            return model;
        }).toList();
    }


//    @Transactional
//    public List<BazTemasModel> getTopBazTemaslar(BazFiltreRequest request) {
//        String tableName = request.getTable();
//
//        // 1. Önceki temp tabloyu temizle
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS temp_baz_temas").executeUpdate();
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS temp_baz_temas_gsm").executeUpdate();
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS temp_baz_temas_gprs").executeUpdate();
//
//
//        if ("gsmgorusme".equals(request.getTable()) || "gprs".equals(request.getTable())) {
//            String sql = String.format("""
//                       CREATE TEMP TABLE temp_baz_temas AS
//                        SELECT DISTINCT
//                            to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
//                            baz,
//                            baz_id,
//                            geom
//                        FROM baz.%s
//                        WHERE excel_file_id = :excelFileId
//                          AND numara = :numara
//                          AND baz_kaynak = :bazKaynak
//                    """, tableName);
//
//            if (request.getTarih1() != null && request.getTarih2() != null) {
//                sql += " AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ";
//            }
//            if (request.getBazList() != null && !request.getBazList().isEmpty()) {
//                sql += " AND baz NOT IN (:kaldirilacakBazlar) ";
//            }
//
//            Query tempCreateQuery = entityManager.createNativeQuery(sql);
//            tempCreateQuery.setParameter("excelFileId", request.getExcelFileId());
//            tempCreateQuery.setParameter("numara", request.getNumara());
//            tempCreateQuery.setParameter("bazKaynak", request.getBazKaynak());
//
//            if (request.getTarih1() != null && request.getTarih2() != null) {
//                tempCreateQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
//                tempCreateQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
//            }
//            if (request.getBazList() != null && !request.getBazList().isEmpty()) {
//                tempCreateQuery.setParameter("kaldirilacakBazlar", request.getBazList());
//            }
//
//            tempCreateQuery.executeUpdate();
//
//        } else if ("gsmgorusme,gprs".equals(request.getTable())) {
//            // 3. GSM temp tablosu
//            String gsmSql = String.format("""
//                        CREATE TEMP TABLE temp_baz_temas_gsmgorusme AS
//                        SELECT DISTINCT
//                            to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
//                            baz,
//                            baz_id,
//                            geom
//                        FROM baz.gsmgorusme
//                        WHERE excel_file_id = :excelFileId
//                          AND numara = :numara
//                          AND baz_kaynak = :bazKaynak
//                    """);
//            Query gsmtempCreateQuery = entityManager.createNativeQuery(gsmSql);
//            gsmtempCreateQuery.setParameter("excelFileId", request.getExcelFileId());
//            gsmtempCreateQuery.setParameter("numara", request.getNumara());
//            gsmtempCreateQuery.setParameter("bazKaynak", request.getBazKaynak());
//            gsmtempCreateQuery.executeUpdate();
//
//            String gprsSql = String.format("""
//                        CREATE TEMP TABLE temp_baz_temas_gprs AS
//                        SELECT DISTINCT
//                            to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
//                            baz,
//                            baz_id,
//                            geom
//                        FROM baz.gprs
//                        WHERE excel_file_id = :excelFileId
//                          AND numara = :numara
//                          AND baz_kaynak = :bazKaynak
//                    """);
//            Query gprstempCreateQuery = entityManager.createNativeQuery(gprsSql);
//            gprstempCreateQuery.setParameter("excelFileId", request.getExcelFileId());
//            gprstempCreateQuery.setParameter("numara", request.getNumara());
//            gprstempCreateQuery.setParameter("bazKaynak", request.getBazKaynak());
//            gprstempCreateQuery.executeUpdate();
//
//            String combinedSql = """
//                        CREATE TEMP TABLE temp_baz_temas AS
//                            SELECT * FROM temp_baz_temas_gsmgorusme
//                            UNION
//                            SELECT * FROM temp_baz_temas_gprs
//                    """;
//            entityManager.createNativeQuery(combinedSql).executeUpdate();
//        }
//
//        StringBuilder finalSql = new StringBuilder("""
//                    SELECT
//                        baz,
//                        baz_id,
//                        COUNT(*) AS temasSayisi,
//                        MIN(tarih_ts) AS ilkTemasTarihi,
//                        MAX(tarih_ts) AS sonTemasTarihi,
//                        ST_AsGeoJSON(MIN(geom)) AS geom
//                    FROM temp_baz_temas
//                    GROUP BY baz, baz_id
//                    HAVING COUNT(*) >= :temasSayisi
//                    ORDER BY temasSayisi DESC
//                    LIMIT :limit
//                """);
//
//        Query query = entityManager.createNativeQuery(finalSql.toString());
//        query.setParameter("temasSayisi", request.getTemasSayisi());
//        query.setParameter("limit", request.getLimit());
//
//        List<Object[]> rawResults = query.getResultList();
//
//        return rawResults.stream().map(row -> {
//            BazTemasModel model = new BazTemasModel();
//            model.setBaz((String) row[0]);
//            model.setBazId((String) row[1]);
//            model.setTemasSayisi(((Number) row[2]).longValue());
//            model.setIlkTemasTarihi(convertToLocalDateTime(row[3]));
//            model.setSonTemasTarihi(convertToLocalDateTime(row[4]));
//            model.setGeom((String) row[5]);
//            return model;
//        }).toList();
//
//    }
//
//    public List<Map<String, String>> getTopBazTemaslarBazlar(String table, Long excelFileId, String numara, String bazKaynak){
//        String sql = String.format("""
//        SELECT DISTINCT baz, baz_id
//        FROM baz.%s
//        WHERE excel_file_id = :excelFileId
//          AND numara = :numara
//          AND baz_kaynak = :bazKaynak
//           AND baz !~ '^[0-9]'
//    """, table);
//
//        List<Object[]> rawResults = entityManager.createNativeQuery(sql)
//                .setParameter("excelFileId", excelFileId)
//                .setParameter("numara", numara)
//                .setParameter("bazKaynak", bazKaynak)
//                .getResultList();
//
//        return rawResults.stream()
//                .map(row -> Map.of(
//                        "baz", row[0] != null ? row[0].toString() : "",
//                        "bazId", row[1] != null ? row[1].toString() : ""
//                ))
//                .collect(Collectors.toList());
//    }
//
//    @Transactional
//    public List<BazTemasDetayModel> getTopBazTemaslarDetay(BazFiltreRequestDetay request) {
//        String tableName = request.getTable();
//
//        // 1. Temp tabloyu sil
//        entityManager.createNativeQuery("DROP TABLE IF EXISTS temp_baz_detay").executeUpdate();
//
//        // 2. ROW_NUMBER içeren temp tabloyu oluştur
//        StringBuilder createTempSql = new StringBuilder(String.format("""
//        CREATE TEMP TABLE temp_baz_detay AS
//        SELECT
//            numara,
//            tip,
//            tarih,
//            sure,
//            imei,
//            kaynak_ip,
//            gonderme_boyutu,
//            indirme_boyutu,
//            baz,
//            baz_id,
//            to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') AS tarih_ts,
//            ROW_NUMBER() OVER (
//                PARTITION BY to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')
//                ORDER BY to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') DESC
//            ) AS rn
//        FROM baz.%s
//        WHERE
//            excel_file_id = :excelFileId
//            AND numara = :numara
//            AND baz_kaynak = :bazKaynak
//            AND baz_id = :bazId
//    """, tableName));
//
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            createTempSql.append(" AND to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') BETWEEN :tarih1 AND :tarih2 ");
//        }
//
//        Query tempCreateQuery = entityManager.createNativeQuery(createTempSql.toString());
//        tempCreateQuery.setParameter("excelFileId", request.getExcelFileId());
//        tempCreateQuery.setParameter("numara", request.getNumara());
//        tempCreateQuery.setParameter("bazKaynak", request.getBazKaynak());
//        tempCreateQuery.setParameter("bazId", request.getBazId());
//
//        if (request.getTarih1() != null && request.getTarih2() != null) {
//            tempCreateQuery.setParameter("tarih1", Timestamp.valueOf(request.getTarih1()));
//            tempCreateQuery.setParameter("tarih2", Timestamp.valueOf(request.getTarih2()));
//        }
//
//        tempCreateQuery.executeUpdate();
//
//        // 3. Sadece filtre ve sıralama içeren hızlı final sorgu
//        String finalSql = """
//        SELECT
//            numara,
//            tip,
//            tarih,
//            sure,
//            imei,
//            kaynak_ip,
//            gonderme_boyutu,
//            indirme_boyutu,
//            baz,
//            baz_id
//        FROM temp_baz_detay
//        WHERE rn = 1
//        ORDER BY tarih_ts ASC
//    """;
//
//        Query query = entityManager.createNativeQuery(finalSql);
//        List<Object[]> rawResults = query.getResultList();
//
//        return rawResults.stream().map(row -> {
//            BazTemasDetayModel model = new BazTemasDetayModel();
//            model.setNumara((String) row[0]);
//            model.setTip((String) row[1]);
//            model.setTarih((String) row[2]); // String tarih alanı
//            model.setSure((String) row[3]);
//            model.setImei((String) row[4]);
//            model.setKaynakIp((String) row[5]);
//            model.setGondermeBoyutu((String) row[6]);
//            model.setIndirmeBoyutu((String) row[7]);
//            model.setBaz((String) row[8]);
//            model.setBazId((String) row[9]);
//            return model;
//        }).toList();
//    }


    public List<ImeiTemasModel> getTopImeiTemaslar(String tableName, Long excelFileId, String numara, String bazKaynak) {
        String sql = String.format("""
                    SELECT
                        imei,
                        COUNT(*) AS temasSayisi,
                        MIN(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS ilkTemasTarihi,
                        MAX(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS sonTemasTarihi,
                        COALESCE(STRING_AGG(DISTINCT TRIM(REGEXP_REPLACE(baz, '.*[\\\\s,/]+([A-Za-zÇĞİÖŞÜçğıöşü]+)$', '\\1')), ','), 'BILINMIYOR') AS il
                    FROM baz.%s
                    WHERE excel_file_id = :excelFileId
                      AND numara = :numara
                      AND baz_kaynak = :bazKaynak
                      AND tip != 'Arandı Yönlendirme'
                      AND imei IS NOT NULL
                      AND imei != ''
                      AND baz ~ '^[0-9]+ - opr:[A-Za-z0-9()]+ - .+$'
                    GROUP BY imei
                    ORDER BY temasSayisi DESC
                """, tableName);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("numara", numara);
        query.setParameter("bazKaynak", bazKaynak);

        List<Object[]> rawResults = query.getResultList();

        return rawResults.stream().map(row -> {
            ImeiTemasModel model = new ImeiTemasModel();
            model.setImei((String) row[0]);
            model.setTemasSayisi(((Number) row[1]).longValue());
            model.setIlkTemasTarihi(convertToLocalDateTime(row[2]));
            model.setSonTemasTarihi(convertToLocalDateTime(row[3]));
            model.setIl((String) row[4]);
            return model;
        }).toList();
    }


//    public List<ImeiTemasModel> getTopImeiTemaslar(String tableName, Long excelFileId, String numara, String bazKaynak) {
//        String sql = String.format("""
//                    SELECT
//                        imei,
//                        COUNT(*) AS temasSayisi,
//                        MIN(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS ilkTemasTarihi,
//                        MAX(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS sonTemasTarihi
//                    FROM baz.%s
//                    WHERE excel_file_id = :excelFileId
//                      AND numara = :numara
//                      AND baz_kaynak = :bazKaynak
//                      AND tip != 'Arandı Yönlendirme'
//                      AND imei IS NOT NULL
//                      AND imei != ''
//                    GROUP BY imei
//                    ORDER BY temasSayisi DESC
//                """, tableName);
//
//        Query query = entityManager.createNativeQuery(sql);
//        query.setParameter("excelFileId", excelFileId);
//        query.setParameter("numara", numara);
//        query.setParameter("bazKaynak", bazKaynak);
//
//        List<Object[]> rawResults = query.getResultList();
//
//        return rawResults.stream().map(row -> {
//            ImeiTemasModel model = new ImeiTemasModel();
//            model.setImei((String) row[0]);
//            model.setTemasSayisi(((Number) row[1]).longValue());
//            model.setIlkTemasTarihi(convertToLocalDateTime(row[2]));
//            model.setSonTemasTarihi(convertToLocalDateTime(row[3]));
//            return model;
//        }).toList();
//    }



    public List<ImeiTemasDetayModel> getTopImeiTemaslarDetay(ImeiTemasDetayRequest request) {
        String table =request.getTable().toLowerCase();
        if (!table.equals("gsmgorusme") && !table.equals("gprs")) {
            throw new IllegalArgumentException("Geçersiz tablo adı:  " + table);
        }

        boolean isGsm = request.getTable().equalsIgnoreCase("gsmgorusme");

        String sql;
        if (isGsm) {
            sql = """
            SELECT *
            FROM baz.gsmgorusme
            WHERE excel_file_id = :excelFileId
              AND numara        = :numara
              AND baz_kaynak    = :bazKaynak
              AND imei          = :imei
              AND tip != 'Arandı Yönlendirme'
              AND imei IS NOT NULL
              AND imei <> ''
            ORDER BY tarih
        """;
        } else {
            sql = """
            SELECT *
            FROM baz.gprs
            WHERE excel_file_id = :excelFileId
              AND numara        = :numara
              AND baz_kaynak    = :bazKaynak
              AND imei          = :imei
              AND tip != 'Arandı Yönlendirme'
              AND imei IS NOT NULL
              AND imei <> ''
            ORDER BY tarih
        """;
        }

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("numara", request.getNumara());
        query.setParameter("bazKaynak", request.getBazKaynak());
        query.setParameter("imei", request.getImei());

        List<Object[]> rawResults = query.getResultList();

        return rawResults.stream()
                .map(row -> isGsm
                        ? ImeiTemasDetayModel.fromGsm(row)
                        : ImeiTemasDetayModel.fromGprs(row))
                .toList();
    }

    public List<TcBazliTemasModel> getTcBazliTemaslar(String tableName, Long excelFileId, String numara, String bazKaynak) {
        String sql = String.format("""
                    SELECT DISTINCT g.tc_kimlik_no,
                    STRING_AGG(DISTINCT diger_numara, ' , ') AS diger_numaralar,
                    MIN(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS ilkTemasTarihi,
                    MAX(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS sonTemasTarihi,
                    COUNT(*)
                    FROM baz.%s g
                    WHERE g.tc_kimlik_no = (
                        SELECT a.tc_kimlik_no
                        FROM baz.abonebilgileri a
                        WHERE a.excel_file_id = :excelFileId
                          AND a.numara = :numara
                          AND a.baz_kaynak = :bazKaynak
                          AND a.tc_kimlik_no IS NOT NULL
                          AND a.tc_kimlik_no != ''
                        LIMIT 1
                    ) AND excel_file_id = :excelFileId
                    AND numara = :numara
                    AND baz_kaynak = :bazKaynak
                    AND tc_kimlik_no IS NOT NULL AND tc_kimlik_no != ''
                    GROUP BY tc_kimlik_no
                """, tableName);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("numara", numara);
        query.setParameter("bazKaynak", bazKaynak);

        List<Object[]> rawResults = query.getResultList();

        return rawResults.stream().map(row -> {
            TcBazliTemasModel model = new TcBazliTemasModel();
            model.setTcKimlikNo((String) row[0]);
            model.setDigerNumara((String) row[1]);
            model.setIlkTemasTarihi(convertToLocalDateTime(row[2]));
            model.setSonTemasTarihi(convertToLocalDateTime(row[3]));
            model.setTemasSayisi(((Number) row[4]).longValue());
            return model;
        }).toList();
    }

    public List<IsimTemasDetayModel> getTcBazliTemaslarDetay(GsmTemaslarDetayRequest request) {
        String sql = String.format("""
                    SELECT *
                    FROM baz.%s g
                    WHERE excel_file_id = :excelFileId
                    AND numara = :numara
                    AND baz_kaynak = :bazKaynak
                    AND tc_kimlik_no = :tcKimlikNo
                """, request.getTable());

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("numara", request.getNumara());
        query.setParameter("bazKaynak", request.getBazKaynak());
        query.setParameter("tcKimlikNo", request.getTcKimlikNo());

        List<Object[]> results = query.getResultList();

        return results.stream().map(row -> {
            IsimTemasDetayModel model = new IsimTemasDetayModel();
            model.setNumara(String.valueOf (row[2]));
            model.setTip(String.valueOf (row[3]));
            model.setDigerNumara(String.valueOf(row[4]));
            model.setTarih(String.valueOf(row[5]));
            model.setSure(String.valueOf(row[6]));
            model.setIsimSoyisim(String.valueOf (row[7]));
            model.setTcKimlikNo(String.valueOf (row[8]));
            model.setImei(String.valueOf (row[9]));
            model.setBaz(String.valueOf (row[10]));
            model.setBazId(String.valueOf (row[11]));
            model.setDurum(String.valueOf (row[12]));
            return model;
        }).toList();
    }

    public List<IsimTemasModel> getIsimBazliTemaslar(String tableName, Long excelFileId, String numara, String bazKaynak) {
        String sql = String.format("""
                    SELECT DISTINCT g.isim_soyisim,
                    STRING_AGG(DISTINCT diger_numara, ' , ') AS diger_numaralar,
                    MIN(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS ilkTemasTarihi,
                    MAX(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS sonTemasTarihi,
                    COUNT(*)
                    FROM baz.%s g
                    WHERE g.isim_soyisim = (
                        SELECT CONCAT(TRIM(a.ad), ' ', TRIM(a.soyad))
                        FROM baz.abonebilgileri a
                        WHERE a.excel_file_id = :excelFileId
                          AND a.numara = :numara
                          AND a.baz_kaynak = :bazKaynak
                          AND a.ad IS NOT NULL AND a.ad != ''
                          AND a.soyad IS NOT NULL AND a.soyad != ''
                        LIMIT 1
                    ) AND excel_file_id = :excelFileId
                    AND numara = :numara
                    AND baz_kaynak = :bazKaynak
                    AND isim_soyisim IS NOT NULL AND isim_soyisim != ''
                    GROUP BY isim_soyisim
                """, tableName);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("numara", numara);
        query.setParameter("bazKaynak", bazKaynak);

        List<Object[]> results = query.getResultList();

        return results.stream().map(row -> {
            IsimTemasModel model = new IsimTemasModel();
            model.setIsimSoyisim((String) row[0]);
            model.setDigerNumara((String) row[1]);
            model.setIlkTemasTarihi(convertToLocalDateTime(row[2]));
            model.setSonTemasTarihi(convertToLocalDateTime(row[3]));
            model.setTemasSayisi(((Number) row[4]).longValue());
            return model;
        }).toList();
    }

    public List<IsimTemasDetayModel> getIsimBazliTemaslarDetay(GsmTemaslarDetayRequest request) {

        String sql = String.format("""
                SELECT *
                FROM baz.%s
                WHERE tip != 'Arandı Yönlendirme'
                AND excel_file_id = :excelFileId
                AND numara = :numara
                AND baz_kaynak = :bazKaynak
                AND isim_soyisim = :isimSoyisim
            """, request.getTable());

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("numara", request.getNumara());
        query.setParameter("bazKaynak", request.getBazKaynak());
        query.setParameter("isimSoyisim", request.getIsimSoyisim());

        List<Object[]> results = query.getResultList();

        return results.stream().map(row -> {
            IsimTemasDetayModel model = new IsimTemasDetayModel();
            model.setNumara(String.valueOf (row[2]));
            model.setTip(String.valueOf (row[3]));
            model.setDigerNumara(String.valueOf(row[4]));
            model.setTarih(String.valueOf(row[5]));
            model.setSure(String.valueOf(row[6]));
            model.setIsimSoyisim(String.valueOf (row[7]));
            model.setTcKimlikNo(String.valueOf (row[8]));
            model.setImei(String.valueOf (row[9]));
            model.setBaz(String.valueOf (row[10]));
            model.setBazId(String.valueOf (row[11]));
            model.setDurum(String.valueOf (row[12]));

            return model;
        }).toList();
    }

    public List<IsimTemasModel> getTemaslarBySoyad(String tableName, Long excelFileId, String numara, String bazKaynak) {
        String sql = String.format("""
                    SELECT DISTINCT g.isim_soyisim,
                     STRING_AGG(DISTINCT diger_numara, ' , ') AS diger_numaralar,
                     MIN(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS ilkTemasTarihi,
                    MAX(to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS')) AS sonTemasTarihi,
                    COUNT(*)
                    FROM baz.%s g
                    WHERE g.tip != 'Arandı Yönlendirme'
                      AND EXISTS (
                        SELECT 1
                        FROM baz.abonebilgileri a
                        WHERE a.excel_file_id = :excelFileId
                          AND a.numara = :numara
                          AND a.baz_kaynak = :bazKaynak
                          AND a.soyad IS NOT NULL AND a.soyad != ''
                          AND g.isim_soyisim ILIKE CONCAT('%%', TRIM(a.soyad), '%%')
                    ) AND excel_file_id = :excelFileId
                    AND numara = :numara
                    AND baz_kaynak = :bazKaynak
                    AND isim_soyisim IS NOT NULL AND isim_soyisim != ''
                    GROUP BY isim_soyisim
                """, tableName);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("numara", numara);
        query.setParameter("bazKaynak", bazKaynak);

        List<Object[]> results = query.getResultList();

        return results.stream().map(row -> {
            IsimTemasModel model = new IsimTemasModel();
            model.setIsimSoyisim((String) row[0]);
            model.setDigerNumara((String) row[1]);
            model.setIlkTemasTarihi(convertToLocalDateTime(row[2]));
            model.setSonTemasTarihi(convertToLocalDateTime(row[3]));
            model.setTemasSayisi(((Number) row[4]).longValue());
            return model;
        }).toList();
    }

    public List<IsimTemasDetayModel> getTemaslarBySoyadDetay(GsmTemaslarDetayRequest request) {

        String sql = String.format("""
                SELECT *
                FROM baz.%s
                WHERE tip != 'Arandı Yönlendirme'
                AND excel_file_id = :excelFileId
                AND numara = :numara
                AND baz_kaynak = :bazKaynak
                AND isim_soyisim = :isimSoyisim
            """, request.getTable());

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", request.getExcelFileId());
        query.setParameter("numara", request.getNumara());
        query.setParameter("bazKaynak", request.getBazKaynak());
        query.setParameter("isimSoyisim", request.getIsimSoyisim());

        List<Object[]> results = query.getResultList();

        return results.stream().map(row -> {
            IsimTemasDetayModel model = new IsimTemasDetayModel();
            model.setNumara(String.valueOf (row[2]));
            model.setTip(String.valueOf (row[3]));
            model.setDigerNumara(String.valueOf(row[4]));
            model.setTarih(String.valueOf(row[5]));
            model.setSure(String.valueOf(row[6]));
            model.setIsimSoyisim(String.valueOf (row[7]));
            model.setTcKimlikNo(String.valueOf (row[8]));
            model.setImei(String.valueOf (row[9]));
            model.setBaz(String.valueOf (row[10]));
            model.setBazId(String.valueOf (row[11]));
            model.setDurum(String.valueOf (row[12]));

            return model;
        }).toList();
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
