package com.siber.siberanaliz.repository.verideposu.hts;


import com.siber.siberanaliz.model.verideposu.hts.ExcelListesiModel;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExcelListesiRepository extends JpaRepository<ExcelListesiModel, Long> {
    List<ExcelListesiModel> findAllByUploadedByOrderByIdDesc(String sicil);

    @Query(value = "SELECT EXISTS (" +
            "SELECT 1 FROM baz.excellistesi " +
            "WHERE :excelName = ANY(excel_names) AND id = :excelFileId)", nativeQuery = true)
    boolean existsInExcelNames(@Param("excelName") String excelName, @Param("excelFileId") Long excelFileId);


    @Transactional
    @Modifying
    @Query(value = "UPDATE baz.excellistesi" +
            " SET excel_names= array_remove(excel_names, :excelName)" +
            "WHERE id = :excelFileId", nativeQuery = true)
    void deleteExcelName(@Param("excelName") String excelName, @Param("excelFileId") Long excelFileId);
}

