package com.example.dynamicApi.utils;

import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.lang.reflect.Field;
import java.util.*;

public class FilterUtils {

    // ✅ Updated to accept entity class and support flexible filter operations
    public static Specification<Object> buildSpecification(Map<String, Object> payload, Class<?> entityClass) {
        Map<String, Object> filters = (Map<String, Object>) payload.getOrDefault("filter", new HashMap<>());

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filters != null) {
                for (Map.Entry<String, Object> entry : filters.entrySet()) {
                    String field = entry.getKey();
                    Object value = entry.getValue();

                    if (value instanceof Map<?, ?> valueMap) {
                        for (Map.Entry<?, ?> cond : valueMap.entrySet()) {
                            String operator = cond.getKey().toString();
                            Object val = cond.getValue();

                            switch (operator) {
                                case "eq" -> predicates.add(cb.equal(root.get(field), val));
                                case "ne" -> predicates.add(cb.notEqual(root.get(field), val));
                                case "gt" -> predicates.add(cb.greaterThan(root.get(field), (Comparable) val));
                                case "lt" -> predicates.add(cb.lessThan(root.get(field), (Comparable) val));
                                case "ge" -> predicates.add(cb.greaterThanOrEqualTo(root.get(field), (Comparable) val));
                                case "le" -> predicates.add(cb.lessThanOrEqualTo(root.get(field), (Comparable) val));
                                case "like" -> predicates.add(cb.like(cb.lower(root.get(field)), "%" + val.toString().toLowerCase() + "%"));
                                default -> predicates.add(cb.equal(root.get(field), val));
                            }
                        }
                    } else {
                        predicates.add(cb.equal(root.get(field), value));
                    }
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Sort getSort(Map<String, Object> payload) {
        List<Map<String, String>> sortList = (List<Map<String, String>>) payload.getOrDefault("sort", new ArrayList<>());
        List<Sort.Order> orders = new ArrayList<>();

        for (Map<String, String> sortField : sortList) {
            String field = sortField.getOrDefault("field", "");
            String dir = sortField.getOrDefault("dir", "asc");
            orders.add(new Sort.Order(dir.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC, field));
        }

        return orders.isEmpty() ? Sort.unsorted() : Sort.by(orders);
    }

    public static int getOffset(Map<String, Object> payload) {
        Map<String, Object> paginate = (Map<String, Object>) payload.get("paginate");
        if (paginate != null && paginate.containsKey("offset")) {
            return Integer.parseInt(paginate.get("offset").toString());
        }
        return 0;
    }

    public static int getLimit(Map<String, Object> payload) {
        Map<String, Object> paginate = (Map<String, Object>) payload.get("paginate");
        if (paginate != null && paginate.containsKey("pageNumber")) {
            return Integer.parseInt(paginate.get("pageNumber").toString());
        }
        return 20;
    }

    public static Object convertToEntity(Map<String, Object> payload, Class<?> clazz) {
        try {
            Object instance = clazz.getDeclaredConstructor().newInstance();
            for (Map.Entry<String, Object> entry : payload.entrySet()) {
                String fieldName = entry.getKey();
                Object value = entry.getValue();

                try {
                    Field field = clazz.getDeclaredField(fieldName);
                    field.setAccessible(true);
                    field.set(instance, value);
                } catch (NoSuchFieldException e) {
                    // ignore
                }
            }
            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert payload to " + clazz.getSimpleName(), e);
        }
    }
}
