package org.example.searchparam;

public record SearchCriteria(
        String key,
        Object value,
        SearchParam.SearchParamType operation) {
}