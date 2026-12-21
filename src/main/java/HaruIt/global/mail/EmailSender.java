package HaruIt.global.mail;

/**
 * 텍스트 메일 한 통을 보낸다. 실패하면 RuntimeException을 던진다.
 * 구현은 haruit.mail.provider 값으로 고른다: smtp(기본, Gmail 등) | ses(AWS SES).
 */
public interface EmailSender {
    void send(String to, String subject, String body);
}
