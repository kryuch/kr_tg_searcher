package ru.kryuch.krtg.searcher.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;
import ru.kryuch.krtg.searcher.service.SettingService;
import ru.kryuch.krtg.searcher.service.VacancyService;
import ru.kryuch.krtg.searcher.type.setting.SettingCode;

import java.util.Objects;
import java.util.concurrent.ScheduledFuture;

@Component
@Slf4j
@RequiredArgsConstructor
@EnableScheduling
public class VacancyStatusCheckJob {

    private final TaskScheduler taskScheduler;
    private final SettingService settingService;
    private final VacancyService vacancyService;

    private ScheduledFuture<?> scheduledTask;
    private String currentCron;

    @Scheduled(initialDelay = 30000, fixedDelay = 30000)
    public void scheduleVacancyStatusCheck() {

        String cron = getSettingValue(
                SettingCode.VACANCY_STATUS_CHECKING_PERIOD
        );

        if (cron != null) {
            cron = cron.trim();
        }

        if (Objects.equals(cron, currentCron)
                && scheduledTask != null
                && !scheduledTask.isDone()) {
            return;
        }

        if (scheduledTask != null) {
            scheduledTask.cancel(false);
            scheduledTask = null;
        }

        currentCron = null;

        if (cron == null || cron.isBlank()) {
            return;
        }

        scheduledTask = taskScheduler.schedule(
                this::checkVacancyStatuses,
                new CronTrigger(cron)
        );

        currentCron = cron;

        log.info("Vacancy status checking cron: {}", cron);
    }

    private void checkVacancyStatuses() {

        String notUpdatingTime = getSettingValue(
                SettingCode.VACANCY_STATUS_NOTUPDATING_TIME
        );

        String retryCount = getSettingValue(
                SettingCode.VACANCY_STATUS_RETRY_COUNT
        );

        if (notUpdatingTime == null || retryCount == null) {
            return;
        }

        vacancyService.retryStuckVacancies(
                Integer.parseInt(notUpdatingTime),
                Integer.parseInt(retryCount)
        );
    }

    private String getSettingValue(SettingCode code) {
        try {
            return settingService.getValueByCode(code.getCode());
        } catch (IndexOutOfBoundsException ex) {
            return null;
        }
    }
}