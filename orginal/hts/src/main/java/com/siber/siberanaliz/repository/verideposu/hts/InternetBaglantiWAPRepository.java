package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.InternetBaglantiWAPModel;
import com.siber.siberanaliz.repository.verideposu.hts.InternetBaglantiWAPRepositoryCustom;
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

@Repository("InternetBaglantiWAPRepositoryTablo")
public interface InternetBaglantiWAPRepository extends JpaRepository<InternetBaglantiWAPModel, Long>, InternetBaglantiWAPRepositoryCustom, JpaSpecificationExecutor<InternetBaglantiWAPModel> {

    @Query("SELECT g FROM InternetBaglantiWAPModel g " +
           "WHERE (:filter IS NULL OR g.numara LIKE %:filter% OR g.tip LIKE %:filter% OR g.tarih LIKE %:filter% OR g.sure LIKE %:filter% OR g.imei LIKE %:filter% OR g.kaynakIp LIKE %:filter% OR g.hedefIp LIKE %:filter% OR g.erisilenSayfa LIKE %:filter% OR g.gondermeBoyutu LIKE %:filter% OR g.indirmeBoyutu LIKE %:filter% OR g.baz LIKE %:filter% OR g.bazId LIKE %:filter%) " +
           "AND (:excelFileId IS NULL OR g.excelFileId = :excelFileId) " +
           "AND (:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak)")
    Page<InternetBaglantiWAPModel> findAllByGlobalFilter(@Param("filter") String filter,
                                                         @Param("excelFileId") Long excelFileId,
                                                         @Param("bazKaynak") String bazKaynak,
                                                         Pageable pageable);

    @Query("SELECT g FROM InternetBaglantiWAPModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumara IS NULL OR g.bazId = :digerNumara)")
    List<InternetBaglantiWAPModel> findTopCallers(@Param("excelFileId") Long excelFileId,
                                         @Param("bazKaynak") String bazKaynak,
                                         @Param("numara") String numara,
                                         @Param("digerNumara") String digerNumara);

    @Query(value = """
            WITH ranked_data AS (
                SELECT
                    g.*
                FROM
                    baz.wap g
                WHERE
                    g.excel_file_id = :excelFileId
                    AND g.baz_kaynak = :bazKaynak
                    AND g.numara = :numara
                    AND g.baz_id = :digerNumara
            ),
            geojson_data AS (
                SELECT
                    id,
                    numara,
                    ST_AsGeoJSON(geom)::json AS geometry,
                    CASE
                        WHEN numara = :numara THEN '#FF0000' -- Örnek renk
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
                    baz.wap g
                WHERE
                    g.excel_file_id = :excelFileId
                    AND g.baz_kaynak = :bazKaynak
                    AND g.numara = :numara
                    AND g.baz_id = :digerNumara
                    AND TO_DATE(tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD')
            ),
            geojson_data AS (
                SELECT
                    id,
                    numara,
                    ST_AsGeoJSON(geom)::json AS geometry,
                    CASE
                        WHEN numara = :numara THEN '#FF0000' -- Örnek renk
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


    @Query("SELECT g FROM InternetBaglantiWAPModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumara IS NULL OR g.bazId = :digerNumara) AND " +
            "(:tarih IS NULL OR TO_DATE(g.tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD'))")
    List<InternetBaglantiWAPModel> findDateTopCallers(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("numara") String numara,
            @Param("digerNumara") String digerNumara,
            @Param("tarih") String tarih);


    @Query("SELECT g FROM InternetBaglantiWAPModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakBazlar IS NULL OR g.bazId = :ortakBazlar) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<InternetBaglantiWAPModel> findCommonBaz(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakBazlar") String ortakBazlar,
            @Param("numaraList") List<String> numaraList);

    @Query("SELECT g FROM InternetBaglantiWAPModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortak_imei IS NULL OR g.imei = :ortak_imei) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<InternetBaglantiWAPModel> findCommonImei(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortak_imei") String ortak_imei,
            @Param("numaraList") List<String> numaraList);

//    ------------------------------ DELETE ----------------------------------

    @Transactional
    @Modifying
    @Query("DELETE FROM InternetBaglantiWAPModel a WHERE a.excelFileId = :excelFileId ")
    void deleteExcelFileId(@Param("excelFileId") Long excelFileId);

    @Transactional
    @Modifying
    @Query("DELETE FROM InternetBaglantiWAPModel a WHERE a.excelFileId = :excelFileId AND a.excelName = :excelName ")
    void deleteExcelName(@Param("excelName") String excelName, @Param("excelFileId") Long excelFileId);


}