package org.example.searchparam;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface SearchParam {
    String key() default "";
    SearchParamType type() default SearchParamType.EQUALS;
    
    enum SearchParamType {
        EQUALS,
        NOT_EQUALS,
        LIKE,
        STARTS_WITH,
        ENDS_WITH,
        GREATER_THAN,
        LESS_THAN,
        GREATER_THAN_OR_EQUAL,
        LESS_THAN_OR_EQUAL,
        IN, NOT_IN
    }
}