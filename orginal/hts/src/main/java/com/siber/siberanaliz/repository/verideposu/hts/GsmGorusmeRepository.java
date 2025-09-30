package com.siber.siberanaliz.repository.verideposu.hts;


import com.siber.siberanaliz.model.verideposu.hts.GsmGorusmeModel;
import com.siber.siberanaliz.repository.verideposu.hts.GsmGorusmeRepositoryCustom;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository("GsmGorusmeRepositoryTablo")
public interface GsmGorusmeRepository extends JpaRepository<GsmGorusmeModel, Long>, GsmGorusmeRepositoryCustom, JpaSpecificationExecutor<GsmGorusmeModel> {

    @Query("SELECT g FROM GsmGorusmeModel g " +
            "WHERE (:filter IS NULL OR g.numara LIKE %:filter% OR g.tip LIKE %:filter% OR g.digerNumara LIKE %:filter% OR g.tarih LIKE %:filter% OR g.sure LIKE %:filter% OR g.isimSoyisim LIKE %:filter% OR g.tcKimlikNo LIKE %:filter% OR g.imei LIKE %:filter% OR g.baz LIKE %:filter% OR g.durum LIKE %:filter%) " +
            "AND (:excelFileId IS NULL OR g.excelFileId = :excelFileId) " +
            "AND (:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak)")
    Page<GsmGorusmeModel> findAllByGlobalFilter(@Param("filter") String filter,
                                                @Param("excelFileId") Long excelFileId,
                                                @Param("bazKaynak") String bazKaynak,
                                                Pageable pageable);

    @Query(value = """
                WITH baz_data AS (
                    SELECT
                        *,
                        ROW_NUMBER() OVER (ORDER BY tarih) AS row_num
                    FROM baz.gsmgorusme
                    WHERE excel_file_id = :excelFileId and baz_kaynak = :bazKaynak and numara = :numara and diger_numara = :digerNumara  AND durum = 'BAŞARILI'
                ),
                karsi_baz_data AS (
                    SELECT
                        baz AS karsi_baz,
                        ROW_NUMBER() OVER (ORDER BY tarih) AS row_num
                    FROM baz.gsmgorusme
                    WHERE excel_file_id = :excelFileId and baz_kaynak = 'karsiBaz' and numara = :digerNumara and diger_numara = :numara  AND durum = 'BAŞARILI'
                ),
                matched_data AS (
                    SELECT
                        b.numara,
                        b.tip,
                        b.diger_numara,
                        b.tarih,
                        b.sure,
                        b.isim_soyisim,
                        b.tc_kimlik_no,
                        b.imei,
                        b.baz,
                        b.baz_id,
                        b.excel_file_id,
                        b.baz_kaynak,
                        b.durum,
                        COALESCE(k.karsi_baz, 'Kayıt Bulunmadı') as karsi_baz
                    FROM baz_data b
                    LEFT JOIN karsi_baz_data k
                    ON b.row_num = k.row_num
                ),
                extra_baz AS (
                    SELECT
                        numara, tip, diger_numara, tarih, sure, isim_soyisim, tc_kimlik_no, imei, baz, baz_id, excel_file_id, baz_kaynak, durum,
                        'Kayıt Bulunmadı' AS karsi_baz
                    FROM baz.gsmgorusme
                    WHERE excel_file_id = :excelFileId and baz_kaynak = :bazKaynak and numara = :numara and diger_numara = :digerNumara  AND durum = 'BAŞARISIZ'
                )
                SELECT * FROM matched_data
                UNION ALL
                SELECT * FROM extra_baz
                ORDER BY tarih;
            """, nativeQuery = true)
    List<Map<String, Object>> findTopCallers(@Param("excelFileId") Long excelFileId,
                                             @Param("bazKaynak") String bazKaynak,
                                             @Param("numara") String numara,
                                             @Param("digerNumara") String digerNumara);

