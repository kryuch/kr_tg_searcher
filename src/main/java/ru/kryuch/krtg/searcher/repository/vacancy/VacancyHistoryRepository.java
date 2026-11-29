package ru.kryuch.krtg.searcher.repository.vacancy;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.kryuch.krtg.searcher.entity.vacancy.VacancyHistoryEntity;
import ru.kryuch.krtg.searcher.type.vacancy.VacancyStatus;


public interface VacancyHistoryRepository  extends JpaRepository<VacancyHistoryEntity, Long> {

    long countByVacancyIdAndStatus(
            Long vacancyId,
            VacancyStatus status
    );
}
