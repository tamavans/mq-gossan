package es.gossan.mq.it.data.exception;

import org.apache.commons.lang3.StringUtils;

public class ExtractMessageException {

    private ExtractMessageException() {

    }

    public static String messages(Exception e) {
        if (e.getClass().equals(DataRuleException.class) //
                && StringUtils.isNotBlank(e.getMessage()) //
                && e.getMessage().contains("es.gossan.mq.core.exceptions.RuleIOException:"))
            return StringUtils.substringAfterLast(e.getMessage(), "es.gossan.mq.core.exceptions.RuleIOException:");
        else
            return e.getMessage();
    }
}
