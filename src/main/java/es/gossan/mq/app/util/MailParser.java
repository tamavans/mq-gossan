package es.gossan.mq.app.util;

import org.apache.commons.lang3.StringUtils;

public enum MailParser {

    GET;

    private static final String C_SEPARATOR = ",";
    private static final String DC_SEPARATOR = ";";

    public String[] mails(String mails) {
        if (StringUtils.isBlank(mails))
            return new String[] {};
        return StringUtils.split(StringUtils.replace(mails, C_SEPARATOR, DC_SEPARATOR), DC_SEPARATOR);
    }
}
