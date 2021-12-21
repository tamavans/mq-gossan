package es.gossan.mq.it.data.exception;

import org.apache.commons.lang3.StringUtils;

public class ExtractMessageException {

    public static String messages(Exception e) {
        if (e.getClass().equals(DataRuleException.class))
            return StringUtils.substringAfterLast(e.getMessage(), "es.gossan.mq.core.exceptions.RuleIOException:");
        else
            return e.getMessage();
    }
}
