package es.gossan.mq.itx.personalize.parlem.salesforce.listeners;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.itx.personalize.parlem.salesforce.connector.SalesforceParlemConnector;

@Component("listenerSalesforceAltaModificarClienteParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerSalesforceAltaModificarClienteParlem implements ActionListener {

    private static final int COD_EXECUTION_SEND_EMAIL_ERROR = 5;
    private static final int MAX_COD_EXECUTION = 10;
    private static final int MAX_HOURS_EXECUTION = 24 * 7; // 7 Días
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_ERROR = "Error: ";

    private static final Logger LOGGER = LogManager.getLogger(ListenerSalesforceAltaModificarClienteParlem.class);

    @Autowired
    @Lazy
    private SalesforceParlemConnector salesforceParlemConnector;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    protected GSParamService gsParamService;
    @Autowired
    protected MailService mailService;
    @Autowired
    private AbonadosCCService abonadosCCService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            ClienteCCDTO cliente = new ClienteCCDTO();

            Object object = values.get(ConstantesMQ.AttributesJSON.COD_CLIENTE);

            if (object == null) {
                AbonadosCCDTO abonado = new AbonadosCCDTO();

                object = values.get(ConstantesMQ.AttributesJSON.COD_ABONADO);

                if (object == null) {
                    throw new DataErrorException("Mensaje sin código de cliente y sin código de abonado");
                } else {
                    abonado.setId(((Number) object).longValue());
                    abonado = abonadosCCService.findById(abonado);

                    cliente = abonado.getCliente();
                }
            } else {
                cliente.setId(((Number) object).longValue());
            }

            cliente = clientesCCService.findById(cliente);

            salesforceParlemConnector.createUpdateCustomerParlem(cliente);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);

            error = ErrorMQBuilder.create.from(this.getClass(), ex);

            tratarError(message, ex);
        }

        return error;
    }

    private void tratarError(MessageMQDTO message, Exception exception) {
        try {
            if (message.getCodEx() == COD_EXECUTION_SEND_EMAIL_ERROR || message.getCodEx() == MAX_COD_EXECUTION) {
                enviarMail(message.getCodEx(), message.getId(), exception);
            }

            if (message.getCodEx() < MAX_COD_EXECUTION) {
                message.setRelaunch(true);
                message.setRelaunchDate(nextExecution(message.getCodEx() + 1));
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    private void enviarMail(int codExecution, long messageId, Exception e) {
        try {
            Optional<ParamGSDTO> email = gsParamService
                    .find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION + "SALESFORCE_ALTA_MODIFICAR_CLIENTE_PARLEM");

            if (!email.isPresent() || StringUtils.isBlank(email.get().getValor())) {
                email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION);
            }

            if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {

                Map<String, Object> values = new HashMap<>();

                values.put(MAIL_VALUE_MENSAJE_ID, messageId);

                values.put(MAIL_VALUE_ERROR, e.getMessage());

                Map<String, Object> params = new HashMap<>();
                params.put("values", values);

                if (codExecution == COD_EXECUTION_SEND_EMAIL_ERROR) {
                    params.put("title",
                            "Error de provisión. Corrija el problema, el sistema seguirá ejecutando el mensaje durante los próximos días.");
                } else {
                    params.put("title",
                            "Error de provisión. Durante los últimos días se ha intentado provisionar pero no ha sido posible, se finaliza la ejecución.");
                }

                MailDTO mail = new MailDTO();
                mail.setSubject("Provisión mensaje " + messageId + " en " + this.getClass().getName());
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(email.get().getValor())));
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
}