    @Query(value = """
                WITH ranked_data AS (
                    SELECT
                        g.*
                    FROM
                        baz.gsmgorusme g
                    WHERE
                        g.excel_file_id = :excelFileId
                        AND g.baz_kaynak = :bazKaynak
                        AND g.numara = :numara
                        AND g.diger_numara = :digerNumara
                    UNION ALL
                    SELECT
                        g.*
                    FROM
                        baz.gsmgorusme g
                    WHERE
                        g.excel_file_id = :excelFileId
                        AND g.baz_kaynak = 'karsiBaz'
                        AND g.numara = :digerNumara
                        AND g.diger_numara = :numara
                ),
                geojson_data AS (
                    SELECT
                        id,
                        numara,
                        ST_AsGeoJSON(geom)::json AS geometry,
                        CASE
                            WHEN numara = :numara THEN '#3399ff' -- Örnek renk
                            WHEN numara = :digerNumara THEN '#33cc33' -- Örnek renk
                            ELSE '#0000FF' -- Varsayılan renk
                        END AS renk,
                        to_jsonb(row_to_json(ranked_data.*)) - 'geom' AS properties
                    FROM
                        ranked_data
                    ORDER BY to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') ASC
                )
                SELECT
                    jsonb_build_object(
                        'type', 'FeatureCollection',
                        'features', jsonb_agg(
                            jsonb_build_object(
                                'type', 'Feature',
                                'geometry', geojson_data.geometry,
                                'properties', geojson_data.properties || jsonb_build_object('renk', geojson_data.renk)
                            )
                        )
                    ) AS geojson
                FROM
                    geojson_data;
            """, nativeQuery = true)
    String findTopCallersGeoJson(@Param("excelFileId") Long excelFileId,
                                 @Param("bazKaynak") String bazKaynak,
                                 @Param("numara") String numara,
                                 @Param("digerNumara") String digerNumara);

    @Query(value = """
                WITH ranked_data AS (
                    SELECT
                        g.*
                    FROM
                        baz.gsmgorusme g
                    WHERE
                        g.excel_file_id = :excelFileId
                        AND g.baz_kaynak = :bazKaynak
                        AND g.numara = :numara
                        AND g.diger_numara = :digerNumara
                        AND TO_DATE(tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD')
                    UNION ALL
                    SELECT
                        g.*
                    FROM
                        baz.gsmgorusme g
                    WHERE
                        g.excel_file_id = :excelFileId
                        AND g.baz_kaynak = 'karsiBaz'
                        AND g.numara = :digerNumara
                        AND g.diger_numara = :numara
                        AND TO_DATE(tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD')
                ),
                geojson_data AS (
                    SELECT
                        id,
                        numara,
                        ST_AsGeoJSON(geom)::json AS geometry,
                        CASE
                            WHEN numara = :numara THEN '#FF0000' -- Örnek renk
                            WHEN numara = :digerNumara THEN '#00FF00' -- Örnek renk
                            ELSE '#0000FF' -- Varsayılan renk
                        END AS renk,
                        to_jsonb(row_to_json(ranked_data.*)) - 'geom' AS properties
                    FROM
                        ranked_data
                    ORDER BY to_timestamp(tarih, 'DD.MM.YYYY HH24:MI:SS') ASC
                )
                SELECT
                    jsonb_build_object(
                        'type', 'FeatureCollection',
                        'features', jsonb_agg(
                            jsonb_build_object(
                                'type', 'Feature',
                                'geometry', geojson_data.geometry,
                                'properties', geojson_data.properties || jsonb_build_object('renk', geojson_data.renk)
                            )
                        )
                    ) AS geojson
                FROM
                    geojson_data;
            """, nativeQuery = true)
    String findDateTopCallersGeoJson(@Param("excelFileId") Long excelFileId,
                                     @Param("bazKaynak") String bazKaynak,
                                     @Param("numara") String numara,
                                     @Param("digerNumara") String digerNumara,
                                     @Param("tarih") String tarih);

