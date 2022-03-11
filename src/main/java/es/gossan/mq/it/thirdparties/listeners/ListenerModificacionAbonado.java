package es.gossan.mq.it.thirdparties.listeners;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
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
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.ModificarLinea;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerModificacionAbonado implements ActionListener {

    private static final String MAIL_VALUE_ERROR = "Error: ";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_ABONADO = "Abonado: ";
    private static final Logger LOGGER = LogManager.getLogger(ListenerModificacionAbonado.class);

    @Autowired
    protected AbonadosCCService abonadosCCService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    protected MessageMQService messageMQService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    protected MailService mailService;
    @Autowired
    protected GSParamService gsParamService;

    protected PhoneAPIConnector servicePhoneConnector;
    protected AbonadoServiceLocator abonadoServiceLocator;
    private ModificarLinea modificarLinea;

    public ListenerModificacionAbonado(PhoneAPIConnector servicePhoneConnector, AbonadoServiceLocator abonadoServiceLocator,
            ModificarLinea modificarLinea) {
        this.servicePhoneConnector = servicePhoneConnector;
        this.abonadoServiceLocator = abonadoServiceLocator;
        this.modificarLinea = modificarLinea;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado == null)
                throw new DataErrorException("No existe el abonado: " + codAbonado);

            configureAttributesAbonado(abonado);

            List<AbonadoServicioCCDTO> serviciosContratados = abonadoServiceLocator.acquireServices(abonado);

            if (serviciosContratados == null || serviciosContratados.isEmpty())
                throw new DataRuleException("El abonado no tiene servicios");

            if (!servicePhoneConnector.hasContractableServices(serviciosContratados))
                throw new DataRuleException("El abonado no tiene servicios provisionables");

            ClienteCCDTO cliente = clientesCCService.findById(abonado.getCliente());

            configureAttributesCliente(cliente);

            abonado.setCliente(cliente);
            abonado.setServicios(serviciosContratados);

            if (existsLine(cliente, abonado)) {
                modificarLinea.actualizar(servicePhoneConnector, cliente, abonado);

                if (tieneServicioAFuturo(abonado))
                    relanzarMensaje(abonado);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonado, ex);
        }

        return error;
    }

    protected void configureAttributesAbonado(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        if (abonado.getAtributos() == null) {
            abonado.setAtributos(abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId()))));
        }
    }

    protected void configureAttributesCliente(ClienteCCDTO cliente) throws DataErrorException, DataRuleException {
        if (cliente.getAtributos() == null) {
            cliente.setAtributos(clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId()))));
        }
    }

    private boolean existsLine(ClienteCCDTO customer, AbonadosCCDTO abonado) throws DataErrorException {
        return UtilsEnum.instance.esTelefono(abonado.getTxtTerminal()) && servicePhoneConnector.existsLine(customer, abonado.getTxtTerminal());
    }

    private void relanzarMensaje(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        Map<String, Object> valuesForMessage = new HashMap<>();
        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, abonado.getId());

        try {
            messageMQService.create(
                    new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.EDITAR_ABONADO_DIARIA)));
        } catch (RuleBusinessException e) {
            throw new DataRuleException(e.getMessage());
        } catch (BusinessException e) {
            throw new DataErrorException(e.getMessage());
        }
    }

    private boolean tieneServicioAFuturo(AbonadosCCDTO abonado) {
        Date now = UtilsEnum.instance.limpiarFecha(Calendar.getInstance().getTime());

        for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
            if (UtilsEnum.instance.limpiarFecha(abonadoServicioLoop.getFecDesde()).compareTo(now) > 0) {
                return true;
            }
        }

        return false;
    }

    private void sendMail(MessageMQDTO message, AbonadosCCDTO abonado, Exception e) {
        try {
            Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION);
            if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {

                Map<String, Object> values = new HashMap<>();

                values.put(MAIL_VALUE_MENSAJE_ID, message.getId());

                if (abonado != null) {
                    values.put(MAIL_VALUE_ABONADO, abonado.getTxtTerminal());
                } else {
                    values.put(MAIL_VALUE_ABONADO, "No disponible");
                }

                values.put(MAIL_VALUE_ERROR, e.getMessage());

                Map<String, Object> params = new HashMap<>();
                params.put("values", values);
                params.put("title", "Error al modificar los servicios provisionados en " + this.getClass().getName());

                MailDTO mail = new MailDTO();
                mail.setSubject("Error al modificar los servicios provisionados en " + this.getClass().getName());
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(email.get().getValor())));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }
}
