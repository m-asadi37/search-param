package org.example.searchparam;

import jakarta.persistence.EntityManager;
import org.example.searchparam.test.Home;
import org.example.searchparam.test.Person;
import org.example.searchparam.test.PersonRepository;
import org.example.searchparam.test.Sex;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@SpringBootApplication
public class SearchParamApplication implements ApplicationRunner {

    private final PersonRepository personRepository;
    private final JPQLQueryBuilder jPQLQueryBuilder;
    private final EntityManager entityManager;

    public SearchParamApplication(PersonRepository personRepository, JPQLQueryBuilder jPQLQueryBuilder, EntityManager entityManager) {
        this.personRepository = personRepository;
        this.jPQLQueryBuilder = jPQLQueryBuilder;
        this.entityManager = entityManager;
    }

    public static void main(String[] args) {
        SpringApplication.run(SearchParamApplication.class, args);
    }

    @Override
    public void run(ApplicationArguments args) {
        Person person = Person.builder()
                .name("ali").nameSW("al")
                .age(10).ageGT(9)
                .home(Home.builder().name("h1").build())
                .sex(Sex.MALE)
                .date(LocalDate.now().plusDays(1)).dateGT(LocalDate.now()).build();
        personRepository.save(person);
        jPQLQueryBuilder.buildQuery(entityManager, Person.class, person).getResultList();
    }
}
