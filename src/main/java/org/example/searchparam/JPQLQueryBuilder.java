package org.example.searchparam;

import java.lang.reflect.Field;
import java.util.*;

public final class JPQLQueryBuilder {

    private static final String ENTITY_ALIAS = "e";
    private static final String PARAM_PREFIX = "p_";

    private JPQLQueryBuilder() {
    }

    /**
     * Builds a JPQL query without pagination.
     */
    public static QueryData buildQuery(Class<?> entityClass, Object searchObject) {
        return buildQuery(entityClass, searchObject, null);
    }

    /**
     * Builds a JPQL query with optional pagination.
     */
    public static QueryData buildQuery(Class<?> entityClass, Object searchObject, Pagination pagination) {
        Objects.requireNonNull(entityClass, "entityClass must not be null");
        Objects.requireNonNull(searchObject, "searchObject must not be null");

        StringBuilder jpql = new StringBuilder();
        jpql.append("FROM ").append(entityClass.getSimpleName())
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

        return new QueryData(jpql.toString(), parameters, pagination);
    }

    /**
     * Resolves the key name for the query
     * - Uses annotation.key() if provided
     * - Falls back to field name if annotation.key() is empty
     */
    private static String resolveKey(SearchParam annotation, Field field) {
        String key = hasText(annotation.key()) ? annotation.key() : field.getName();
        if (IdEntity.class.isAssignableFrom(field.getType())) {
            key += ".id";
        }
        return key;
    }

    /**
     * Generates a unique parameter name.
     */
    private static String resolveParamName(Field field) {
        return PARAM_PREFIX + field.getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT) + "_" + field.getName().toLowerCase(Locale.ROOT);
    }

    /**
     * Converts the search value based on the operation.
     */
    private static Object resolveValue(SearchParam annotation, Object value) {
        SearchParam.SearchParamType type = annotation.type();

        if (value instanceof IdEntity<?> idEntity) {
            return idEntity.getId();
        }

        if (value instanceof Enum<?>) {
            return value;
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
    private static String buildCondition(String key, String paramName, SearchParam.SearchParamType type) {
        String fieldPath = ENTITY_ALIAS + "." + key;

        return switch (type) {
            case EQUALS -> fieldPath + " = :" + paramName;
            case NOT_EQUALS -> fieldPath + " != :" + paramName;
            case LIKE, STARTS_WITH, ENDS_WITH -> "LOWER(" + fieldPath + ") LIKE LOWER(:" + paramName + ")";
            case GREATER_THAN -> fieldPath + " > :" + paramName;
            case LESS_THAN -> fieldPath + " < :" + paramName;
            case GREATER_THAN_OR_EQUAL -> fieldPath + " >= :" + paramName;
            case LESS_THAN_OR_EQUAL -> fieldPath + " <= :" + paramName;
            case IN -> fieldPath + " IN (:" + paramName + ")";
            case NOT_IN -> fieldPath + " NOT IN (:" + paramName + ")";
        };
    }

    /**
     * Extracts fields annotated with @SearchParam
     */
    private static List<Field> getAnnotatedFields(Class<?> clazz) {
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
    private static Object getFieldValue(Field field, Object target) {
        try {
            field.setAccessible(true);
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Failed to access field: " + field.getName(), e);
        }
    }

    /**
     * Checks if a value should be included in the query
     * - Not null
     * - Not empty string (trimmed)
     * - For collections: not empty
     */
    private static boolean isValuePresent(Object value) {
        return switch (value) {
            case null -> false;
            case String str -> hasText(str);
            case Collection<?> collection -> !collection.isEmpty();
            case Map<?, ?> map -> !map.isEmpty();
            case Object[] array -> array.length > 0;
            default -> true;
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    /**
     * record to hold query data
     */
    public record QueryData(String jpql, Map<String, Object> parameters, Pagination pagination) {
        public QueryData {
            parameters = Collections.unmodifiableMap(new LinkedHashMap<>(parameters));
        }

        public boolean isPaged() {
            return pagination != null;
        }

        public int offset() {
            return pagination == null ? 0 : pagination.offset();
        }

        public int limit() {
            return pagination == null ? 0 : pagination.size();
        }
    }
}