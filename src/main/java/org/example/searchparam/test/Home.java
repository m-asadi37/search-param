package org.example.searchparam.test;

import jakarta.persistence.*;
import lombok.*;
import org.example.searchparam.IdEntity;

@Entity
@Table
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Home implements IdEntity<Long> {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
}
