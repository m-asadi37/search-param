package org.example.searchparam.test;

import jakarta.persistence.*;
import lombok.*;
import org.example.searchparam.IdEntity;
import org.example.searchparam.SearchParam;

import java.time.LocalDate;
import java.util.Set;

@Entity
@Table
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Person implements IdEntity<Long> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @SearchParam
    private String name;
    @SearchParam(key = "name", type = SearchParam.SearchParamType.STARTS_WITH)
    @Transient
    private String nameSW;

    private int age;
    @SearchParam(key = "age", type = SearchParam.SearchParamType.GREATER_THAN)
    private int ageGT;
    @SearchParam(key = "age", type = SearchParam.SearchParamType.NOT_IN)
    private Set<Integer> ageNIN;

    private LocalDate date;
    @SearchParam(key = "date", type = SearchParam.SearchParamType.GREATER_THAN)
    @Transient
    private LocalDate dateGT;

    @SearchParam
    @ManyToOne(cascade = CascadeType.ALL)
    private Home home;

    @SearchParam
    @Enumerated(EnumType.ORDINAL)
    private Sex sex;
}