package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.SabitTelefonGorusmeModel;
import com.siber.siberanaliz.repository.verideposu.hts.SabitTelefonGorusmeRepositoryCustom;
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

@Repository("SabitTelefonGorusmeRepositoryTablo")
public interface SabitTelefonGorusmeRepository extends JpaRepository<SabitTelefonGorusmeModel, Long>, SabitTelefonGorusmeRepositoryCustom, JpaSpecificationExecutor<SabitTelefonGorusmeModel> {

    @Query("SELECT g FROM SabitTelefonGorusmeModel g " +
           "WHERE (:filter IS NULL OR g.numara LIKE %:filter% OR g.tip LIKE %:filter% OR g.digerNumara LIKE %:filter% OR g.tarih LIKE %:filter% OR g.sure LIKE %:filter% OR g.isimSoyisim LIKE %:filter% OR g.tcKimlikNo LIKE %:filter% OR g.durum LIKE %:filter%) " +
           "AND (:excelFileId IS NULL OR g.excelFileId = :excelFileId) " +
           "AND (:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak)")
    Page<SabitTelefonGorusmeModel> findAllByGlobalFilter(@Param("filter") String filter,
                                                         @Param("excelFileId") Long excelFileId,
                                                         @Param("bazKaynak") String bazKaynak,
                                                         Pageable pageable);

    @Query("SELECT g FROM SabitTelefonGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara)")
    List<SabitTelefonGorusmeModel> findTopCallers(@Param("excelFileId") Long excelFileId,
                                         @Param("bazKaynak") String bazKaynak,
                                         @Param("numara") String numara,
                                         @Param("digerNumara") String digerNumara);

    @Query("SELECT g FROM SabitTelefonGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara) AND " +
            "(:tarih IS NULL OR TO_DATE(g.tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD'))")
    List<SabitTelefonGorusmeModel> findDateTopCallers(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("numara") String numara,
            @Param("digerNumara") String digerNumara,
            @Param("tarih") String tarih);



    @Query("SELECT g FROM SabitTelefonGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<SabitTelefonGorusmeModel> findCommonSubsPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("numara") String numara,
            @Param("digerNumaraList") List<String> digerNumaraList);

    @Query("SELECT g FROM SabitTelefonGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<SabitTelefonGorusmeModel> findCommonPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("digerNumara") String digerNumara,
            @Param("numaraList") List<String> numaraList);


    @Query("SELECT g FROM SabitTelefonGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakTc IS NULL OR g.tcKimlikNo = :ortakTc) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<SabitTelefonGorusmeModel> findCommonIdentity(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakTc") String ortakTc,
            @Param("numaraList") List<String> numaraList);

//    ------------------------------KARSI BAZ----------------------------------

    @Query("SELECT g FROM SabitTelefonGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<SabitTelefonGorusmeModel> otherFindCommonSubsPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("digerNumara") String digerNumara,
            @Param("numaraList") List<String> numaraList);


    @Query("SELECT g FROM SabitTelefonGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<SabitTelefonGorusmeModel> otherFindCommonPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("digerNumara") String numara,
            @Param("digerNumaraList") List<String> digerNumaraList);


    @Query("SELECT g FROM SabitTelefonGorusmeModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:ortakTc IS NULL OR g.tcKimlikNo = :ortakTc) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<SabitTelefonGorusmeModel> otherFindCommonIdentity(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("ortakTc") String ortakTc,
            @Param("digerNumaraList") List<String> digerNumaraList);


//    ------------------------------ DELETE ----------------------------------

    @Transactional
    @Modifying
    @Query("DELETE FROM SabitTelefonGorusmeModel a WHERE a.excelFileId = :excelFileId ")
    void deleteExcelFileId(@Param("excelFileId") Long excelFileId);


    @Transactional
    @Modifying
    @Query("DELETE FROM SabitTelefonGorusmeModel a WHERE a.excelFileId = :excelFileId AND a.excelName = :excelName ")
    void deleteExcelName(@Param("excelName") String excelName, @Param("excelFileId") Long excelFileId);

}
