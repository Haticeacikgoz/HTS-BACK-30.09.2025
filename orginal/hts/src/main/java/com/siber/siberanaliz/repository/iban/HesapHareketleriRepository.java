package com.siber.siberanaliz.repository.iban;

import com.siber.siberanaliz.model.iban.HesapHareketleriModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HesapHareketleriRepository
        extends JpaRepository<HesapHareketleriModel, Long>, JpaSpecificationExecutor<HesapHareketleriModel> {

    // 1. IBAN'sız versiyon
    @Query("SELECT h FROM HesapHareketleriModel h " +
            "WHERE h.sicil = :sicil " +
            "AND h.workspaceName = :workspaceName " +
            "AND h.sorgulananKisiTcknVkn = :sorgulananKisiTcknVkn " +
            "AND h.isleminYonu = :isleminYonu " +
            "AND (:karsiTarafTcknVkn IS NULL OR :karsiTarafTcknVkn = '' OR h.karsiTarafTcknVkn = :karsiTarafTcknVkn)")
    List<HesapHareketleriModel> findHareketler(
            @Param("sicil") String sicil,
            @Param("workspaceName") String workspaceName,
            @Param("sorgulananKisiTcknVkn") String sorgulananKisiTcknVkn,
            @Param("isleminYonu") String isleminYonu,
            @Param("karsiTarafTcknVkn") String karsiTarafTcknVkn);

    // 2. IBAN'lı versiyon
    @Query("SELECT h FROM HesapHareketleriModel h " +
            "WHERE h.sicil = :sicil " +
            "AND h.workspaceName = :workspaceName " +
            "AND h.sorgulananKisiTcknVkn = :sorgulananKisiTcknVkn " +
            "AND h.isleminYonu = :isleminYonu " +
            "AND (:karsiTarafTcknVkn IS NULL OR :karsiTarafTcknVkn = '' OR h.karsiTarafTcknVkn = :karsiTarafTcknVkn) " +
            "AND (:sorgulananKisiIban IS NULL OR :sorgulananKisiIban = '' OR h.sorgulananKisiIban = :sorgulananKisiIban) " +
            "AND (:karsiTarafIban IS NULL OR :karsiTarafIban = '' OR h.karsiTarafIban = :karsiTarafIban)")
    List<HesapHareketleriModel> findHareketlerWithIban(
            @Param("sicil") String sicil,
            @Param("workspaceName") String workspaceName,
            @Param("sorgulananKisiTcknVkn") String sorgulananKisiTcknVkn,
            @Param("isleminYonu") String isleminYonu,
            @Param("karsiTarafTcknVkn") String karsiTarafTcknVkn,
            @Param("sorgulananKisiIban") String sorgulananKisiIban,
            @Param("karsiTarafIban") String karsiTarafIban);

}
