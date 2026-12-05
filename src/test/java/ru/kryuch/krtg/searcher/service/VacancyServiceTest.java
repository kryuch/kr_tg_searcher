package ru.kryuch.krtg.searcher.service;


import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.kryuch.krtg.searcher.entity.VacancyEntity;
import ru.kryuch.krtg.searcher.entity.vacancy.VacancyHistoryEntity;
import ru.kryuch.krtg.searcher.repository.VacancyRepository;
import ru.kryuch.krtg.searcher.repository.vacancy.VacancyHistoryRepository;
import ru.kryuch.krtg.searcher.type.vacancy.VacancyStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class VacancyServiceTest {


    @Mock
    private VacancyRepository vacancyRepository;

    @Mock
    private VacancyHistoryRepository vacancyHistoryRepository;


    @InjectMocks
    private VacancyService vacancyService;

    @Test
    void shouldRetryStuckVacancy() {
        VacancyEntity vacancy = new VacancyEntity();
        vacancy.setId(1L);
        vacancy.setStatus(VacancyStatus.IN_ENRICHMENT);

        when(vacancyRepository.findAllByStatusAndUpdatedAtBefore(
                eq(VacancyStatus.IN_ENRICHMENT),
                any(LocalDateTime.class)
        )).thenReturn(List.of(vacancy));

        when(vacancyHistoryRepository.countByVacancyIdAndStatus(
                1L, VacancyStatus.NEW
        )).thenReturn(0L);

        vacancyService.retryStuckVacancies(1, 3);

        assertEquals(VacancyStatus.NEW, vacancy.getStatus());

        verify(vacancyRepository).save(vacancy);
        verify(vacancyHistoryRepository)
                .save(any(VacancyHistoryEntity.class));
    }

    @Test
    void shouldSaveVacancyHistory() {
        VacancyEntity vacancy = new VacancyEntity();
        vacancy.setId(1L);
        vacancy.setStatus(VacancyStatus.IN_ENRICHMENT);

        when(vacancyRepository.findAllByStatusAndUpdatedAtBefore(
                eq(VacancyStatus.IN_ENRICHMENT),
                any(LocalDateTime.class)
        )).thenReturn(List.of(vacancy));

        when(vacancyHistoryRepository.countByVacancyIdAndStatus(
                1L, VacancyStatus.NEW
        )).thenReturn(2L);

        vacancyService.retryStuckVacancies(1, 3);

        ArgumentCaptor<VacancyHistoryEntity> captor =
                ArgumentCaptor.forClass(VacancyHistoryEntity.class);

        verify(vacancyHistoryRepository).save(captor.capture());

        VacancyHistoryEntity history = captor.getValue();

        assertEquals(vacancy, history.getVacancy());
        assertEquals(VacancyStatus.NEW, history.getStatus());
        assertEquals(VacancyStatus.NEW, vacancy.getStatus());

        verify(vacancyRepository).save(vacancy);
    }

    @Test
    void shouldNotRetryWhenLimitReached() {
        VacancyEntity vacancy = new VacancyEntity();
        vacancy.setId(1L);
        vacancy.setStatus(VacancyStatus.IN_ENRICHMENT);

        when(vacancyRepository.findAllByStatusAndUpdatedAtBefore(
                eq(VacancyStatus.IN_ENRICHMENT),
                any(LocalDateTime.class)
        )).thenReturn(List.of(vacancy));

        when(vacancyHistoryRepository.countByVacancyIdAndStatus(
                1L, VacancyStatus.NEW
        )).thenReturn(3L);

        vacancyService.retryStuckVacancies(1, 3);

        assertEquals(
                VacancyStatus.IN_ENRICHMENT,
                vacancy.getStatus()
        );

        verify(vacancyRepository, never())
                .save(any(VacancyEntity.class));

        verify(vacancyHistoryRepository, never())
                .save(any(VacancyHistoryEntity.class));
    }

    @Test
    void shouldDoNothingWhenNoStuckVacancies() {
        when(vacancyRepository.findAllByStatusAndUpdatedAtBefore(
                eq(VacancyStatus.IN_ENRICHMENT),
                any(LocalDateTime.class)
        )).thenReturn(List.of());

        vacancyService.retryStuckVacancies(1, 3);

        verify(vacancyRepository, never())
                .save(any(VacancyEntity.class));

        verifyNoInteractions(vacancyHistoryRepository);
    }

    @Test
    void shouldNotRetryWhenRetryCountIsZero() {
        vacancyService.retryStuckVacancies(1, 0);

        verifyNoInteractions(
                vacancyRepository,
                vacancyHistoryRepository
        );
    }

    @Test
    void shouldUseConfiguredNotUpdatingTime() {
        LocalDateTime before = LocalDateTime.now()
                .minusMinutes(5);

        when(vacancyRepository.findAllByStatusAndUpdatedAtBefore(
                eq(VacancyStatus.IN_ENRICHMENT),
                any(LocalDateTime.class)
        )).thenReturn(List.of());

        vacancyService.retryStuckVacancies(5, 3);

        LocalDateTime after = LocalDateTime.now()
                .minusMinutes(5);

        ArgumentCaptor<LocalDateTime> captor =
                ArgumentCaptor.forClass(LocalDateTime.class);

        verify(vacancyRepository)
                .findAllByStatusAndUpdatedAtBefore(
                        eq(VacancyStatus.IN_ENRICHMENT),
                        captor.capture()
                );

        LocalDateTime threshold = captor.getValue();

        assertFalse(threshold.isBefore(before));
        assertFalse(threshold.isAfter(after));
    }


}
