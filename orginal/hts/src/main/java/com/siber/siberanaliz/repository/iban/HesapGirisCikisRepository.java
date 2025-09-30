package com.siber.siberanaliz.repository.iban;

import com.siber.siberanaliz.model.iban.dto.GenisHesapGirisCikisDTO;
import com.siber.siberanaliz.model.iban.dto.HesapGirisCikisDTO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@Repository
@Transactional(readOnly = true)
public class HesapGirisCikisRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private static final String BASE_SELECT = ""
            + "SELECT\n"
            + "  g.sicil,\n"
            + "  g.workspace_name,\n"
            + "  g.sorgulanan_kisi_tckn_vkn,\n"
            + "  g.sorgulanan_kisi,\n"
            + "  COALESCE(NULLIF(NULLIF(NULLIF(g.karsi_taraf_tckn_vkn, ''), '0')::TEXT, '0'), g.karsi_taraf) AS karsiTarafTcknVkn,\n"
            + "  g.karsi_taraf,\n"
            + "  g.islemin_yonu,\n"
            + "  (\n"
            + "    CASE\n"
            + "      -- YYYY-MM-DD HH:MI:SS(.MS)\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')\n"
            + "      -- YYYY.MM.DD HH:MI:SS(.MS)\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')\n"
            + "      -- DD.MM.YYYY HH:MI:SS(.MS)\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')\n"
            + "      -- DD/MM/YYYY HH:MI:SS(.MS)\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')\n"
            + "      -- Virgülle ayrılmış DD,MM,YYYY[ HH:MI:SS]\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'\n"
            + "        THEN TO_TIMESTAMP(translate(g.islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')\n"
            + "      -- Kompakt YYYYMMDD\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{8}$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYYMMDD')\n"
            + "      -- EN SON: Excel seri numarası\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'\n"
            + "        THEN DATE '1899-12-30' + g.islem_tarihi::NUMERIC * INTERVAL '1 day'\n"
            + "      ELSE NULL  -- yanlış formatlar için NULL\n"
            + "    END\n"
            + "  )::timestamp AS parsed_ts,\n"
            + "  CASE\n"
            + "    WHEN trim(g.islem_tutari_tl) ~ '^[0-9]+(\\.[0-9]+)?$' THEN trim(g.islem_tutari_tl)::NUMERIC\n"
            + "    ELSE 0\n"
            + "  END AS tutar\n"
            + "FROM baz.hesap_hareketleri g\n"
            + "WHERE g.workspace_name = :workspaceName\n"
            + "  AND g.sicil = :sicil\n"
            + "  AND g.islemin_yonu = :isleminYonu\n"
            + "  AND g.islem_tarihi NOT IN ('', ' ')\n";


    public List<HesapGirisCikisDTO> getAccountSummary(String workspaceName,
                                                      String sicil,
                                                      String isleminYonu,
                                                      int page, int size) {
        String sql = ""
                + "SELECT sicil, workspace_name, sorgulanan_kisi_tckn_vkn, sorgulanan_kisi, karsiTarafTcknVkn, karsi_taraf, islemin_yonu,\n"
                + "       MIN(parsed_ts) AS ilkIslemTarihi,\n"
                + "       MAX(parsed_ts) AS sonIslemTarihi,\n"
                + "       COUNT(*)       AS toplamTransferSayisi,\n"
                + "       SUM(tutar)     AS toplamTransferTutari\n"
                + "FROM (\n" + BASE_SELECT + ") sub\n"
                + "GROUP BY sicil, workspace_name, sorgulanan_kisi_tckn_vkn, sorgulanan_kisi,  karsiTarafTcknVkn, karsi_taraf, islemin_yonu\n"
                + "ORDER BY sorgulanan_kisi_tckn_vkn, toplamTransferTutari DESC\n"
                + "LIMIT :size OFFSET :offset";

        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager
                .createNativeQuery(sql)
                .setParameter("workspaceName", workspaceName)
                .setParameter("sicil", sicil)
                .setParameter("isleminYonu", isleminYonu)
                .setParameter("size", size)
                .setParameter("offset", page * size)
                .getResultList();

        return rows.stream().map(r -> {
            HesapGirisCikisDTO dto = new HesapGirisCikisDTO();
            dto.setSicil((String) r[0]);
            dto.setWorkspaceName((String) r[1]);
            dto.setSorgulananKisiTcknVkn((String) r[2]);
            dto.setSorgulananKisi((String) r[3]);
            dto.setKarsiTarafTcknVkn((String) r[4]);
            dto.setKarsiTaraf((String) r[5]);
            dto.setIsleminYonu((String) r[6]);

            // parsed_ts artık kesin java.sql.Timestamp
            Object o5 = r[7];
            LocalDateTime ilk;
            if (o5 instanceof Timestamp) {
                ilk = ((Timestamp) o5).toLocalDateTime();
            } else if (o5 instanceof Instant) {
                ilk = LocalDateTime.ofInstant((Instant) o5, ZoneId.systemDefault());
            } else {
                ilk = null;
            }
            dto.setIlkIslemTarihi(ilk);

            Object o6 = r[8];
            LocalDateTime son;
            if (o6 instanceof Timestamp) {
                son = ((Timestamp) o6).toLocalDateTime();
            } else if (o6 instanceof Instant) {
                son = LocalDateTime.ofInstant((Instant) o6, ZoneId.systemDefault());
            } else {
                son = null;
            }
            dto.setSonIslemTarihi(son);

            dto.setToplamTransferSayisi(((Number) r[9]).intValue());
            dto.setToplamTransferTutari(((Number) r[10]).doubleValue());

            return dto;
        }).collect(Collectors.toList());
    }


    public long getAccountSummaryCount(String workspaceName, String sicil, String isleminYonu) {
        String countSql = "SELECT COUNT(*) FROM (" +
                "SELECT 1 " +
                "FROM baz.hesap_hareketleri g " +
                "WHERE g.workspace_name = :workspaceName " +
                "AND g.sicil = :sicil " +
                "AND g.islemin_yonu = :isleminYonu " +
                "AND g.islem_tarihi IS NOT NULL " +
                "AND g.islem_tarihi NOT IN ('', ' ') " +
                "GROUP BY g.sorgulanan_kisi_tckn_vkn, " +
                "COALESCE(NULLIF(NULLIF(NULLIF(g.karsi_taraf_tckn_vkn, ''), '0')::TEXT, '0'), g.karsi_taraf), " +
                "g.islemin_yonu, g.sicil, g.workspace_name" +
                ") AS grouped";
        return ((Number) entityManager.createNativeQuery(countSql)
                .setParameter("workspaceName", workspaceName)
                .setParameter("sicil", sicil)
                .setParameter("isleminYonu", isleminYonu)
                .getSingleResult()).longValue();

    }


    // HENİŞ HESAP ÖZETİ


    private static final String LARGE_BASE_SELECT = ""
            + "SELECT\n"
            + "  g.sicil,\n"
            + "  g.workspace_name,\n"
            + "  g.sorgulanan_kisi_tckn_vkn,\n"
            + "  g.sorgulanan_kisi_iban,\n"
            + "  COALESCE(NULLIF(NULLIF(NULLIF(g.karsi_taraf_tckn_vkn, ''), '0')::TEXT, '0'), g.karsi_taraf) AS karsiTarafTcknVkn,\n"
            + "  g.karsi_taraf_iban,\n"
            + "  g.islemin_yonu,\n"
            + "  (\n"
            + "    CASE\n"
            + "      -- YYYY-MM-DD HH:MI:SS(.MS)\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY-MM-DD HH24:MI:SS.MS')\n"
            + "      -- YYYY.MM.DD HH:MI:SS(.MS)\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{4}\\.[0-9]{2}\\.[0-9]{2}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYY.MM.DD HH24:MI:SS.MS')\n"
            + "      -- DD.MM.YYYY HH:MI:SS(.MS)\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'DD.MM.YYYY HH24:MI:SS.MS')\n"
            + "      -- DD/MM/YYYY HH:MI:SS(.MS)\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{2}/[0-9]{2}/[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,3})?)?$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'DD/MM/YYYY HH24:MI:SS.MS')\n"
            + "      -- Virgülle ayrılmış DD,MM,YYYY[ HH:MI:SS]\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{2},[0-9]{2},[0-9]{4}( [0-9]{2}:[0-9]{2}:[0-9]{2})?$'\n"
            + "        THEN TO_TIMESTAMP(translate(g.islem_tarihi, ',', '.'), 'DD.MM.YYYY HH24:MI:SS')\n"
            + "      -- Kompakt YYYYMMDD\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]{8}$'\n"
            + "        THEN TO_TIMESTAMP(g.islem_tarihi, 'YYYYMMDD')\n"
            + "      -- EN SON: Excel seri numarası\n"
            + "      WHEN g.islem_tarihi ~ '^[0-9]+(\\.[0-9]+)?$'\n"
            + "        THEN DATE '1899-12-30' + g.islem_tarihi::NUMERIC * INTERVAL '1 day'\n"
            + "      ELSE NULL  -- yanlış formatlar için NULL\n"
            + "    END\n"
            + "  )::timestamp AS parsed_ts,\n"
            + "  CASE\n"
            + "    WHEN trim(g.islem_tutari_tl) ~ '^[0-9]+(\\.[0-9]+)?$' THEN trim(g.islem_tutari_tl)::NUMERIC\n"
            + "    ELSE 0\n"
            + "  END AS tutar\n"
            + "FROM baz.hesap_hareketleri g\n"
            + "WHERE g.workspace_name = :workspaceName\n"
            + "  AND g.sicil = :sicil\n"
            + "  AND g.islemin_yonu = :isleminYonu\n"
            + "  AND g.islem_tarihi IS NOT NULL\n"
            + "  AND g.islem_tarihi NOT IN ('', ' ')\n";


    public List<GenisHesapGirisCikisDTO> getLargeAccountSummary(String workspaceName,
                                                                String sicil,
                                                                String isleminYonu,
                                                                int page, int size) {
        String sql = ""
                + "SELECT sicil, workspace_name, sorgulanan_kisi_tckn_vkn, sorgulanan_kisi_iban, karsiTarafTcknVkn, karsi_taraf_iban, islemin_yonu,\n"
                + "       MIN(parsed_ts) AS ilkIslemTarihi,\n"
                + "       MAX(parsed_ts) AS sonIslemTarihi,\n"
                + "       COUNT(*)       AS toplamTransferSayisi,\n"
                + "       SUM(tutar)     AS toplamTransferTutari\n"
                + "FROM (\n" + LARGE_BASE_SELECT + ") sub\n"
                + "GROUP BY sicil, workspace_name, sorgulanan_kisi_tckn_vkn, sorgulanan_kisi_iban, karsiTarafTcknVkn, karsi_taraf_iban, islemin_yonu\n"
                + "ORDER BY toplamTransferTutari DESC\n"
                + "LIMIT :size OFFSET :offset";

        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager
                .createNativeQuery(sql)
                .setParameter("workspaceName", workspaceName)
                .setParameter("sicil", sicil)
                .setParameter("isleminYonu", isleminYonu)
                .setParameter("size", size)
                .setParameter("offset", page * size)
                .getResultList();

        return rows.stream().map(r -> {
            GenisHesapGirisCikisDTO dto = new GenisHesapGirisCikisDTO();
            dto.setSicil((String) r[0]);
            dto.setWorkspaceName((String) r[1]);
            dto.setSorgulananKisiTcknVkn((String) r[2]);
            dto.setSorgulananKisiIban((String) r[3]);
            dto.setKarsiTarafTcknVkn((String) r[4]);
            dto.setKarsiTarafIban((String) r[5]);
            dto.setIsleminYonu((String) r[6]);

            // parsed_ts artık kesin java.sql.Timestamp
            Object o5 = r[7];
            LocalDateTime ilk;
            if (o5 instanceof Timestamp) {
                ilk = ((Timestamp) o5).toLocalDateTime();
            } else if (o5 instanceof Instant) {
                ilk = LocalDateTime.ofInstant((Instant) o5, ZoneId.systemDefault());
            } else {
                ilk = null;
            }
            dto.setIlkIslemTarihi(ilk);

            Object o6 = r[8];
            LocalDateTime son;
            if (o6 instanceof Timestamp) {
                son = ((Timestamp) o6).toLocalDateTime();
            } else if (o6 instanceof Instant) {
                son = LocalDateTime.ofInstant((Instant) o6, ZoneId.systemDefault());
            } else {
                son = null;
            }
            dto.setSonIslemTarihi(son);

            dto.setToplamTransferSayisi(((Number) r[9]).intValue());
            dto.setToplamTransferTutari(((Number) r[10]).doubleValue());

            return dto;
        }).collect(Collectors.toList());
    }


    public long getLargeAccountSummaryCount(String workspaceName, String sicil, String isleminYonu) {
        String countSql = "SELECT COUNT(*) FROM (" +
                "SELECT 1 " +
                "FROM baz.hesap_hareketleri g " +
                "WHERE g.workspace_name = :workspaceName " +
                "AND g.sicil = :sicil " +
                "AND g.islemin_yonu = :isleminYonu " +
                "AND g.islem_tarihi IS NOT NULL " +
                "AND g.islem_tarihi NOT IN ('', ' ') " +
                "GROUP BY g.sorgulanan_kisi_tckn_vkn, " +
                "g.sorgulanan_kisi_iban, " +
                "COALESCE(NULLIF(NULLIF(NULLIF(g.karsi_taraf_tckn_vkn, ''), '0')::TEXT, '0'), g.karsi_taraf), " +
                "g.karsi_taraf_iban, " +
                "g.islemin_yonu, g.sicil, g.workspace_name" +
                ") AS grouped";
        return ((Number) entityManager.createNativeQuery(countSql)
                .setParameter("workspaceName", workspaceName)
                .setParameter("sicil", sicil)
                .setParameter("isleminYonu", isleminYonu)
                .getSingleResult()).longValue();

    }



}
