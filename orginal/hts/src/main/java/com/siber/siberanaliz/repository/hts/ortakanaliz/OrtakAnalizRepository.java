package com.siber.siberanaliz.repository.hts.ortakanaliz;


import com.siber.siberanaliz.model.hts.ortakanaliz.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class OrtakAnalizRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<EnCokGorusmeYapanlarModel> findTopCallers(String table, Long excelFileId, String bazKaynak, String numara) {
        String sql = "WITH tip_ozet AS (" +
                "    SELECT g.numara, g.diger_numara, g.isim_soyisim, g.tip, COUNT(*) AS tip_gorusme_sayisi, " +
                "           SUM(CAST(REGEXP_REPLACE(g.sure, '[^0-9]', '', 'g') AS INTEGER)) AS tip_gorusme_suresi " +
                "    FROM " + table + " g " +
                "    WHERE g.excel_file_id = :excelFileId AND g.baz_kaynak = :bazKaynak AND g.numara = :numara " +
                "    GROUP BY g.numara, g.diger_numara, g.isim_soyisim, g.tip " +
                ") " +
                "SELECT numara, diger_numara, isim_soyisim, SUM(tip_gorusme_sayisi) AS toplam_gorusme_sayisi, " +
                "       SUM(tip_gorusme_suresi) AS toplam_gorusme_suresi_saniye, " +
                "       STRING_AGG(tip || ': ' || tip_gorusme_sayisi, ', ') AS tip_detaylari " +
                "FROM tip_ozet " +
                "GROUP BY numara, diger_numara, isim_soyisim " +
                "ORDER BY numara, toplam_gorusme_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);
        query.setParameter("numara", numara);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `EnCokGorusmeYapanlarModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            EnCokGorusmeYapanlarModel model = new EnCokGorusmeYapanlarModel();
            model.setNumara((String) row[0]); // numara
            model.setDigerNumara((String) row[1]); // diger_numara
            model.setIsimSoyisim((String) row[2]); // isim_soyisim
            model.setToplamGorusmeSayisi(row[3] != null ? row[3].toString() : "0"); // toplam_gorusme_sayisi
            model.setToplamGorusmeSuresiSaniye(row[4] != null ? row[3].toString() : "0"); // toplam_gorusme_suresi_saniye
            model.setTipDetaylari((String) row[5]); // tip_detaylari
            return model;
        }).toList();
    }

    public List<EncokBazaBaglananlarModel> findTopBazs(String table, Long excelFileId, String bazKaynak, String numara) {
        String sql = "WITH baz_ozet AS (" +
                "    SELECT g.numara, g.baz_id, g.baz, COUNT(*) AS baglanma_sayisi, " +
                "           SUM(CAST(REGEXP_REPLACE(g.sure, '[^0-9]', '', 'g') AS INTEGER)) AS baglanma_suresi " +
                "    FROM " + table + " g " +
                "    WHERE g.excel_file_id = :excelFileId AND g.baz_kaynak = :bazKaynak AND g.numara = :numara " +
                "    GROUP BY g.numara, g.baz_id, g.baz " +
                ") " +
                "SELECT numara, SUM(baglanma_sayisi) AS toplam_baglanma_sayisi, " +
                "       SUM(baglanma_suresi) AS toplam_baglanma_suresi_saniye, " +
                "       baz, baz_id " +
                "FROM baz_ozet " +
                "GROUP BY numara, baz_id, baz " +
                "ORDER BY numara, toplam_baglanma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);
        query.setParameter("numara", numara);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `EnCokGorusmeYapanlarModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            EncokBazaBaglananlarModel model = new EncokBazaBaglananlarModel();
            model.setNumara((String) row[0]);
            model.setToplamBaglanmaSayisi(row[1] != null ? row[1].toString() : "0");
            model.setToplamBaglanmaSuresiSaniye(row[2] != null ? row[2].toString() : "0");
            model.setBaz((String) row[3]);
            model.setBazId((String) row[4]);
            return model;
        }).toList();
    }

    public List<EnCokGorusmeYapanlarModel> findDateTopCallers(String table, Long excelFileId, String bazKaynak, String numara) {
        String sql = "WITH tip_ozet AS (" +
                "    SELECT g.numara, g.diger_numara, g.isim_soyisim, TO_DATE(SPLIT_PART(g.tarih, ' ', 1), 'DD.MM.YYYY') AS gorusme_gunu, g.tip, " +
                "   COUNT(*) AS tip_gorusme_sayisi, SUM(CAST(REGEXP_REPLACE(g.sure, '[^0-9]', '', 'g') AS INTEGER)) AS tip_gorusme_suresi " +
                "    FROM " + table + " g " +
                "    WHERE g.excel_file_id = :excelFileId AND g.baz_kaynak = :bazKaynak AND g.numara = :numara " +
                "    GROUP BY g.numara, g.diger_numara, g.isim_soyisim, TO_DATE(SPLIT_PART(g.tarih, ' ', 1), 'DD.MM.YYYY'), g.tip " +
                ") " +
                "SELECT numara, diger_numara, isim_soyisim, gorusme_gunu, SUM(tip_gorusme_sayisi) AS toplam_gorusme_sayisi, " +
                "       SUM(tip_gorusme_suresi) AS toplam_gorusme_suresi_saniye, " +
                "       STRING_AGG(tip || ': ' || tip_gorusme_sayisi, ', ') AS tip_detaylari " +
                "FROM tip_ozet " +
                "GROUP BY numara, diger_numara, isim_soyisim, gorusme_gunu " +
                "ORDER BY numara, toplam_gorusme_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);
        query.setParameter("numara", numara);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `EnCokGorusmeYapanlarModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            EnCokGorusmeYapanlarModel model = new EnCokGorusmeYapanlarModel();
            model.setNumara((String) row[0]); // numara
            model.setDigerNumara((String) row[1]); // diger_numara
            model.setIsimSoyisim((String) row[2]); // isim_soyisim
            model.setGorusmeGunu(row[3] != null ? row[3].toString() : "0"); // toplam_gorusme_sayisi
            model.setToplamGorusmeSayisi(row[4] != null ? row[4].toString() : "0"); // toplam_gorusme_sayisi
            model.setToplamGorusmeSuresiSaniye(row[5] != null ? row[5].toString() : "0"); // toplam_gorusme_suresi_saniye
            model.setTipDetaylari((String) row[6]); // tip_detaylari
            return model;
        }).toList();
    }

    public List<EncokBazaBaglananlarModel> findDateTopBazs(String table, Long excelFileId, String bazKaynak , String numara) {
        String sql = "WITH baz_ozet AS (" +
                "    SELECT g.numara, g.baz_id, g.baz, TO_DATE(SPLIT_PART(g.tarih, ' ', 1), 'DD.MM.YYYY') AS baglanma_gunu, COUNT(*) AS baglanma_sayisi, " +
                "           SUM(CAST(REGEXP_REPLACE(g.sure, '[^0-9]', '', 'g') AS INTEGER)) AS baglanma_suresi " +
                "    FROM " + table + " g " +
                "    WHERE g.excel_file_id = :excelFileId AND g.baz_kaynak = :bazKaynak AND g.numara = :numara " +
                "    GROUP BY g.numara, g.baz_id, g.baz, TO_DATE(SPLIT_PART(g.tarih, ' ', 1), 'DD.MM.YYYY') " +
                ") " +
                "SELECT numara, baglanma_gunu, SUM(baglanma_sayisi) AS toplam_baglanma_sayisi, " +
                "       SUM(baglanma_suresi) AS toplam_baglanma_suresi_saniye, " +
                "       baz, baz_id " +
                "FROM baz_ozet " +
                "GROUP BY numara, baz_id, baz, baglanma_gunu " +
                "ORDER BY numara, toplam_baglanma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);
        query.setParameter("numara", numara);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `EnCokGorusmeYapanlarModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            EncokBazaBaglananlarModel model = new EncokBazaBaglananlarModel();
            model.setNumara((String) row[0]);
            model.setBaglanmaGunu(row[1] != null ? row[1].toString() : "0");
            model.setToplamBaglanmaSayisi(row[2] != null ? row[2].toString() : "0");
            model.setToplamBaglanmaSuresiSaniye(row[3] != null ? row[3].toString() : "0");
            model.setBaz((String) row[4]);
            model.setBazId((String) row[5]);
            return model;
        }).toList();
    }

    public List<OrtakTelefonGorusmeModel> findCommonPhone(String table, Long excelFileId, String bazKaynak) {
        String sql = "SELECT DISTINCT " +
                "    g.diger_numara AS ortak_numara, " +
                "    STRING_AGG(DISTINCT g.isim_soyisim, ', ') AS ortak_isim_soyisim, " +
                "    COUNT(*) AS gorusme_sayisi, " +
                "    COUNT(DISTINCT g.numara) AS gorusulen_numara_sayisi, " +
                "    STRING_AGG(DISTINCT g.numara, ', ') AS gorusulen_numaralar " +
                "FROM " + table + " g " +
                "WHERE g.diger_numara IN ( " +
                "    SELECT g1.diger_numara " +
                "    FROM " + table + " g1 " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "        AND baz_kaynak = :bazKaynak " +
                "    ) a ON g1.numara = a.numara " +
                "    WHERE g1.excel_file_id = :excelFileId " +
                "    AND g1.baz_kaynak = :bazKaynak " +
                "    GROUP BY g1.diger_numara " +
                "    HAVING COUNT(DISTINCT g1.numara) > 1 " +
                ") " +
                "AND g.excel_file_id = :excelFileId " +
                "AND g.baz_kaynak = :bazKaynak " +
                "GROUP BY g.diger_numara " +
                "ORDER BY gorusme_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `OrtakTelefonGorusmeModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            OrtakTelefonGorusmeModel model = new OrtakTelefonGorusmeModel();
            model.setOrtakNumara((String) row[0]); // ortak_numara
            model.setOrtakIsimSoyisim((String) row[1]); // ortak_isim_soyisim
            model.setGorusmeSayisi(row[2] != null ? row[2].toString() : "0"); // gorusme_sayisi
            model.setGorusulenNumaraSayisi(row[3] != null ? row[3].toString() : "0"); // gorusulen_numara_sayisi
            model.setGorusulenNumaralar((String) row[4]); // gorusulen_numaralar
            return model;
        }).toList();
    }

    public List<OrtakGorusulenTcModel> findCommonIdentity(String table, Long excelFileId, String bazKaynak) {
        String sql = "SELECT DISTINCT " +
                "    g.tc_kimlik_no AS ortak_tc, " +
                "    STRING_AGG(DISTINCT g.diger_numara, ',') AS tc_kayitli_numaralar, " +
                "    STRING_AGG(DISTINCT g.isim_soyisim, ', ') AS tc_kayitli_isim_soyisim, " +
                "    COUNT(*) AS konusma_sayisi, " +
                "    COUNT(DISTINCT g.numara) AS konusma_numara_sayisi, " +
                "    STRING_AGG(DISTINCT g.numara, ', ') AS numaralar " +
                "FROM " + table + " g " +
                "WHERE g.tc_kimlik_no IN ( " +
                "    SELECT g1.tc_kimlik_no " +
                "    FROM " + table + " g1 " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "        AND baz_kaynak = :bazKaynak " +
                "    ) a ON g1.numara = a.numara " +
                "    WHERE g1.excel_file_id = :excelFileId " +
                "    AND g1.baz_kaynak = :bazKaynak " +
                "    GROUP BY g1.tc_kimlik_no " +
                "    HAVING COUNT(DISTINCT g1.numara) > 1 " +
                ") " +
                "AND g.excel_file_id = :excelFileId " +
                "AND g.baz_kaynak = :bazKaynak " +
                "GROUP BY g.tc_kimlik_no " +
                "ORDER BY konusma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `OrtakGorusulenTcModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            OrtakGorusulenTcModel model = new OrtakGorusulenTcModel();
            model.setOrtakTc((String) row[0]); // ortak_tc
            model.setTcKayitliNumaralar((String) row[1]); // tc_kayitli_numaralar
            model.setTcKayitliIsimSoyisim((String) row[2]); // tc_kayitli_isim_soyisim
            model.setKonusmaSayisi(row[3] != null ? row[3].toString() : "0"); // konusma_sayisi
            model.setKonusmaNumaraSayisi(row[4] != null ? row[4].toString() : "0"); // konusma_numara_sayisi
            model.setNumaralar((String) row[5]); // numaralar
            return model;
        }).toList();
    }

    public List<OrtakGorusulenBazModel> findCommonBaz(String table, Long excelFileId, String bazKaynak) {
        String sql = "SELECT DISTINCT " +
                "    g.baz_id AS ortak_bazlar, " +
                "    COUNT(*) AS konusma_sayisi, " +
                "    COUNT(DISTINCT g.numara) AS konusma_numara_sayisi, " +
                "    STRING_AGG(DISTINCT g.numara, ', ') AS numaralar " +
                "FROM " + table + " g " +
                "WHERE g.baz_id IN ( " +
                "    SELECT g1.baz_id " +
                "    FROM " + table + " g1 " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "        AND baz_kaynak = :bazKaynak " +
                "    ) a ON g1.numara = a.numara " +
                "    WHERE g1.excel_file_id = :excelFileId " +
                "    AND g1.baz_kaynak = :bazKaynak " +
                "    GROUP BY g1.baz_id " +
                "    HAVING COUNT(DISTINCT g1.numara) > 1 " +
                ") " +
                "AND g.excel_file_id = :excelFileId " +
                "AND g.baz_kaynak = :bazKaynak " +
                "GROUP BY g.baz_id " +
                "ORDER BY konusma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `OrtakGorusulenBazModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            OrtakGorusulenBazModel model = new OrtakGorusulenBazModel();
            model.setOrtakBazlar((String) row[0]); // ortak_bazlar
            model.setKonusmaSayisi(row[1] != null ? row[1].toString() : "0"); // konusma_sayisi
            model.setKonusmaNumaraSayisi(row[2] != null ? row[2].toString() : "0"); // konusma_numara_sayisi
            model.setNumaralar((String) row[3]); // numaralar
            return model;
        }).toList();
    }

    public List<OrtakGorusulenImeiModel> findCommonImei(String table, Long excelFileId, String bazKaynak) {
        String sql = "SELECT DISTINCT " +
                "    g.imei AS ortak_imei, " +
                "    COUNT(*) AS konusma_sayisi, " +
                "    COUNT(DISTINCT g.numara) AS konusma_numara_sayisi, " +
                "    STRING_AGG(DISTINCT g.numara, ', ') AS numaralar " +
                "FROM " + table + " g " +
                "WHERE g.imei IN ( " +
                "    SELECT g1.imei " +
                "    FROM " + table + " g1 " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "        AND baz_kaynak = :bazKaynak " +
                "    ) a ON g1.numara = a.numara " +
                "    WHERE g1.excel_file_id = :excelFileId " +
                "    AND g1.baz_kaynak = :bazKaynak " +
                "    GROUP BY g1.imei " +
                "    HAVING COUNT(DISTINCT g1.numara) > 1 " +
                ") " +
                "AND g.excel_file_id = :excelFileId " +
                "AND g.baz_kaynak = :bazKaynak " +
                "GROUP BY g.imei " +
                "ORDER BY konusma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `OrtakGorusulenImeiModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            OrtakGorusulenImeiModel model = new OrtakGorusulenImeiModel();
            model.setOrtak_imei((String) row[0]); // ortak_imei
            model.setKonusmaSayisi(row[1] != null ? row[1].toString() : "0"); // konusma_sayisi
            model.setKonusmaNumaraSayisi(row[2] != null ? row[2].toString() : "0"); // konusma_numara_sayisi
            model.setNumaralar((String) row[3]); // numaralar
            return model;
        }).toList();
    }

    public List<NumaralarArasindaGorusmeModel> findCommonSubsPhone(String table, Long excelFileId, String bazKaynak) {
        String sql = "WITH diger_numaralar AS ( " +
                "    SELECT numara, " +
                "           diger_numara, " +
                "           COUNT(*) AS konusma_sayisi, " +
                "           SUM(CAST(REGEXP_REPLACE(sure, '[^0-9]', '', 'g') AS INTEGER)) AS gorusme_suresi " +
                "    FROM " + table + " g " +
                "    WHERE g.diger_numara IN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "          AND baz_kaynak = :bazKaynak " +
                "    ) " +
                "    AND excel_file_id = :excelFileId " +
                "    AND baz_kaynak = :bazKaynak " +
                "    GROUP BY numara, diger_numara " +
                ") " +
                "SELECT d.numara, " +
                "       SUM(konusma_sayisi) AS toplam_konusma_sayisi, " +
                "       SUM(gorusme_suresi) AS toplam_gorusme_suresi_saniye, " +
                "       STRING_AGG(DISTINCT diger_numara || ' (' || d.konusma_sayisi || ')', ', ') AS gorustugu_numaralar " +
                "FROM diger_numaralar d " +
                "WHERE d.numara IN ( " +
                "    SELECT DISTINCT numara " +
                "    FROM baz.abonebilgileri " +
                "    WHERE excel_file_id = :excelFileId " +
                "      AND baz_kaynak = :bazKaynak " +
                ") " +
                "GROUP BY d.numara " +
                "ORDER BY toplam_konusma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `NumaralarArasindaGorusmeModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            NumaralarArasindaGorusmeModel model = new NumaralarArasindaGorusmeModel();
            model.setNumara((String) row[0]); // numara
            model.setToplamKonusmaSayisi(row[1] != null ? row[1].toString() : "0"); // toplam_konusma_sayisi
            model.setToplamGorusmeSuresiSaniye(row[2] != null ? row[2].toString() : "0"); // toplam_gorusme_suresi_saniye
            model.setGorustuguNumaralar((String) row[3]); // gorustugu_numaralar
            return model;
        }).toList();
    }


