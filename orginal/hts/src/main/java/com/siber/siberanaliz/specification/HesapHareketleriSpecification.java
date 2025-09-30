package com.siber.siberanaliz.specification;

import com.siber.siberanaliz.model.iban.HesapHareketleriModel;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.util.Map;

public class HesapHareketleriSpecification {

    public static Specification<HesapHareketleriModel> filterByParams(
            String sicil,
            String tableName,
            String globalSearch,
            Map<String, String> columnFilters) {
        return (Root<HesapHareketleriModel> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            Predicate predicate = cb.conjunction();

            // Zorunlu filtreler: sicil ve tableName
            predicate = cb.and(predicate, cb.equal(root.get("sicil"), sicil));
            predicate = cb.and(predicate, cb.equal(root.get("tableName"), tableName));

            // Global arama: Yalnızca entity'de tanımlı ve String tipinde olan alanlarda arama yapılacak.
            if (globalSearch != null && !globalSearch.isEmpty()) {
                String likeFilter = "%" + globalSearch.toLowerCase() + "%";
                Predicate globalPredicate = cb.disjunction();
                // Entity'nizde yer alan ve global arama kapsamında kullanılacak String alanlar:
                String[] searchFields = {
                        "sorgulananKisiTcknVkn",
                        "sorgulananKisi",
                        "karsiTarafTcknVkn",
                        "karsiTaraf",
                        "isleminYonu",
                        "islemTarihi",
                        "islemTutariTl",
                        "sorgulananKisiIban",
                        "sorgulananKisiHesapNo",
                        "karsiTarafIban",
                        "karsiTarafHesapNo"
                };
                for (String field : searchFields) {
                    globalPredicate = cb.or(globalPredicate, cb.like(cb.lower(root.get(field)), likeFilter));
                }
                predicate = cb.and(predicate, globalPredicate);
            }

            // Kolon filtreleri
            if (columnFilters != null) {
                for (Map.Entry<String, String> entry : columnFilters.entrySet()) {
                    String key = entry.getKey();
                    String value = entry.getValue();
                    if (value != null && !value.isEmpty()) {
                        try {
                            root.get(key); // Varlığını kontrol ediyoruz
                            predicate = cb.and(predicate, cb.like(cb.lower(root.get(key)), "%" + value.toLowerCase() + "%"));
                        } catch (IllegalArgumentException e) {
                            // Entity'de bu alan yoksa, filtre atlanır.
                        }
                    }
                }
            }
            return predicate;
        };
    }
}
