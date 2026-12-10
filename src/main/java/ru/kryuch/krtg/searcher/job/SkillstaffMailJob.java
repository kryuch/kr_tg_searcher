package ru.kryuch.krtg.searcher.job;

import jakarta.annotation.PreDestroy;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Store;
import jakarta.mail.UIDFolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.angus.mail.imap.IMAPFolder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import ru.kryuch.krtg.searcher.helper.SkillstaffMailParser;
import ru.kryuch.krtg.searcher.integration.mail.SkillstaffRequestClient;
import ru.kryuch.krtg.searcher.integration.mail.YandexMailClient;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "skillstaff.mail.enabled", havingValue = "true")
public class SkillstaffMailJob {

    private final YandexMailClient mailClient;
    private final SkillstaffMailParser parser;
    private final SkillstaffRequestClient requestClient;

    private volatile boolean running;
    private volatile IMAPFolder activeFolder;
    private Thread worker;

    private long lastUid = -1;
    private long uidValidity = -1;

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        if (!mailClient.isConfigured()) {
            log.warn("SkillstaffMailJob: mail credentials are not configured");
            return;
        }

        running = true;
        worker = new Thread(this::listen, "skillstaff-mail");
        worker.setDaemon(true);
        worker.start();
    }

    private void listen() {
        while (running) {
            try (Store store = mailClient.connect()) {

                IMAPFolder inbox = (IMAPFolder) store.getFolder("INBOX");
                inbox.open(Folder.READ_ONLY);
                activeFolder = inbox;

                try {
                    long currentUidValidity = inbox.getUIDValidity();

                    if (lastUid == -1 || uidValidity != currentUidValidity) {
                        long nextUid = inbox.getUIDNext();

                        if (nextUid < 1) {
                            throw new MessagingException("UIDNEXT is unavailable");
                        }

                        lastUid = nextUid - 1;
                        uidValidity = currentUidValidity;
                    }

                    log.info("SkillstaffMailJob: waiting for new messages");

                    while (running) {
                        Message[] messages = inbox.getMessagesByUID(
                                lastUid + 1, UIDFolder.LASTUID);

                        for (Message message : messages) {
                            long uid = inbox.getUID(message);

                            if (uid <= lastUid) {
                                continue;
                            }

                            process(message);
                            lastUid = uid;
                        }

                        if (running) {
                            inbox.idle(true);
                        }
                    }
                } finally {
                    activeFolder = null;

                    if (inbox.isOpen()) {
                        inbox.close(false);
                    }
                }

            } catch (Exception e) {
                if (!running) {
                    break;
                }

                log.warn("SkillstaffMailJob: processing failed", e);

                try {
                    Thread.sleep(5000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void process(Message message) throws Exception {
        String subject = message.getSubject();

        if (subject == null ||
                !subject.contains("Появились новые запросы клиентов")) {
            return;
        }

        String html = mailClient.getHtml(message);

        for (var dto : parser.parse(html)) {
            requestClient.send(dto);

            log.info("SkillstaffMailJob: request sent (externalId={})",
                    dto.getExternalId());
        }
    }

    @PreDestroy
    public void stop() {
        running = false;

        if (worker != null) {
            worker.interrupt();
        }

        IMAPFolder folder = activeFolder;

        if (folder != null) {
            try {
                folder.forceClose();
            } catch (MessagingException e) {
                log.warn("SkillstaffMailJob: folder closing failed", e);
            }
        }
    }
}