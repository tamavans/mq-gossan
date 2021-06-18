package es.gossan.mq.it.thirdparties.lleidanet.listeners;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.EstadosDocumentoEnum;
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.validate.EmailValidator;
import es.gossan.it.lleidanet.model.Constantes;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.service.SignatureAPIService;

@Component("listenerNotificationSignatureNoSignedLleidaNet")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerNotificationSignatureNoSignedLleidaNet implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerNotificationSignatureNoSignedLleidaNet.class);

    private static final String TEMPLATE_MAIL_NOTIFICACION_FIRMA_NO_FIRMADA = "notificacion_firma_no_firmada.vm";
    private static final String PRE_EXTERNAL_ID = "lleidaNet_";

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private MailService mailService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private GestionDocumentalCCService gestionDocumentalCCService;
    @Autowired
    @Qualifier("lleidaNetConnector")
    @Lazy
    private SignatureAPIService signatureAPIService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            Optional<ParamGSDTO> param = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_NOTIFICACION_FIRMA_NO_FIRMADA_SEGUNDOS_DELAY);

            if (!param.isPresent())
                return null;

            Map<String, ?> values = MessageTransform.instance.toMap(message);

            Date dateEx = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.mmm'Z'").parse(values.get(ConstantesMQ.AttributesJSON.DATE_EX).toString());

            if ((new GregorianCalendar()).getTime().compareTo(addDateSegundos(dateEx, Integer.parseInt(param.get().getValor()))) >= 0) {

                String reference = values.get(ConstantesMQ.AttributesJSON.REFRENCIA).toString();

                if (!signatureAPIService.getStatus(reference).equalsIgnoreCase(Constantes.Signature.Status.SIGNED)) {
                    sendNotification(reference);
                }
            } else {
                relanzarMensaje(message);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    public Date addDateSegundos(Date fec, int segundos) {
        GregorianCalendar gc = new GregorianCalendar();
        gc.setTime(fec);
        gc.setTimeZone(TimeZone.getDefault());
        gc.set(GregorianCalendar.SECOND, gc.get(GregorianCalendar.SECOND) + segundos);
        return gc.getTime();
    }

    private void relanzarMensaje(MessageMQDTO message) {
        try {
            messageMQService
                    .create(new MessageMQDTO(message.getMessage(), new QueueMQDTO(ConstantesMQ.Queues.LLEIDA_NET_NOTIFICATION_SIGNATURE_NOT_SIGNED)));
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    public void sendNotification(String reference) {
        try {
            Optional<ParamGSDTO> param = null;
            String asunto = null;
            String mails = null;
            String urlClienteGossan = null;
            MailDTO mail = new MailDTO();
            Map<String, String> params = new HashMap<>();

            // Si no existe el parámetro con los mail de destino consideramos que no se quiere utilizar la funcionalidad
            param = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_NOTIFICACION_FIRMA_NO_FIRMADA_MAILS);
            if (param.isPresent()) {
                mails = param.get().getValor();
            } else {
                return;
            }

            param = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_NOTIFICACION_FIRMA_NO_FIRMADA_ASUNTO);
            if (param.isPresent()) {
                asunto = param.get().getValor();
            } else {
                LOGGER.info("Falta el parámetro NOTIFICACION_PAGO_RECIBIDO_TPV_ASUNTO");
            }

            param = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_NOTIFICACION_FIRMA_NO_FIRMADA_URL_CLIENTE_GOSSAN);
            if (param.isPresent()) {
                urlClienteGossan = param.get().getValor();
            } else {
                LOGGER.info("Falta el parámetro NOTIFICACION_PAGO_RECIBIDO_TPV_URL_CLIENTE_GOSSAN");
            }

            mail.setSubject(asunto);
            mail.setTemplate(TEMPLATE_MAIL_NOTIFICACION_FIRMA_NO_FIRMADA);
            mail.setMails(new ArrayList<>());

            for (String m : StringUtils.split(StringUtils.replace(mails, ",", ";"), ";")) {
                if (EmailValidator.instance.validarMail(m)) {
                    mail.getMails().add(m);
                }
            }

            if (!mail.getMails().isEmpty()) {
                GestionDocumentalCCDTO gestionDocumental = new GestionDocumentalCCDTO();

                gestionDocumental.setExternalId(PRE_EXTERNAL_ID + reference);
                gestionDocumental.setIndEstado(EstadosDocumentoEnum.ACTIVO.getValor());

                List<GestionDocumentalCCDTO> gestionDocumentalList = gestionDocumentalCCService.find(gestionDocumental);

                if (gestionDocumentalList.isEmpty()) {
                    gestionDocumental.setExternalId(PRE_EXTERNAL_ID + reference);
                    gestionDocumental.setIndEstado(EstadosDocumentoEnum.PDTE_DOCUMENTO.getValor());

                    gestionDocumentalList = gestionDocumentalCCService.find(gestionDocumental);
                }

                if (gestionDocumentalList.isEmpty()) {
                    gestionDocumental.setExternalId(PRE_EXTERNAL_ID + reference);
                    gestionDocumental.setIndEstado(EstadosDocumentoEnum.ELIMINADO.getValor());

                    gestionDocumentalList = gestionDocumentalCCService.find(gestionDocumental);
                }

                if (!gestionDocumentalList.isEmpty()) {

                    ClienteCCDTO cliente = clientesCCService.findById(new ClienteCCDTO(gestionDocumentalList.get(0).getCodCliente()));

                    params.put("codCliente", cliente.getId().toString());
                    params.put("cliente", cliente.getName());
                    params.put("email", StringUtils.isBlank(cliente.getTxtEmail()) ? "" : cliente.getTxtEmail());
                    params.put("telefono1", StringUtils.isBlank(cliente.getTxtNumtelf1()) ? "" : cliente.getTxtNumtelf1());
                    params.put("telefono2", StringUtils.isBlank(cliente.getTxtNumtelf2()) ? "" : cliente.getTxtNumtelf2());
                    params.put("urlCliente", new StringBuilder(urlClienteGossan).append(cliente.getId()).toString());

                    mail.setParamsTemplate(params);

                    mailService.send(mail);
                } else {
                    LOGGER.info("No se ha encontrado la referencia " + reference);
                }
            }
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }
}
