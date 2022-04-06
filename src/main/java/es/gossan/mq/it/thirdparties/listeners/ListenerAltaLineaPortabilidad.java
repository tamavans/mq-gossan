package es.gossan.mq.it.thirdparties.listeners;

import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.ExtractMessageException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerAltaLineaPortabilidad implements ActionListener {

    private static final String MAIL_VALUE_ERROR = "Error: ";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_ABONADO = "Abonado: ";
    private static final Logger LOGGER = LogManager.getLogger(ListenerAltaLineaPortabilidad.class);

    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    protected MailService mailService;
    @Autowired
    protected GSParamService gsParamService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    protected PhoneAPIConnector servicePhoneConnector;
    private PostCreateLineAbonadoAction postCreateLineAbonadoAction;

    public ListenerAltaLineaPortabilidad(PhoneAPIConnector servicePhoneConnector, PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        this.servicePhoneConnector = servicePhoneConnector;
        this.postCreateLineAbonadoAction = postCreateLineAbonadoAction;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();
            String idOrden = (String) values.get(ConstantesMQ.AttributesJSON.ID);
            String iccid = (String) values.get(ConstantesMQ.AttributesJSON.ICCID);
            String customerId = (String) values.get(ConstantesMQ.AttributesJSON.REFRENCIA);
            String phone = (String) values.get(ConstantesMQ.AttributesJSON.PHONE);

            abonado = configureAbonado(codAbonado);

            if (validaciones(abonado)) {
                LineInfo lineToSearch = new LineInfo(LineInfo.Action.PORT_LINE);
                lineToSearch.setId(idOrden);
                lineToSearch.setCustomerId(customerId);
                lineToSearch.setIccid(iccid);
                lineToSearch.setPhone(phone);
                Optional<LineInfo> lineInfo = servicePhoneConnector.statusLine(lineToSearch);

                if (lineInfo.isPresent()) {
                    if (lineInfo.get().getStatus().equals(LineInfo.Status.ACTIVE)) {
                        abonado.setTxtTerminal(lineInfo.get().getPhone());
                        abonado.setFechaOperacion(Date.from(lineInfo.get().getPortDate().atStartOfDay(ZoneId.systemDefault()).toInstant()));

                        postCreateLineAbonadoAction.configure(abonado);

                        persistirAtributoEstadoTelefonia(abonado.getId(), ConstantesMQ.Messages.PORTABILIDAD_LINEA_FINALIZADA);

                        servicePhoneConnector.changeCustomer(abonado.getCliente(), abonado);

                        servicePhoneConnector.setRiskLimit(abonado);

                        return error;
                    } else if (lineInfo.get().getStatus().equals(LineInfo.Status.REJECTED)) {

                        postCreateLineAbonadoAction.rejected(abonado, lineInfo.get().getStatusDetail());

                        String messageAtributoEstadoTelefonia;

                        if (StringUtils.isNotBlank(lineInfo.get().getStatusDetail())) {
                            messageAtributoEstadoTelefonia = ConstantesMQ.Messages.PORTABILIDAD_LINEA_RECHAZADA + " - "
                                    + lineInfo.get().getStatusDetail();
                        } else {
                            messageAtributoEstadoTelefonia = ConstantesMQ.Messages.PORTABILIDAD_LINEA_RECHAZADA;
                        }

                        persistirAtributoEstadoTelefonia(abonado.getId(), messageAtributoEstadoTelefonia);

                        sendMail(message, abonado, messageAtributoEstadoTelefonia);

                        return error;
                    }
                }

                relanzarMensaje(error, message);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);

            if (!relanzarMensaje(error, message)) {
                sendMail(message, abonado, ex.getMessage());

                if (abonado != null && abonado.getId() != null) {
                    try {
                        persistirAtributoEstadoTelefonia(abonado.getId(), ExtractMessageException.messages(ex));
                    } catch (Exception e1) {
                        LOGGER.error(e1.getMessage(), e1);
                    }
                }
            }
        }

        return error;
    }

    protected boolean validaciones(AbonadosCCDTO abonado) throws DataErrorException {
        return true;
    }

    private void persistirAtributoEstadoTelefonia(Long codAbonado, String message) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO abonadoAtributo = new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAbonado),
                new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        abonadoAtributo.setName(StringUtils.substring(message, 0, 100));
        abonadosAtributosCCService.persistir(abonadoAtributo);
    }

    private boolean relanzarMensaje(ErrorMQDTO error, MessageMQDTO message) {
        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();
            String idOrden = (String) values.get(ConstantesMQ.AttributesJSON.ID);
            String iccid = (String) values.get(ConstantesMQ.AttributesJSON.ICCID);
            String idCustomer = (String) values.get(ConstantesMQ.AttributesJSON.REFRENCIA);
            int codEjecucion = values.get(ConstantesMQ.AttributesJSON.COD_EJECUCION) == null ? 0
                    : ((Number) values.get(ConstantesMQ.AttributesJSON.COD_EJECUCION)).intValue();
            String phone = (String) values.get(ConstantesMQ.AttributesJSON.PHONE);

            if (error == null)
                codEjecucion = -1;

            if (codEjecucion < 4) {
                Map<String, Object> valuesForMessage = new HashMap<>();
                valuesForMessage.put(ConstantesMQ.AttributesJSON.ID, idOrden);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.ICCID, iccid);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.REFRENCIA, idCustomer);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_EJECUCION, ++codEjecucion);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.PHONE, phone);

                messageMQService.create(
                        new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.LINEA_PORTABILIDAD)));

                return true;
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }

        return false;
    }

    private void sendMail(MessageMQDTO message, AbonadosCCDTO abonado, String txtError) {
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

                values.put(MAIL_VALUE_ERROR, txtError);

                Map<String, Object> params = new HashMap<>();
                params.put("values", values);
                params.put("title", "Error de provisión en " + this.getClass().getName());

                MailDTO mail = new MailDTO();
                mail.setSubject("Error de provisión en " + this.getClass().getName());
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(email.get().getValor())));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    private AbonadosCCDTO configureAbonado(Long codAbonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

        if (abonado == null)
            throw new DataErrorException("No existe el abonado");

        if (abonado.getAtributos() == null)
            abonado.setAtributos(abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId()))));

        abonado.setCliente(configureCliente(abonado.getCliente().getId()));

        return abonado;
    }

    private ClienteCCDTO configureCliente(Long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = clientesCCService.findById(new ClienteCCDTO(codCliente));

        if (cliente.getAtributos() == null)
            cliente.setAtributos(clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId()))));

        return cliente;
    }
}
