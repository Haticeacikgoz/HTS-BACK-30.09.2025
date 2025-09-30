package com.siber.siberanaliz.repository.verideposu.iban;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.hibernate.query.NativeQuery;
import org.hibernate.transform.AliasToEntityMapResultTransformer;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;


@Repository
public class KullaniciExcelListesiPreviewRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private static final String SCHEMA_NAME = "baz";


    public List<String> getTCList(String workspaceName, String sicil) {
        String sql = String.format("""
                    SELECT sorgulanan_kisi_tckn_vkn
                    FROM baz.hesap_hareketleri
                    WHERE workspace_name = :workspaceName
                      AND sicil = :sicil
                      AND sorgulanan_kisi_tckn_vkn IS NOT NULL
                      AND sorgulanan_kisi_tckn_vkn <> ''
                      GROUP BY sorgulanan_kisi_tckn_vkn
                      ORDER BY COUNT(*) DESC
                """);

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("workspaceName", workspaceName);
        query.setParameter("sicil", sicil);

        @SuppressWarnings("unchecked")
        List<String> result = query.getResultList();
        return result;
    }


    /**
     * Verilen tablo adından sicil filtresi ile ilk 5 satırı Map olarak döner.
     */
    @SuppressWarnings("unchecked")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getUnpairedSheetPreview(String tableName, String sicil) {
        // Dinamik sorgu: Dikkat: tableName dinamik olduğu için mutlaka güvenlik kontrolleri yapın!
        String fullTableName = SCHEMA_NAME + "." + tableName;
        String sql = "SELECT * FROM " + fullTableName + " WHERE sicil = :sicil LIMIT 5";
        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("sicil", sicil);
        NativeQuery<?> nativeQuery = query.unwrap(NativeQuery.class);
        nativeQuery.setResultTransformer(AliasToEntityMapResultTransformer.INSTANCE);
        return (List<Map<String, Object>>) nativeQuery.getResultList();
    }

    /**
     * information_schema üzerinden kolon isimlerini döner.
     */
    @SuppressWarnings("unchecked")
    @Transactional(readOnly = true)
    public List<String> getTableColumns(String tableName) {
        String sql = "SELECT column_name FROM information_schema.columns WHERE table_schema = :schemaName AND table_name = :tableName";
        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("schemaName", SCHEMA_NAME);
        query.setParameter("tableName", tableName);
        return (List<String>) query.getResultList();
    }

}