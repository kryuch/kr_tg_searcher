package ru.kryuch.krtg.searcher.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import ru.kryuch.krtg.searcher.dto.MessagesHistory;
import ru.kryuch.krtg.searcher.dto.VacanciesContainer;
import ru.kryuch.krtg.searcher.dto.VacancyInfo;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyDetailsDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyFilter;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyListItemDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancySkillstaffEnrichRequestDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancySkillstaffRequestDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancySkillstaffRequestForEnrichmentResponse;
import ru.kryuch.krtg.searcher.entity.VacancyEntity;
import ru.kryuch.krtg.searcher.entity.vacancy.VacancyHistoryEntity;
import ru.kryuch.krtg.searcher.event.ReadyVacancyEvent;
import ru.kryuch.krtg.searcher.helper.ChatAccessHelper;
import ru.kryuch.krtg.searcher.helper.MessagesHelper;
import ru.kryuch.krtg.searcher.mapper.vacancy.VacancySkillstafRequestMapper;
import ru.kryuch.krtg.searcher.mapper.vacancy.VacancyViewMapper;
import ru.kryuch.krtg.searcher.repository.IgnoreRepository;
import ru.kryuch.krtg.searcher.repository.VacancyRepository;
import ru.kryuch.krtg.searcher.repository.vacancy.VacancyHistoryRepository;
import ru.kryuch.krtg.searcher.repository.vacancy.VacancySourceRepository;
import ru.kryuch.krtg.searcher.specification.VacancySpecifications;
import ru.kryuch.krtg.searcher.type.vacancy.VacancySource;
import ru.kryuch.krtg.searcher.type.vacancy.VacancyStatus;
import ru.kryuch.krtg.searcher.type.vacancy.VacancyTgOwnerStatus;
import ru.kryuch.krtg.searcher.util.UserUtil;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class VacancyService {
    private final SettingService settingService;
    private final IgnoreRepository ignoreRepository;
    private final ChatAccessHelper chatAccessHelper;


    private static final String VACANCY_TERM_SETTING = "text_in_vacancy";

    private final VacancyRepository vacancyRepository;
    private final VacancyHistoryRepository vacancyHistoryRepository;
    private final VacancySourceRepository vacancySourceRepository;
    private final VacancySkillstafRequestMapper vacancySkillstafRequestMapper;
    private final VacancyViewMapper vacancyViewMapper;

    private final ApplicationEventPublisher eventPublisher;

    private static final int PAGE_SIZE = 25;

    @Transactional
    public Page<VacancyListItemDto> findPage(VacancyFilter filter, int page) {
        Pageable pageable = PageRequest.of(Math.max(page, 1) - 1, PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        Page<VacancyEntity> result = vacancyRepository.findAll(VacancySpecifications.byFilter(filter), pageable);
        log.info("VacancyService::findPage (page = {}, pageSize = {}, totalElements = {}, totalPages = {}, contentSize = {})",
            page, PAGE_SIZE, result.getTotalElements(), result.getTotalPages(), result.getContent().size());
        return result.map(vacancyViewMapper::toListItem);
    }


    @Transactional
    public VacancyDetailsDto getById(Long id) {
        return vacancyRepository.findWithDetailsById(id)
            .map(vacancyViewMapper::toDetails)
            .orElseThrow(() -> new EntityNotFoundException("Вакансия не найдена: " + id));
    }

    @Transactional
    public List<String> findStatuses() {
        return vacancyRepository.findDistinctStatuses();
    }

    @Transactional
    public VacancySkillstaffRequestForEnrichmentResponse getNewSkillstafItem() {
        Optional <VacancyEntity> vacancyEntity =
            vacancyRepository.findFirstBySourceCodeAndStatus(
                VacancySource.SKILLSTAFF.getCode(),
                VacancyStatus.NEW
            );

        if (vacancyEntity.isEmpty()) {
            return new VacancySkillstaffRequestForEnrichmentResponse();
        }

        vacancyEntity.get().setStatus(VacancyStatus.IN_ENRICHMENT);
        vacancyRepository.save(vacancyEntity.get());

        return new VacancySkillstaffRequestForEnrichmentResponse(
            true,
            vacancyEntity.get().getId(),
            vacancyEntity.get().getUrl()
        );
    }

    @Transactional
    public Long add(VacancySkillstaffRequestDto dto) {
        log.info("VacancyService::add (VacancySkillstaffRequestDto = {})", dto.toLogString());
        VacancyEntity vacancy = vacancySkillstafRequestMapper.toEntity(dto);

        if (vacancyRepository.existsByExternalIdAndSourceCode(vacancy.getExternalId(), VacancySource.SKILLSTAFF.getCode())) {
            throw new IllegalStateException(
                "Вакансия уже добавлена, externalId=" + vacancy.getExternalId());
        }

        Long id = vacancyRepository.save(vacancy).getId();
        log.info("VacancyService::add (saved; id = {})", id);
        return id;
    }

    @Transactional
    public boolean enrich(VacancySkillstaffEnrichRequestDto dto, Long id) {
        Optional <VacancyEntity> vacancy = vacancyRepository.findById(id);
        if (vacancy.isEmpty()) {
            log.error("VacancyService::enrich (skillstaf). No vacancy with id = {} ({})", id, dto.toLogString());
            return false;
        }

        try {
            VacancyEntity vacancyEntity = vacancySkillstafRequestMapper.mergeToEntity(dto, vacancy.get());
            vacancyEntity.setStatus(VacancyStatus.READY);
            vacancyRepository.save(vacancyEntity);
        }
        catch (Exception ex) {
            log.error("VacancyService::enrich (skillstaf). Saving error with id = {} ({}) {}", id, dto, ex);
        }

        ReadyVacancyEvent event = new ReadyVacancyEvent(id, VacancySource.SKILLSTAFF.getCode());
        eventPublisher.publishEvent(event);
        return true;
    }

    @Transactional
    public boolean cancel(Long id) {
        Optional <VacancyEntity> vacancy = vacancyRepository.findById(id);
        if (vacancy.isEmpty()) {
            log.error("VacancyService::enrich (skillstaf). No vacancy with id = {} ({})", id);
            return false;
        }
        vacancy.get().setStatus(VacancyStatus.CANCELED);
        vacancyRepository.save(vacancy.get());
        return true;
    }

    @Transactional
    public void retryStuckVacancies(int notUpdatingTime, int retryCount) {

        if (notUpdatingTime <= 0 || retryCount < 0) {
            throw new IllegalArgumentException(
                    "Incorrect parameters for re‑enrichment"
            );
        }

        if (retryCount == 0) {
            return;
        }

        LocalDateTime threshold = LocalDateTime.now()
                .minusMinutes(notUpdatingTime);

        List<VacancyEntity> vacancies =
                vacancyRepository.findAllByStatusAndUpdatedAtBefore(
                        VacancyStatus.IN_ENRICHMENT,
                        threshold
                );

        for (VacancyEntity vacancy : vacancies) {

            long attempts =
                    vacancyHistoryRepository.countByVacancyIdAndStatus(
                            vacancy.getId(),
                            VacancyStatus.NEW
                    );

            if (attempts >= retryCount) {
                continue;
            }

            vacancy.setStatus(VacancyStatus.NEW);
            vacancyRepository.save(vacancy);

            VacancyHistoryEntity history = new VacancyHistoryEntity();
            history.setVacancy(vacancy);
            history.setStatus(VacancyStatus.NEW);

            vacancyHistoryRepository.save(history);

            log.info("VacancyService::retryStuckVacancies " +
                            "(vacancyId = {}, attempt = {})",
                    vacancy.getId(),
                    attempts + 1
            );
        }
    }


    @Transactional
    public boolean exists(String externalId) {
        return vacancySourceRepository.findByCode(VacancySource.SKILLSTAFF.getCode())
            .map(source -> vacancyRepository.existsByExternalIdAndSourceCode(externalId, source.getCode()))
            .orElse(false);
    }

    public VacanciesContainer analyze(MessagesHistory messagesHistory) {
        VacanciesContainer vacanciesContainer = new VacanciesContainer();
        vacanciesContainer.setMessagesHistory(messagesHistory);
        Set<String> newTg = new HashSet<>();
        String term = settingService.getValueByCode(VACANCY_TERM_SETTING);

        List<VacancyInfo> vacancyInfoList =
                messagesHistory.getValues().stream()
                        .filter(message -> Objects.nonNull(message))
                        .map(message -> MessagesHelper.createVacancyInfo(message.getValue(), message.getDateTime()))
                        .filter(item -> Objects.nonNull(item) && Objects.nonNull(item.getTitle()))
                        .toList();

        Set<String> tgSet =
                vacancyInfoList.stream()
                        .filter(item -> Objects.nonNull(item.getTg()))
                        .map(item -> UserUtil.normalizeUsername(item.getTg()).toLowerCase())
                        .collect(Collectors.toSet());

        Set<String> existingTg = chatAccessHelper.findUniqUsername(tgSet, false);

        vacancyInfoList.forEach(vacancyInfo -> enrich(newTg, vacancyInfo, term, existingTg));

        vacanciesContainer.setVacancies(vacancyInfoList);
        vacanciesContainer.setNewTg(
                ignoreRepository.findNonExistingUsernames(
                        UserUtil.normalizeUsernames(newTg)
                ).stream().collect(Collectors.toSet())
        );
        return vacanciesContainer;
    }

    private void enrich(Set<String> newTg, VacancyInfo vacancyInfo, String term, Set<String> existingTg) {
        if (Objects.nonNull(vacancyInfo.getTg())) {
            if (existingTg.contains(UserUtil.normalizeUsername(vacancyInfo.getTg()).toLowerCase())) {
                vacancyInfo.setStatus(VacancyTgOwnerStatus.EXIST);
            } else {
                vacancyInfo.setStatus(VacancyTgOwnerStatus.NEW);
                boolean matches =
                        term == null ||
                                vacancyInfo.getText().contains(term);

                if (matches) {
                    newTg.add(vacancyInfo.getTg());
                }
            }
        }
    }
}
