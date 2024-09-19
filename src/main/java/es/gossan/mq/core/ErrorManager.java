package es.gossan.mq.core;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.it.comunication.MailService;

@Component("errorManager")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ErrorManager {

    public static class Dto {
        private Long codCliente;
        private String numFactura;
        private String txtTerminal;

        public Long getCodCliente() {
            return codCliente;
        }

        public void setCodCliente(Long codCliente) {
            this.codCliente = codCliente;
        }

        public String getNumFactura() {
            return numFactura;
        }

        public void setNumFactura(String numFactura) {
            this.numFactura = numFactura;
        }

        public String getTxtTerminal() {
            return txtTerminal;
        }

        public void setTxtTerminal(String txtTerminal) {
            this.txtTerminal = txtTerminal;
        }
    }

    private static final Logger LOGGER = LogManager.getLogger(ErrorManager.class);

    private static final int COD_EXECUTION_SEND_EMAIL_ERROR = 1;
    private static final int MAX_COD_EXECUTION = 10;
    private static final int MAX_HOURS_EXECUTION = 24 * 7; // 7 Días
    private static final String MAIL_PARAM_TITLE = "title";
    private static final String MAIL_PARAM_VALUES = "values";
    private static final String MAIL_VALUE_ERROR = "Error: ";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_NUM_FACTURA = "Factura: ";
    private static final String MAIL_VALUE_COD_CLIENTE = "Cliente: ";
    private static final String MAIL_VALUE_TXT_TERMINAL = "Abonado: ";

    @Autowired
    private MailService mailService;

    private String notificationEmail;

    /**
     * @param message
     *            Mensaje que se estaba tratando cuando se ha producido el error.
     * @param dto
     *            Objecto con información opcional.
     * @param className
     *            Nombre de la clase donde se ha producido el error.
     * @param exceptionMessage
     *            Descripción del error.
     */
    public void tryError(MessageMQDTO message, Dto dto, String className, String exceptionMessage) {
        if (message.getCodEx() == COD_EXECUTION_SEND_EMAIL_ERROR || message.getCodEx() == MAX_COD_EXECUTION) {
            sendMail(message.getId(), message.getCodEx(), dto, className, exceptionMessage);
        }

        if (message.getCodEx() < MAX_COD_EXECUTION) {
            message.setRelaunch(true);
            message.setRelaunchDate(nextExecution(message.getCodEx() + 1));
        }
    }

    /**
     * @param message
     *            Mensaje que se estaba tratando cuando se ha producido el error.
     * @param dto
     *            Objecto con información opcional.
     * @param className
     *            Nombre de la clase donde se ha producido el error.
     */
    public void trySuccess(MessageMQDTO message, Dto dto, String className) {
        if (message.getCodEx() > COD_EXECUTION_SEND_EMAIL_ERROR) {
            sendMail(message.getId(), message.getCodEx(), dto, className, null);
        }
    }

    /**
     * @param messageId
     *            Identificador del mensaje que se estaba tratando cuando se ha producido el error.
     * @param codExecution
     *            Número de ejecución del mensaje que se estaba tratando cuando se ha producido el error.
     * @param dto
     *            Objecto con información opcional.
     * @param className
     *            Nombre de la clase donde se ha producido el error.
     * @param exceptionMessage
     *            Descripción del error.
     */
    private void sendMail(long messageId, int codExecution, Dto dto, String className, String exceptionMessage) {
        try {
            if (StringUtils.isNotBlank(notificationEmail)) {

                TreeMap<String, Object> values = new TreeMap<>();

                values.put(MAIL_VALUE_MENSAJE_ID, messageId);

                if (dto != null && dto.getCodCliente() != null) {
                    values.put(MAIL_VALUE_COD_CLIENTE, dto.getCodCliente());
                }

                if (dto != null && dto.getTxtTerminal() != null) {
                    values.put(MAIL_VALUE_TXT_TERMINAL, dto.getTxtTerminal());
                }

                if (dto != null && StringUtils.isNotBlank(dto.getNumFactura())) {
                    values.put(MAIL_VALUE_NUM_FACTURA, dto.getNumFactura());
                }

                if (StringUtils.isNotBlank(exceptionMessage)) {
                    values.put(MAIL_VALUE_ERROR, exceptionMessage);
                }

                Map<String, Object> params = new HashMap<>();
                params.put(MAIL_PARAM_VALUES, values);

                if (StringUtils.isNotBlank(exceptionMessage)) {
                    if (codExecution == COD_EXECUTION_SEND_EMAIL_ERROR) {
                        params.put(MAIL_PARAM_TITLE,
                                "Error de provisión. Corrija el problema, el sistema seguirá ejecutando el mensaje durante los próximos días.");
                    } else if (codExecution == MAX_COD_EXECUTION) {

                        params.put(MAIL_PARAM_TITLE,
                                "Error de provisión. Durante los últimos días se ha intentado provisionar pero no ha sido posible, se finaliza la ejecución.");
                    }
                } else {
                    params.put(MAIL_PARAM_TITLE, "Provisión ejecutada con éxito.");
                }

                MailDTO mail = new MailDTO();
                mail.setSubject("Provisión mensaje " + messageId + " en " + className);
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(notificationEmail)));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    /**
     * Devuelve la próxima fecha de ejecución dado el código de ejecución del mensaje
     * 
     * @param codExecution
     *            El valor debe de ser mayor o igual 1
     * @return
     */
    private Date nextExecution(int codExecution) {
        double incremento = Math.pow(MAX_HOURS_EXECUTION, 1.0 / (MAX_COD_EXECUTION - 1));

        Calendar calendar = Calendar.getInstance();

        calendar.add(Calendar.MILLISECOND,
                (int) Math.round((Math.pow(incremento, codExecution) - Math.pow(incremento, codExecution - 1.0)) * 3600 * 1000));

        return calendar.getTime();
    }

    public String getNotificationEmail() {
        return notificationEmail;
    }

    public void setNotificationEmail(String notificationEmail) {
        this.notificationEmail = notificationEmail;
    }
}
