package ru.kryuch.krtg.searcher.integration.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Store;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import jakarta.mail.Multipart;
import jakarta.mail.Part;

import java.io.IOException;

import java.util.Properties;

@Component
public class YandexMailClient {

    @Value("${skillstaff.mail.host}")
    private String host;

    @Value("${skillstaff.mail.port}")
    private int port;

    @Value("${skillstaff.mail.username}")
    private String username;

    @Value("${skillstaff.mail.password}")
    private String password;

    public Store connect() throws MessagingException {

        Properties properties = new Properties();

        properties.put("mail.imaps.host", host);
        properties.put("mail.imaps.port", String.valueOf(port));
        properties.put("mail.imaps.ssl.enable", "true");
        properties.put("mail.imaps.ssl.checkserveridentity", "true");

        Session session = Session.getInstance(properties);

        Store store = session.getStore("imaps");

        store.connect(host, port, username, password);

        return store;
    }

    public String getHtml(Part part)
            throws MessagingException, IOException {

        if (part.isMimeType("text/html")) {
            return (String) part.getContent();
        }

        if (part.isMimeType("multipart/*")) {

            Multipart multipart = (Multipart) part.getContent();

            for (int i = 0; i < multipart.getCount(); i++) {

                String html = getHtml(multipart.getBodyPart(i));

                if (html != null) {
                    return html;
                }
            }
        }

        return null;
    }

    public boolean isConfigured() {
        return username != null && !username.isBlank()
                && password != null && !password.isBlank();
    }
}