    @Query(value = """
                WITH baz_data AS (
                    SELECT
                        *,
                        ROW_NUMBER() OVER (ORDER BY tarih) AS row_num
                    FROM baz.gsmgorusme
                    WHERE excel_file_id = :excelFileId and baz_kaynak = :bazKaynak and numara = :numara and diger_numara = :digerNumara
                    and durum = 'BAŞARILI' AND TO_DATE(tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD')
                ),
                karsi_baz_data AS (
                    SELECT
                        baz AS karsi_baz,
                        ROW_NUMBER() OVER (ORDER BY tarih) AS row_num
                    FROM baz.gsmgorusme
                    WHERE excel_file_id = :excelFileId and baz_kaynak = 'karsiBaz' and numara = :digerNumara and diger_numara = :numara
                    and durum = 'BAŞARILI' AND TO_DATE(tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD')
                ),
                matched_data AS (
                    SELECT
                        b.numara,
                        b.tip,
                        b.diger_numara,
                        b.tarih,
                        b.sure,
                        b.isim_soyisim,
                        b.tc_kimlik_no,
                        b.imei,
                        b.baz,
                        b.baz_id,
                        b.excel_file_id,
                        b.baz_kaynak,
                        b.durum,
                        COALESCE(k.karsi_baz, 'Kayıt Bulunmadı') as karsi_baz
                    FROM baz_data b
                    LEFT JOIN karsi_baz_data k
                    ON b.row_num = k.row_num
                ),
                extra_baz AS (
                    SELECT
                        numara, tip, diger_numara, tarih, sure, isim_soyisim, tc_kimlik_no, imei, baz, baz_id, excel_file_id, baz_kaynak, durum,
                        'Kayıt Bulunmadı' AS karsi_baz
                    FROM baz.gsmgorusme
                    WHERE excel_file_id = :excelFileId and baz_kaynak = :bazKaynak and numara = :numara and diger_numara = :digerNumara
                    and durum = 'BAŞARISIZ' AND TO_DATE(tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD')
                )
                SELECT * FROM matched_data
                UNION ALL
                SELECT * FROM extra_baz
                ORDER BY tarih;
            """, nativeQuery = true)
    List<Map<String, Object>> findDateTopCallers(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("numara") String numara,
            @Param("digerNumara") String digerNumara,
            @Param("tarih") String tarih);


    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<GsmGorusmeModel> findCommonSubsPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("numara") String numara,
            @Param("digerNumaraList") List<String> digerNumaraList);


    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakNumara IS NULL OR g.digerNumara = :ortakNumara) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<GsmGorusmeModel> findCommonPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakNumara") String ortakNumara,
            @Param("numaraList") List<String> numaraList);

    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakTc IS NULL OR g.tcKimlikNo = :ortakTc) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<GsmGorusmeModel> findCommonIdentity(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakTc") String ortakTc,
            @Param("numaraList") List<String> numaraList);


    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakBazlar IS NULL OR g.bazId = :ortakBazlar) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<GsmGorusmeModel> findCommonBaz(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakBazlar") String ortakBazlar,
            @Param("numaraList") List<String> numaraList);

    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortak_imei IS NULL OR g.imei = :ortak_imei) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<GsmGorusmeModel> findCommonImei(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortak_imei") String ortak_imei,
            @Param("numaraList") List<String> numaraList);

//    ------------------------------KARSI BAZ----------------------------------

    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<GsmGorusmeModel> otherFindCommonSubsPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("digerNumara") String digerNumara,
            @Param("numaraList") List<String> numaraList);


    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakNumara IS NULL OR g.numara = :ortakNumara) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<GsmGorusmeModel> otherFindCommonPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakNumara") String ortakNumara,
            @Param("digerNumaraList") List<String> digerNumaraList);

    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakTc IS NULL OR g.tcKimlikNo = :ortakTc) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<GsmGorusmeModel> otherFindCommonIdentity(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakTc") String ortakTc,
            @Param("digerNumaraList") List<String> digerNumaraList);


    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakBazlar IS NULL OR g.bazId = :ortakBazlar) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<GsmGorusmeModel> otherFindCommonBaz(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakBazlar") String ortakBazlar,
            @Param("digerNumaraList") List<String> digerNumaraList);

    @Query("SELECT g FROM GsmGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortak_imei IS NULL OR g.imei = :ortak_imei) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<GsmGorusmeModel> otherFindCommonImei(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortak_imei") String ortak_imei,
            @Param("digerNumaraList") List<String> digerNumaraList);

//    ------------------------------ DELETE ----------------------------------

    @Transactional
    @Modifying
    @Query("DELETE FROM GsmGorusmeModel a WHERE a.excelFileId = :excelFileId ")
    void deleteExcelFileId(@Param("excelFileId") Long excelFileId);

//    long countByExcelName(String excelName);

    @Transactional
    @Modifying
    @Query("DELETE FROM GsmGorusmeModel a WHERE a.excelFileId = :excelFileId AND a.excelName = :excelName ")
    void deleteExcelName(@Param("excelName") String excelName, @Param("excelFileId") Long excelFileId);

}
