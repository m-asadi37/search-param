package org.example.searchparam;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.example.searchparam.test.Home;
import org.example.searchparam.test.Person;
import org.example.searchparam.test.PersonRepository;
import org.example.searchparam.test.Sex;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;

import java.time.LocalDate;
import java.util.Set;

@SpringBootApplication
public class SearchParamApplication implements ApplicationRunner {

    private final PersonRepository personRepository;
    private final EntityManager entityManager;

    public SearchParamApplication(PersonRepository personRepository, EntityManager entityManager) {
        this.personRepository = personRepository;
        this.entityManager = entityManager;
    }

    public static void main(String[] args) {
        SpringApplication.run(SearchParamApplication.class, args);
    }

    @Override
    public void run(ApplicationArguments args) {
        Person person = Person.builder()
                .name("ali").nameSW("al")
                .age(10).ageGT(9).ageNIN(Set.of(1, 2, 3))
                .home(Home.builder().name("h1").build())
                .sex(Sex.MALE)
                .date(LocalDate.now().plusDays(1)).dateGT(LocalDate.now()).build();
        personRepository.save(person);

        JPQLQueryBuilder.QueryData q = JPQLQueryBuilder.buildQuery(Person.class, person,
                new Pagination() {
                    @Override
                    public int page() {
                        return 0;
                    }

                    @Override
                    public int size() {
                        return 10;
                    }
                });

        Query query = entityManager.createQuery(q.jpql());
        q.parameters().forEach(query::setParameter);
        query.setFirstResult(q.offset());
        query.setMaxResults(q.limit());
        query.getResultList().forEach(System.out::println);
    }
}
