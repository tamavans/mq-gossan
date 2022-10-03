package es.gossan.mq.itx.personalize.sevillapromecom.listeners;

import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.sms.SMSDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.comunication.SmsService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;

@Component("listenerSevillaPromecomBienvenida")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerSevillaPromecomBienvenida implements ActionListener {

    private static final String MAIL_PARAM_KEY_VALUES = "values";

    private static final String MAIL_ERROR_DESCRIPTION = "Error de provisión en ";
    private static final String MAIL_ERROR_PARAM_KEY_TITLE = "title";
    private static final String MAIL_ERROR_TEMPLATE_NOTIFICACION = "notificacion_generico.vm";
    private static final String MAIL_ERROR_VALUE_NO_DISPONIBLE = "No disponible";
    private static final String MAIL_ERROR_VALUE_ERROR = "Error: ";
    private static final String MAIL_ERROR_VALUE_KEY_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_ERROR_VALUE_KEY_CLIENTE_ID = "Cliente id: ";
    private static final String MAIL_ERROR_VALUE_KEY_CLIENTE_NOMBRE = "Cliente: ";

    private static final String SMS_KEY_CLIENTE_NOMBRE = "{cliente_nombre}";

    private static final String GS_PARAM_LISTENER_SEVILLA_PROMECOM_BIENVENIDA_TXT_SMS = "LISTENER_SEVILLA_PROMECOM_BIENVENIDA_TXT_SMS";
    private static final String GS_PARAM_LISTENER_SEVILLA_PROMECOM_BIENVENIDA_DIAS_ENCUENTA = "LISTENER_SEVILLA_PROMECOM_BIENVENIDA_DIAS_ENCUESTA";

    private static final long QUEUE_BIENVENIDA_ENCUENTA = 900;

    private static final Log LOGGER = LogFactory.getLog(ListenerSevillaPromecomBienvenida.class);

    @Autowired
    private SmsService smsService;
    @Autowired
    private MailService mailService;
    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private ObjectMapper objectMapper;

    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        ClienteCCDTO cliente = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            LOGGER.info("INICIO");
            LOGGER.info("Mensaje id: " + message.getId());

            cliente = new ClienteCCDTO(((Number) values.get(ConstantesMQ.AttributesJSON.COD_CLIENTE)).longValue());

            cliente = clientesCCService.findById(cliente);

            if (cliente == null)
                throw new DataRuleException("El cliente no existe");

            Optional<ParamGSDTO> txtSms = gsParamService.find(GS_PARAM_LISTENER_SEVILLA_PROMECOM_BIENVENIDA_TXT_SMS);
            if (!txtSms.isPresent())
                throw new DataErrorException("Falta el parámetro " + GS_PARAM_LISTENER_SEVILLA_PROMECOM_BIENVENIDA_TXT_SMS);

            Optional<ParamGSDTO> diasEncuesta = gsParamService.find(GS_PARAM_LISTENER_SEVILLA_PROMECOM_BIENVENIDA_DIAS_ENCUENTA);
            if (!diasEncuesta.isPresent())
                throw new DataErrorException("Falta el parámetro " + GS_PARAM_LISTENER_SEVILLA_PROMECOM_BIENVENIDA_DIAS_ENCUENTA);

            SMSDTO sms = new SMSDTO();

            sms.setDestinatario(getTelefonoMovil(cliente));

            if (StringUtils.isBlank(sms.getDestinatario())) {
                LOGGER.info("El cliente no tiene teléfono móvil");
            } else {
                sms.setMensaje(txtSms.get().getValor().replace(SMS_KEY_CLIENTE_NOMBRE, cliente.getName()));

                LOGGER.info("SMS :" + objectMapper.writeValueAsString(sms));
                smsService.enviar(sms);
                LOGGER.info("SMS enviado");
            }

            generarMensajeEncuesta(message, Integer.parseInt(diasEncuesta.get().getValor()));
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, cliente, ex);
        } finally {
            LOGGER.info("FIN");
        }

        return error;
    }

    private String getTelefonoMovil(ClienteCCDTO cliente) {
        String telefono = StringUtils.EMPTY;

        if (StringUtils.isBlank(cliente.getTxtNumtelf1()) && StringUtils.isBlank(cliente.getTxtNumtelf2())) {
            LOGGER.info("El cliente no tiene teléfonos asigandos");
            return telefono;
        }

        if (UtilsEnum.instance.esTelefonoMovil(cliente.getTxtNumtelf1()))
            return cliente.getTxtNumtelf1();

        if (UtilsEnum.instance.esTelefonoMovil(cliente.getTxtNumtelf2()))
            return cliente.getTxtNumtelf2();

        return telefono;
    }

    private void sendMail(MessageMQDTO message, ClienteCCDTO cliente, Exception e) {
        try {
            Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION);
            if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {

                Map<String, Object> values = new HashMap<>();

                values.put(MAIL_ERROR_VALUE_KEY_MENSAJE_ID, message.getId());

                if (cliente != null) {
                    if (cliente.getId() != null)
                        values.put(MAIL_ERROR_VALUE_KEY_CLIENTE_ID, cliente.getId());

                    if (StringUtils.isNotBlank(cliente.getName()))
                        values.put(MAIL_ERROR_VALUE_KEY_CLIENTE_NOMBRE, cliente.getName());
                    else
                        values.put(MAIL_ERROR_VALUE_KEY_CLIENTE_NOMBRE, MAIL_ERROR_VALUE_NO_DISPONIBLE);
                } else {
                    values.put(MAIL_ERROR_VALUE_KEY_CLIENTE_ID, MAIL_ERROR_VALUE_NO_DISPONIBLE);
                    values.put(MAIL_ERROR_VALUE_KEY_CLIENTE_NOMBRE, MAIL_ERROR_VALUE_NO_DISPONIBLE);
                }

                values.put(MAIL_ERROR_VALUE_ERROR, e.getMessage());

                Map<String, Object> params = new HashMap<>();
                params.put(MAIL_PARAM_KEY_VALUES, values);
                params.put(MAIL_ERROR_PARAM_KEY_TITLE, MAIL_ERROR_DESCRIPTION + this.getClass().getName());

                MailDTO mail = new MailDTO();
                mail.setSubject(MAIL_ERROR_DESCRIPTION + this.getClass().getName());
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(email.get().getValor())));
                mail.setTemplate(MAIL_ERROR_TEMPLATE_NOTIFICACION);
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    private void generarMensajeEncuesta(MessageMQDTO message, int diasEncueta) throws RuleBusinessException, BusinessException {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, diasEncueta);
        MessageMQDTO messageEncuesta = new MessageMQDTO(message.getMessage(), new QueueMQDTO(QUEUE_BIENVENIDA_ENCUENTA));
        messageEncuesta.setDateEx(UtilsEnum.instance.limpiarFecha(calendar.getTime()));
        messageEncuesta = messageMQService.create(messageEncuesta);
        LOGGER.info("Mensaje para encuenta creado con id: " + messageEncuesta.getId());
    }
}
