package es.gossan.mq.app.utils;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.gossan.mq.app.util.MailParser;

class MailParserTest {

    private MailParser parser = MailParser.GET;

    @ParameterizedTest
    @CsvSource({ ",", "''", ";;", "',;,;'" })
    void shoultGetEmptyWhenMailsIsEmpty(String mails) {
        String[] result = parser.mails(mails);
        Assertions.assertThat(result).isEmpty();
    }

    @Test
    void shoultGetOneWhenMailsIsOne() {
        String expectedMail = "one@one.test";
        String[] result = parser.mails(expectedMail);
        Assertions.assertThat(result).isNotEmpty().hasSize(1).contains(expectedMail);
    }

    @Test
    void shoultGetTwoWhenTwoDCMails() {
        String expectedMailOne = "one@one.test";
        String expectedMailTwo = "two@one.test";
        String[] result = parser.mails(expectedMailOne + ";" + expectedMailTwo);
        Assertions.assertThat(result).isNotEmpty().hasSize(2).contains(expectedMailOne, expectedMailTwo);
    }

    @Test
    void shoultGetTwoWhenTwoDCMailsWithEmpty() {
        String expectedMailOne = "one@one.test";
        String expectedMailTwo = "two@one.test";
        String[] result = parser.mails(expectedMailOne + ";" + expectedMailTwo + ";;;;");
        Assertions.assertThat(result).isNotEmpty().hasSize(2).contains(expectedMailOne, expectedMailTwo);
    }

    @Test
    void shoultGetTwoWhenTwoComaMails() {
        String expectedMailOne = "one@one.test";
        String expectedMailTwo = "two@one.test";
        String[] result = parser.mails(expectedMailOne + "," + expectedMailTwo);
        Assertions.assertThat(result).isNotEmpty().hasSize(2).contains(expectedMailOne, expectedMailTwo);
    }

    @Test
    void shoultGetTwoWhenTwoComaMailsWithEmpty() {
        String expectedMailOne = "one@one.test";
        String expectedMailTwo = "two@one.test";
        String[] result = parser.mails(expectedMailOne + "," + expectedMailTwo + ",;");
        Assertions.assertThat(result).isNotEmpty().hasSize(2).contains(expectedMailOne, expectedMailTwo);
    }
}
