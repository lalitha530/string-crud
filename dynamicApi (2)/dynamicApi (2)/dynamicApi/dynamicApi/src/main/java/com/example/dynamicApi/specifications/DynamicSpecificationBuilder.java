package com.example.dynamicApi.specifications;

import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.*;

public class DynamicSpecificationBuilder<T> {

    public Specification<T> build(Map<String, String> filters) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            for (Map.Entry<String, String> entry : filters.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();

                if (value.startsWith("><")) {
                    String[] parts = value.substring(2).split(",");
                    predicates.add(cb.greaterThan(root.get(key), parts[0]));
                    predicates.add(cb.lessThan(root.get(key), parts[1]));
                } else if (value.startsWith("<")) {
                    String[] parts = value.substring(1).split(",");
                    predicates.add(cb.between(root.get(key), parts[0], parts[1]));
                } else if (value.startsWith("!=")) {
                    predicates.add(cb.notEqual(root.get(key), value.substring(2)));
                } else if (value.startsWith("=")) {
                    predicates.add(cb.equal(root.get(key), value.substring(1)));
                } else if (value.startsWith("~")) {
                    predicates.add(cb.like(root.get(key), "%" + value.substring(1) + "%"));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
