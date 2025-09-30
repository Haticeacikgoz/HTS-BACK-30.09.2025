package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.MesajBilgileriModel;
import com.siber.siberanaliz.repository.verideposu.hts.MesajBilgileriRepositoryCustom;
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

@Repository("MesajBilgileriRepositoryTablo")
public interface MesajBilgileriRepository extends JpaRepository<MesajBilgileriModel, Long>, MesajBilgileriRepositoryCustom, JpaSpecificationExecutor<MesajBilgileriModel> {

    @Query("SELECT g FROM MesajBilgileriModel g " +
           "WHERE (:filter IS NULL OR g.numara LIKE %:filter% OR g.tip LIKE %:filter% OR g.digerNumara LIKE %:filter% OR g.tarih LIKE %:filter% OR g.sure LIKE %:filter% OR g.isimSoyisim LIKE %:filter% OR g.tcKimlikNo LIKE %:filter% OR g.mesajBoyutu LIKE %:filter% OR g.mesajIcerikTipi LIKE %:filter%) " +
           "AND (:excelFileId IS NULL OR g.excelFileId = :excelFileId) " +
           "AND (:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak)")
    Page<MesajBilgileriModel> findAllByGlobalFilter(@Param("filter") String filter,
                                                    @Param("excelFileId") Long excelFileId,
                                                    @Param("bazKaynak") String bazKaynak,
                                                    Pageable pageable);

    @Query("SELECT g FROM MesajBilgileriModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara)")
    List<MesajBilgileriModel> findTopCallers(@Param("excelFileId") Long excelFileId,
                                         @Param("bazKaynak") String bazKaynak,
                                         @Param("numara") String numara,
                                         @Param("digerNumara") String digerNumara);

    @Query("SELECT g FROM MesajBilgileriModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara) AND " +
            "(:tarih IS NULL OR TO_DATE(g.tarih, 'DD.MM.YYYY') = TO_DATE(:tarih, 'YYYY-MM-DD'))")
    List<MesajBilgileriModel> findDateTopCallers(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("numara") String numara,
            @Param("digerNumara") String digerNumara,
            @Param("tarih") String tarih);


    @Query("SELECT g FROM MesajBilgileriModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<MesajBilgileriModel> findCommonSubsPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("numara") String numara,
            @Param("digerNumaraList") List<String> digerNumaraList);

    @Query("SELECT g FROM MesajBilgileriModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<MesajBilgileriModel> findCommonPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("digerNumara") String digerNumara,
            @Param("numaraList") List<String> numaraList);

//    ------------------------------KARSI BAZ----------------------------------

    @Query("SELECT g FROM MesajBilgileriModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:digerNumara IS NULL OR g.digerNumara = :digerNumara) AND " +
            "(:numaraList IS NULL OR g.numara IN :numaraList)")
    List<MesajBilgileriModel> otherFindCommonSubsPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("digerNumara") String digerNumara,
            @Param("numaraList") List<String> numaraList);


    @Query("SELECT g FROM MesajBilgileriModel g WHERE " +
            "(:excelFileId IS NULL OR g.excelFileId = :excelFileId) AND " +
            "(:bazKaynak IS NULL OR g.bazKaynak = :bazKaynak) AND " +
            "(:numara IS NULL OR g.numara = :numara) AND " +
            "(:digerNumaraList IS NULL OR g.digerNumara IN :digerNumaraList)")
    List<MesajBilgileriModel> otherFindCommonPhone(
            @Param("excelFileId") Long excelFileId,
            @Param("bazKaynak") String bazKaynak,
            @Param("digerNumara") String numara,
            @Param("digerNumaraList") List<String> digerNumaraList);


//    ------------------------------ DELETE ----------------------------------

    @Transactional
    @Modifying
    @Query("DELETE FROM MesajBilgileriModel a WHERE a.excelFileId = :excelFileId ")
    void deleteExcelFileId(@Param("excelFileId") Long excelFileId);

    @Transactional
    @Modifying
    @Query("DELETE FROM MesajBilgileriModel a WHERE a.excelFileId = :excelFileId AND a.excelName = :excelName ")
    void deleteExcelName(@Param("excelName") String excelName, @Param("excelFileId") Long excelFileId);


}
