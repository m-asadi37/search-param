package org.example.searchparam;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.example.searchparam.test.IdEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.Field;
import java.util.*;

@Component
public class JPQLQueryBuilder {

    private static final String ENTITY_ALIAS = "e";
    private static final String PARAM_PREFIX = "p_";

    /**
     * Builds and prepares a JPQL query with parameters from the search object
     */
    public Query buildQuery(EntityManager entityManager, Class<?> entityClass, Object searchObject) {
        QueryData queryData = buildQueryData(entityClass, searchObject);
        Query query = entityManager.createQuery(queryData.jpql());

        // Set all parameters
        queryData.parameters().forEach(query::setParameter);

        return query;
    }

    /**
     * Builds complete query data (JPQL + parameters)
     */
    private QueryData buildQueryData(Class<?> entityClass, Object searchObject) {
        StringBuilder jpql = new StringBuilder();
        jpql.append(" FROM ").append(entityClass.getSimpleName())
                .append(" ").append(ENTITY_ALIAS)
                .append(" WHERE 1=1");

        Map<String, Object> parameters = new LinkedHashMap<>();
        List<Field> searchFields = getAnnotatedFields(searchObject.getClass());

        for (Field field : searchFields) {
            Object value = getFieldValue(field, searchObject);
            if (isValuePresent(value)) {
                SearchParam annotation = field.getAnnotation(SearchParam.class);
                String key = resolveKey(annotation, field);
                String paramName = resolveParamName(field);
                Object resolvedValue = resolveValue(annotation, value);

                String condition = buildCondition(key, paramName, annotation.type());
                jpql.append(" AND ").append(condition);
                parameters.put(paramName, resolvedValue);
            }
        }

        return new QueryData(jpql.toString(), parameters);
    }

    /**
     * Resolves the key name for the query
     * - Uses annotation.key() if provided
     * - Falls back to field name if annotation.key() is empty
     */
    private String resolveKey(SearchParam annotation, Field field) {
        String base = StringUtils.hasText(annotation.key()) ? annotation.key() : field.getName();
        if (IdEntity.class.isAssignableFrom(field.getType())) {
            base += ".id";
        }
        return base;
    }

    /**
     * Resolves the parameter name for the query
     * - Uses the resolved key with a prefix to avoid conflicts
     */
    private String resolveParamName(Field field) {
        return PARAM_PREFIX + field.getDeclaringClass().getSimpleName().toLowerCase() + "_" + field.getName().toLowerCase();
    }

    /**
     * Resolves the value based on the operation type
     * - For LIKE operations: adds wildcards (%)
     * - For STARTS_WITH: adds suffix wildcard
     * - For ENDS_WITH: adds prefix wildcard
     * - For others: returns as-is
     */
    private Object resolveValue(SearchParam annotation, Object value) {
        SearchParam.SearchParamType type = annotation.type();

        if (value instanceof IdEntity<?> idEntity) {
            return idEntity.getId();
        }

        if (value instanceof Enum<?> e) {
            return e;
        }

        return switch (type) {
            case LIKE -> "%" + value + "%";
            case STARTS_WITH -> value + "%";
            case ENDS_WITH -> "%" + value;
            default -> value;
        };
    }

    /**
     * Builds the JPQL condition for a single field
     */
    private String buildCondition(String key, String paramName, SearchParam.SearchParamType type) {
        String fieldPath = ENTITY_ALIAS + "." + key;

        return switch (type) {
            case EQUALS -> fieldPath + " = :" + paramName;
            case NOT_EQUALS -> fieldPath + " != :" + paramName;
            case LIKE, STARTS_WITH, ENDS_WITH -> "LOWER(" + fieldPath + ") LIKE LOWER(:" + paramName + ")";
            case GREATER_THAN -> fieldPath + " > :" + paramName;
            case LESS_THAN -> fieldPath + " < :" + paramName;
            case GREATER_THAN_OR_EQUAL -> fieldPath + " >= :" + paramName;
            case LESS_THAN_OR_EQUAL -> fieldPath + " <= :" + paramName;
            case IN -> fieldPath + " in (:" + paramName + ")";
            case NOT_IN -> fieldPath + " not in (:" + paramName + ")";
        };
    }

    /**
     * Extracts fields annotated with @SearchParam
     */
    private List<Field> getAnnotatedFields(Class<?> clazz) {
        List<Field> annotatedFields = new ArrayList<>();

        // Process current class and all superclasses
        Class<?> currentClass = clazz;
        while (currentClass != null && currentClass != Object.class) {
            for (Field field : currentClass.getDeclaredFields()) {
                if (field.isAnnotationPresent(SearchParam.class)) {
                    annotatedFields.add(field);
                }
            }
            currentClass = currentClass.getSuperclass();
        }

        return annotatedFields;
    }

    /**
     * Safely gets field value, handling accessibility
     */
    private Object getFieldValue(Field field, Object target) {
        try {
            field.setAccessible(true);
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Failed to access field: " + field.getName(), e);
        }
    }

    /**
     * Checks if a value should be included in the query
     * - Not null
     * - Not empty string (trimmed)
     * - For collections: not empty
     */
    private boolean isValuePresent(Object value) {
        return switch (value) {
            case null -> false;
            case String str -> StringUtils.hasText(str);
            case Collection<?> collection -> !collection.isEmpty();
            case Map<?, ?> map -> !map.isEmpty();
            case Object[] array -> array.length > 0;
            default -> true;
        };
    }

    /**
     * Inner class to hold query data
     */
    private record QueryData(String jpql, Map<String, Object> parameters) {
    }
}