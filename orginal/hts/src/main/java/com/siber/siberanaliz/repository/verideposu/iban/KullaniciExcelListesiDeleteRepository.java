package com.siber.siberanaliz.repository.verideposu.iban;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class KullaniciExcelListesiDeleteRepository {

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Dinamik tabloyu DROP eder.
     */
    @Transactional
    public void dropDynamicTable(String tableName) {
        String fullTableName = "baz." + tableName;
        // Güvenlik açısından tablo adını doğrulamak faydalı olabilir
        entityManager.createNativeQuery("DROP TABLE " + fullTableName).executeUpdate();
    }

    /**
     * Hesap_hareketleri tablosundan, verilen sicil ve tableName'e göre kayıtları siler.
     *
     * @return etkilenen satır sayısı
     */
    @Transactional
    public int deleteFromHesapHareketleri(String sicil, String tableName) {
        return entityManager.createNativeQuery("DELETE FROM baz.hesap_hareketleri WHERE sicil = ? AND table_name = ?")
                .setParameter(1, sicil)
                .setParameter(2, tableName)
                .executeUpdate();
    }

    /**
     * Kullanici_excel_listesi tablosundan, verilen sicil ve tableName'e göre kayıtları siler.
     *
     * @return etkilenen satır sayısı
     */
    @Transactional
    public int deleteFromKullaniciExcelListesi(String sicil, String tableName) {
        return entityManager.createNativeQuery("DELETE FROM baz.kullanici_excel_listesi WHERE sicil = ? AND table_name = ?")
                .setParameter(1, sicil)
                .setParameter(2, tableName)
                .executeUpdate();
    }
}
