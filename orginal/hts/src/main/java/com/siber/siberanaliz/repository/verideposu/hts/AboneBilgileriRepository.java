package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.AboneBilgileriModel;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AboneBilgileriRepository extends JpaRepository<AboneBilgileriModel, Long> {

    @Query(value = "SELECT * FROM baz.abonebilgileri a WHERE a.excel_file_id = :excelFileId AND a.numara = :numara AND a.baz_kaynak = :bazKaynak", nativeQuery = true)
    List<AboneBilgileriModel> findByExcelFileIdAndNumaraAndBazKaynak(@Param("excelFileId") Long excelFileId,
                                                                     @Param("numara") String numara,
                                                                     @Param("bazKaynak") String bazKaynak);

    @Query(value = "SELECT DISTINCT CONCAT(a.ad, ' ', a.soyad) " +
            "FROM baz.abonebilgileri a " +
            "WHERE a.excel_file_id = :excelFileId " +
            "AND a.baz_kaynak = :bazKaynak " +
            "AND a.numara = :numara " +
            "LIMIT 1", nativeQuery = true)
    String findDistinctAdSoyad(@Param("excelFileId") Long excelFileId,
                               @Param("bazKaynak") String bazKaynak,
                               @Param("numara") String numara);


    @Query("SELECT DISTINCT a.numara, a.ad, a.soyad " +
            "FROM AboneBilgileriModel a " +
            "WHERE a.bazKaynak = :bazKaynak AND a.excelFileId = :excelFileId")
    List<Object[]> findDistinctByBazKaynakAndExcelFileId(@Param("bazKaynak") String bazKaynak,
                                                         @Param("excelFileId") Long excelFileId);


    @Query( value = """
            SELECT DISTINCT a.numara , a.ad, a.soyad
            FROM baz.abonebilgileri a
            WHERE a.excel_file_id = :excelFileId
                AND a.baz_kaynak = 'baz'
                AND a.numara in (
                    SELECT DISTINCT g.numara
                     FROM baz.gsmgorusme g
                     WHERE g.excel_file_id = :excelFileId
                        AND g.baz_kaynak = 'baz'
                        AND g.tip != 'Arandı Yönlendirme'
    )
    """, nativeQuery = true)
    List<Object[]> findDistinctHedefNumaraListesi(@Param("excelFileId") Long excelFileId);


//    ------------------------------ DELETE ----------------------------------

    @Transactional
    @Modifying
    @Query("DELETE FROM AboneBilgileriModel a WHERE a.excelFileId = :excelFileId ")
    void deleteExcelFileId(@Param("excelFileId") Long excelFileId);


    @Transactional
    @Modifying
    @Query("DELETE FROM AboneBilgileriModel a WHERE a.excelFileId = :excelFileId AND a.excelName = :excelName ")
    void deleteExcelName(@Param("excelName") String excelName, @Param("excelFileId") Long excelFileId);

}