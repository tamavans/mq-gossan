package es.gossan.mq.it.data.exception;

import org.apache.commons.lang3.StringUtils;

public class ExtractMessageException {

    public static String messages(DataRuleException e) {
        return StringUtils.substringAfterLast(e.getMessage(), "es.gossan.mq.core.exceptions.RuleIOException:");
    }
}
