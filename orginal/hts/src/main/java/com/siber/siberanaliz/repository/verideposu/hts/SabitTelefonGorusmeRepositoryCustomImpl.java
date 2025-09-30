package com.siber.siberanaliz.repository.verideposu.hts;

import com.siber.siberanaliz.model.verideposu.hts.SabitTelefonGorusmeModel;
import com.siber.siberanaliz.util.StringUtils;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository("SabitTelefonGorusmeRepositoryCustomImplTablo")
public class SabitTelefonGorusmeRepositoryCustomImpl implements SabitTelefonGorusmeRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<SabitTelefonGorusmeModel> findAllByColumnFilters(String column, String filters, Long excelFileId, String bazKaynak, Pageable pageable) {
        String snakeCaseColumn = StringUtils.camelToSnake(column);

        // Dinamik ORDER BY kısmını oluştur
        String orderByClause = pageable.getSort().stream()
                .map(order -> StringUtils.camelToSnake(order.getProperty()) + " " + order.getDirection().name())
                .reduce((order1, order2) -> order1 + ", " + order2)
                .orElse("id ASC");

        // Ana SQL sorgusunu oluştur
        String sql = "SELECT * FROM baz.sabittelefongorusme " +
                     "WHERE " + snakeCaseColumn + " LIKE :filters " +
                     "AND (:excelFileId IS NULL OR excel_file_id = :excelFileId) " +
                     "AND (:bazKaynak IS NULL OR baz_kaynak = :bazKaynak) " +
                     "ORDER BY " + orderByClause;

        Query query = entityManager.createNativeQuery(sql, SabitTelefonGorusmeModel.class);
        query.setParameter("filters", "%" + filters + "%");
        query.setParameter("excelFileId", excelFileId);
        query.setParameter("bazKaynak", bazKaynak);

        // Toplam kayıt sayısını almak için COUNT sorgusu
        String countSql = "SELECT COUNT(*) FROM baz.sabittelefongorusme " +
                          "WHERE " + snakeCaseColumn + " LIKE :filters " +
                          "AND (:excelFileId IS NULL OR excel_file_id = :excelFileId) " +
                          "AND (:bazKaynak IS NULL OR baz_kaynak = :bazKaynak)";

        Query countQuery = entityManager.createNativeQuery(countSql);
        countQuery.setParameter("filters", "%" + filters + "%");
        countQuery.setParameter("excelFileId", excelFileId);
        countQuery.setParameter("bazKaynak", bazKaynak);

        // Pagination ve toplam sonuç sayısı
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());
        long total = ((Number) countQuery.getSingleResult()).longValue();

        @SuppressWarnings("unchecked")
        List<SabitTelefonGorusmeModel> results = query.getResultList();

        return new PageImpl<>(results, pageable, total);
    }

}
