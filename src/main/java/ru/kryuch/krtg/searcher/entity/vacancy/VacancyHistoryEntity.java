package ru.kryuch.krtg.searcher.entity.vacancy;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.kryuch.krtg.searcher.entity.TimestampedEntity;
import ru.kryuch.krtg.searcher.entity.VacancyEntity;
import ru.kryuch.krtg.searcher.type.vacancy.VacancyStatus;


@Entity
@Table(name = "krrg_vacancy_history")
@Getter
@Setter
@NoArgsConstructor
public class VacancyHistoryEntity extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vacancy_id", nullable = false)
    private VacancyEntity vacancy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 16, nullable = false)
    private VacancyStatus status;

}