//    ------------------------------------------ KARSI BAZ ------------------------------------------------------------


    public List<EnCokGorusmeYapanlarModel> otherFindTopCallers(String table, Long excelFileId, String bazKaynak) {
        String sql = "WITH tip_ozet AS (" +
                "    SELECT g.diger_numara, g.numara, g.tip, COUNT(*) AS tip_gorusme_sayisi, " +
                "           SUM(CAST(REGEXP_REPLACE(g.sure, '[^0-9]', '', 'g') AS INTEGER)) AS tip_gorusme_suresi " +
                "    FROM " + table + " g " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId AND baz_kaynak = :bazKaynak " +
                "    ) a ON g.diger_numara = a.numara " +
                "    WHERE g.excel_file_id = :excelFileId AND g.baz_kaynak = :bazKaynak " +
                "    GROUP BY g.diger_numara, g.numara, g.tip " +
                ") " +
                "SELECT diger_numara, numara, SUM(tip_gorusme_sayisi) AS toplam_gorusme_sayisi, " +
                "       SUM(tip_gorusme_suresi) AS toplam_gorusme_suresi_saniye, " +
                "       STRING_AGG(tip || ': ' || tip_gorusme_sayisi, ', ') AS tip_detaylari " +
                "FROM tip_ozet " +
                "GROUP BY diger_numara, numara " +
                "ORDER BY diger_numara, toplam_gorusme_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `EnCokGorusmeYapanlarModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            EnCokGorusmeYapanlarModel model = new EnCokGorusmeYapanlarModel();
            model.setDigerNumara((String) row[0]); // numara
            model.setNumara((String) row[1]); // diger_numara
            model.setToplamGorusmeSayisi(row[2] != null ? row[2].toString() : "0"); // toplam_gorusme_sayisi
            model.setToplamGorusmeSuresiSaniye(row[3] != null ? row[3].toString() : "0"); // toplam_gorusme_suresi_saniye
            model.setTipDetaylari((String) row[4]); // tip_detaylari
            return model;
        }).toList();
    }

    public List<EnCokGorusmeYapanlarModel> otherFindDateTopCallers(String table, Long excelFileId, String bazKaynak) {
        String sql = "WITH tip_ozet AS (" +
                "    SELECT g.diger_numara, g.numara, TO_DATE(SPLIT_PART(g.tarih, ' ', 1), 'DD.MM.YYYY') AS gorusme_gunu, g.tip, " +
                "   COUNT(*) AS tip_gorusme_sayisi, SUM(CAST(REGEXP_REPLACE(g.sure, '[^0-9]', '', 'g') AS INTEGER)) AS tip_gorusme_suresi " +
                "    FROM " + table + " g " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId AND baz_kaynak = :bazKaynak " +
                "    ) a ON g.diger_numara = a.numara " +
                "    WHERE g.excel_file_id = :excelFileId AND g.baz_kaynak = :bazKaynak " +
                "    GROUP BY g.diger_numara, g.numara, TO_DATE(SPLIT_PART(g.tarih, ' ', 1), 'DD.MM.YYYY'), g.tip " +
                ") " +
                "SELECT diger_numara, numara, gorusme_gunu, SUM(tip_gorusme_sayisi) AS toplam_gorusme_sayisi, " +
                "       SUM(tip_gorusme_suresi) AS toplam_gorusme_suresi_saniye, " +
                "       STRING_AGG(tip || ': ' || tip_gorusme_sayisi, ', ') AS tip_detaylari " +
                "FROM tip_ozet " +
                "GROUP BY diger_numara, numara, gorusme_gunu " +
                "ORDER BY diger_numara, toplam_gorusme_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `EnCokGorusmeYapanlarModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            EnCokGorusmeYapanlarModel model = new EnCokGorusmeYapanlarModel();
            model.setDigerNumara((String) row[0]); // numara
            model.setNumara((String) row[1]); // diger_numara
            model.setGorusmeGunu(row[2] != null ? row[2].toString() : "0"); // toplam_gorusme_sayisi
            model.setToplamGorusmeSayisi(row[3] != null ? row[3].toString() : "0"); // toplam_gorusme_sayisi
            model.setToplamGorusmeSuresiSaniye(row[4] != null ? row[4].toString() : "0"); // toplam_gorusme_suresi_saniye
            model.setTipDetaylari((String) row[5]); // tip_detaylari
            return model;
        }).toList();
    }

    public List<OrtakTelefonGorusmeModel> otherFindCommonPhone(String table, Long excelFileId, String bazKaynak) {
        String sql = "SELECT DISTINCT " +
                "    g.numara AS ortak_numara, " +
                "    COUNT(*) AS gorusme_sayisi, " +
                "    COUNT(DISTINCT g.diger_numara) AS gorusulen_numara_sayisi, " +
                "    STRING_AGG(DISTINCT g.diger_numara, ', ') AS gorusulen_numaralar " +
                "FROM " + table + " g " +
                "WHERE g.numara IN ( " +
                "    SELECT g1.numara " +
                "    FROM " + table + " g1 " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "        AND baz_kaynak = :bazKaynak " +
                "    ) a ON g1.diger_numara = a.numara " +
                "    WHERE g1.excel_file_id = :excelFileId " +
                "    AND g1.baz_kaynak = :bazKaynak " +
                "    GROUP BY g1.numara " +
                "    HAVING COUNT(DISTINCT g1.diger_numara) > 1 " +
                ") " +
                "AND g.excel_file_id = :excelFileId " +
                "AND g.baz_kaynak = :bazKaynak " +
                "GROUP BY g.numara " +
                "ORDER BY gorusme_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `OrtakTelefonGorusmeModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            OrtakTelefonGorusmeModel model = new OrtakTelefonGorusmeModel();
            model.setOrtakNumara((String) row[0]); // ortak_numara
            model.setGorusmeSayisi(row[1] != null ? row[1].toString() : "0"); // gorusme_sayisi
            model.setGorusulenNumaraSayisi(row[2] != null ? row[2].toString() : "0"); // gorusulen_numara_sayisi
            model.setGorusulenNumaralar((String) row[3]); // gorusulen_numaralar
            return model;
        }).toList();
    }

    public List<OrtakGorusulenTcModel> otherFindCommonIdentity(String table, Long excelFileId, String bazKaynak) {
        String sql = "SELECT DISTINCT " +
                "    g.tc_kimlik_no AS ortak_tc, " +
                "    STRING_AGG(DISTINCT g.numara, ',') AS tc_kayitli_numaralar, " +
                "    COUNT(*) AS konusma_sayisi, " +
                "    COUNT(DISTINCT g.diger_numara) AS konusma_numara_sayisi, " +
                "    STRING_AGG(DISTINCT g.diger_numara, ', ') AS numaralar " +
                "FROM " + table + " g " +
                "WHERE g.tc_kimlik_no IN ( " +
                "    SELECT g1.tc_kimlik_no " +
                "    FROM " + table + " g1 " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "        AND baz_kaynak = :bazKaynak " +
                "    ) a ON g1.diger_numara = a.numara " +
                "    WHERE g1.excel_file_id = :excelFileId " +
                "    AND g1.baz_kaynak = :bazKaynak " +
                "    GROUP BY g1.tc_kimlik_no " +
                "    HAVING COUNT(DISTINCT g1.diger_numara) > 1 " +
                ") " +
                "AND g.excel_file_id = :excelFileId " +
                "AND g.baz_kaynak = :bazKaynak " +
                "GROUP BY g.tc_kimlik_no " +
                "ORDER BY konusma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `OrtakGorusulenTcModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            OrtakGorusulenTcModel model = new OrtakGorusulenTcModel();
            model.setOrtakTc((String) row[0]); // ortak_tc
            model.setTcKayitliNumaralar((String) row[1]); // tc_kayitli_numaralar
            model.setKonusmaSayisi(row[2] != null ? row[2].toString() : "0"); // konusma_sayisi
            model.setKonusmaNumaraSayisi(row[3] != null ? row[3].toString() : "0"); // konusma_numara_sayisi
            model.setNumaralar((String) row[4]); // numaralar
            return model;
        }).toList();
    }

    public List<OrtakGorusulenBazModel> otherFindCommonBaz(String table, Long excelFileId, String bazKaynak) {
        String sql = "SELECT DISTINCT " +
                "    g.baz_id AS ortak_bazlar, " +
                "    COUNT(*) AS konusma_sayisi, " +
                "    COUNT(DISTINCT g.diger_numara) AS konusma_numara_sayisi, " +
                "    STRING_AGG(DISTINCT g.diger_numara, ', ') AS numaralar " +
                "FROM " + table + " g " +
                "WHERE g.baz_id IN ( " +
                "    SELECT g1.baz_id " +
                "    FROM " + table + " g1 " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "        AND baz_kaynak = :bazKaynak " +
                "    ) a ON g1.diger_numara = a.numara " +
                "    WHERE g1.excel_file_id = :excelFileId " +
                "    AND g1.baz_kaynak = :bazKaynak " +
                "    GROUP BY g1.baz_id " +
                "    HAVING COUNT(DISTINCT g1.diger_numara) > 1 " +
                ") " +
                "AND g.excel_file_id = :excelFileId " +
                "AND g.baz_kaynak = :bazKaynak " +
                "GROUP BY g.baz_id " +
                "ORDER BY konusma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `OrtakGorusulenBazModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            OrtakGorusulenBazModel model = new OrtakGorusulenBazModel();
            model.setOrtakBazlar((String) row[0]); // ortak_bazlar
            model.setKonusmaSayisi(row[1] != null ? row[1].toString() : "0"); // konusma_sayisi
            model.setKonusmaNumaraSayisi(row[2] != null ? row[2].toString() : "0"); // konusma_numara_sayisi
            model.setNumaralar((String) row[3]); // numaralar
            return model;
        }).toList();
    }

    public List<OrtakGorusulenImeiModel> otherFindCommonImei(String table, Long excelFileId, String bazKaynak) {
        String sql = "SELECT DISTINCT " +
                "    g.imei AS ortak_imei, " +
                "    COUNT(*) AS konusma_sayisi, " +
                "    COUNT(DISTINCT g.diger_numara) AS konusma_numara_sayisi, " +
                "    STRING_AGG(DISTINCT g.diger_numara, ', ') AS numaralar " +
                "FROM " + table + " g " +
                "WHERE g.imei IN ( " +
                "    SELECT g1.imei " +
                "    FROM " + table + " g1 " +
                "    JOIN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "        AND baz_kaynak = :bazKaynak " +
                "    ) a ON g1.diger_numara = a.numara " +
                "    WHERE g1.excel_file_id = :excelFileId " +
                "    AND g1.baz_kaynak = :bazKaynak " +
                "    GROUP BY g1.imei " +
                "    HAVING COUNT(DISTINCT g1.diger_numara) > 1 " +
                ") " +
                "AND g.excel_file_id = :excelFileId " +
                "AND g.baz_kaynak = :bazKaynak " +
                "GROUP BY g.imei " +
                "ORDER BY konusma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `OrtakGorusulenImeiModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            OrtakGorusulenImeiModel model = new OrtakGorusulenImeiModel();
            model.setOrtak_imei((String) row[0]); // ortak_imei
            model.setKonusmaSayisi(row[1] != null ? row[1].toString() : "0"); // konusma_sayisi
            model.setKonusmaNumaraSayisi(row[2] != null ? row[2].toString() : "0"); // konusma_numara_sayisi
            model.setNumaralar((String) row[3]); // numaralar
            return model;
        }).toList();
    }

    public List<NumaralarArasindaGorusmeModel> otherFindCommonSubsPhone(String table, Long excelFileId, String bazKaynak) {
        String sql = "WITH diger_numaralar AS ( " +
                "    SELECT diger_numara AS numara, " +
                "           numara AS diger_numara, " +
                "           COUNT(*) AS konusma_sayisi, " +
                "           SUM(CAST(REGEXP_REPLACE(sure, '[^0-9]', '', 'g') AS INTEGER)) AS gorusme_suresi " +
                "    FROM " + table + " g " +
                "    WHERE g.numara IN ( " +
                "        SELECT DISTINCT numara " +
                "        FROM baz.abonebilgileri " +
                "        WHERE excel_file_id = :excelFileId " +
                "          AND baz_kaynak = :bazKaynak " +
                "    ) " +
                "    AND excel_file_id = :excelFileId " +
                "    AND baz_kaynak = :bazKaynak " +
                "    GROUP BY diger_numara, numara  " +
                ") " +
                "SELECT d.numara, " +
                "       SUM(konusma_sayisi) AS toplam_konusma_sayisi, " +
                "       SUM(gorusme_suresi) AS toplam_gorusme_suresi_saniye, " +
                "       STRING_AGG(DISTINCT diger_numara || ' (' || d.konusma_sayisi || ')', ', ') AS gorustugu_numaralar " +
                "FROM diger_numaralar d " +
                "WHERE d.numara IN ( " +
                "    SELECT DISTINCT numara " +
                "    FROM baz.abonebilgileri " +
                "    WHERE excel_file_id = :excelFileId " +
                "      AND baz_kaynak = :bazKaynak " +
                ") " +
                "GROUP BY d.numara " +
                "ORDER BY toplam_konusma_sayisi DESC";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Ham sonuçları liste olarak al
        List<Object[]> rawResults = query.getResultList();

        // Sonuçları `NumaralarArasindaGorusmeModel` listesine dönüştür
        return rawResults.stream().map(row -> {
            NumaralarArasindaGorusmeModel model = new NumaralarArasindaGorusmeModel();
            model.setNumara((String) row[0]); // numara
            model.setToplamKonusmaSayisi(row[1] != null ? row[1].toString() : "0"); // toplam_konusma_sayisi
            model.setToplamGorusmeSuresiSaniye(row[2] != null ? row[2].toString() : "0"); // toplam_gorusme_suresi_saniye
            model.setGorustuguNumaralar((String) row[3]); // gorustugu_numaralar
            return model;
        }).toList();
    }

}
