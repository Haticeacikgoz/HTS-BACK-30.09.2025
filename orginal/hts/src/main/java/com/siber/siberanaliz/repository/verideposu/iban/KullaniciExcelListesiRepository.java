package com.siber.siberanaliz.repository.verideposu.iban;

import com.siber.siberanaliz.model.verideposu.iban.KullaniciExcelListesiModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KullaniciExcelListesiRepository extends JpaRepository<KullaniciExcelListesiModel, Long> {

    @Query("SELECT DISTINCT k.workspaceName FROM KullaniciExcelListesiModel k WHERE k.sicil = :sicil")
    List<String> findDistinctWorkspaceNameBySicil(String sicil);


    @Query("SELECT DISTINCT k.workspaceName FROM KullaniciExcelListesiModel k WHERE k.sicil = :sicil AND k.status = true")
    List<String> findDistinctActiveWorkspaceNameBySicil(String sicil);


    List<KullaniciExcelListesiModel> findBySicilOrderByUploadTimeDesc(String sicil);

    // Verilen sicil ve tableName için kayıt sayısını döner.
    long countBySicilAndTableName(String sicil, String tableName);

    // Verilen sicil ve tableName için kayıtları siler.
    void deleteBySicilAndTableName(String sicil, String tableName);

}
