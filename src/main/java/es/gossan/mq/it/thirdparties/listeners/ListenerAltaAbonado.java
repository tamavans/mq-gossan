package es.gossan.mq.it.thirdparties.listeners;

import java.util.Arrays;
import java.util.Calendar;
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
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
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
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.RelaunchMessageException;
import es.gossan.mq.it.data.ge.PaisGEService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerAltaAbonado implements ActionListener {

    private static final int TRATAR_RELAUNCH_MESSAGE_EXCEPTION_NUMERO_REINTENTOS = 10;
    private static final String MAIL_VALUE_ERROR = "Error: ";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_ABONADO = "Abonado: ";
    private static final Logger LOGGER = LogManager.getLogger(ListenerAltaAbonado.class);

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
    @Autowired
    private PaisGEService paisGEService;

    protected PhoneAPIConnector servicePhoneConnector;
    protected AbonadoServiceLocator abonadoServiceLocator;
    private AltaLineaNueva altaLineaNueva;
    private AltaLineaPortabilidad altaLineaPortabilidad;

    public ListenerAltaAbonado(PhoneAPIConnector servicePhoneConnector, AbonadoServiceLocator abonadoServiceLocator, AltaLineaNueva altaLineaNueva,
            AltaLineaPortabilidad altaLineaPortabilidad) {
        this.servicePhoneConnector = servicePhoneConnector;
        this.abonadoServiceLocator = abonadoServiceLocator;
        this.altaLineaNueva = altaLineaNueva;
        this.altaLineaPortabilidad = altaLineaPortabilidad;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            abonado = configureAbonado(codAbonado);

            if (puedoProcesar(abonado)) {

                if (abonado.getServicios() == null || abonado.getServicios().isEmpty())
                    throw new DataRuleException("El abonado no tiene servicios");

                if (!servicePhoneConnector.hasContractableServices(abonado.getServicios()))
                    throw new DataRuleException("El abonado no tiene servicios provisionables");

                String idCustomer = addCustomer(abonado.getCliente());

                if (!existsLine(abonado.getCliente(), abonado)) {
                    if (UtilsEnum.instance.esTelefono(abonado.getTxtTerminal())) {

                        if (esOtroTitular(abonado)) {
                            idCustomer = addCustomerOtroTitular(abonado);
                        }

                        Optional<String> idOrder = altaLineaPortabilidad.crear(servicePhoneConnector, abonado.getCliente(), abonado);
                        crearMensajeEnColaDePortabilidad(abonado, idCustomer, idOrder.orElse(StringUtils.EMPTY));
                    } else {
                        Optional<String> idOrder = altaLineaNueva.crear(servicePhoneConnector, abonado.getCliente(), abonado);
                        crearMensajeEnColaDeAlta(abonado, idCustomer, idOrder.orElse(StringUtils.EMPTY));
                    }

                    persistirAtributoEstadoTelefonia(abonado.getId(), ConstantesMQ.Messages.EN_CURSO);
                }
            }
        } catch (RelaunchMessageException e) {
            error = tratarRelaunchMessageException(message, abonado, e);
        } catch (Exception e) {
            error = tratarException(message, abonado, e);
        }

        return error;
    }

    private boolean existsLine(ClienteCCDTO customer, AbonadosCCDTO abonado) throws DataErrorException {
        return UtilsEnum.instance.esTelefono(abonado.getTxtTerminal()) && servicePhoneConnector.existsLine(customer, abonado.getTxtTerminal());
    }

    private void crearMensajeEnColaDeAlta(AbonadosCCDTO abonado, String idCustomer, String idOrder) throws DataErrorException, DataRuleException {
        Map<String, Object> valuesForMessage = new HashMap<>();
        valuesForMessage.put(ConstantesMQ.AttributesJSON.REFRENCIA, idCustomer);
        valuesForMessage.put(ConstantesMQ.AttributesJSON.ICCID, abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, abonado.getId());
        valuesForMessage.put(ConstantesMQ.AttributesJSON.ID, idOrder);

        try {
            messageMQService
                    .create(new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.LINEA_NUEVA)));
        } catch (RuleBusinessException e) {
            throw new DataRuleException(e.getMessage());
        } catch (BusinessException e) {
            throw new DataErrorException(e.getMessage());
        }
    }

    private void crearMensajeEnColaDePortabilidad(AbonadosCCDTO abonado, String idCustomer, String idOrder)
            throws DataErrorException, DataRuleException {
        Map<String, Object> valuesForMessage = new HashMap<>();
        valuesForMessage.put(ConstantesMQ.AttributesJSON.REFRENCIA, idCustomer);
        valuesForMessage.put(ConstantesMQ.AttributesJSON.ICCID, abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, abonado.getId());
        valuesForMessage.put(ConstantesMQ.AttributesJSON.ID, idOrder);
        valuesForMessage.put(ConstantesMQ.AttributesJSON.PHONE, abonado.getTxtTerminal());

        try {
            messageMQService.create(
                    new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.LINEA_PORTABILIDAD)));
        } catch (RuleBusinessException e) {
            throw new DataRuleException(e.getMessage());
        } catch (BusinessException e) {
            throw new DataErrorException(e.getMessage());
        }
    }

    protected String addCustomer(ClienteCCDTO customer) throws DataErrorException {
        String idCustomer = null;

        Optional<String> locatedExternalId = servicePhoneConnector.getCustomerId(customer);
        if (locatedExternalId.isPresent()) {
            idCustomer = locatedExternalId.get();
        } else {
            idCustomer = servicePhoneConnector.createCustomer(customer);
        }

        return idCustomer;
    }

    protected boolean esOtroTitular(AbonadosCCDTO abonado) {
        return false;
    }

    protected ClienteCCDTO otroTitularToCliente(AbonadosCCDTO abonado) throws DataErrorException {
        return null;
    }

    private boolean puedoProcesar(AbonadosCCDTO abonado) {
        if (!abonado.getAttributeMap().containsKey(Constantes.Atributos.Telefonia.ESTADO_PROCESO)
                || abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO) == null)
            return true;

        return !abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO).equals(ConstantesMQ.Messages.EN_CURSO)
                && !abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO)
                        .equals(ConstantesMQ.Messages.PORTABILIDAD_LINEA_FINALIZADA)
                && !abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO).equals(ConstantesMQ.Messages.ALTA_LINEA_FINALIZADA);
    }

    protected void sendMail(MessageMQDTO message, AbonadosCCDTO abonado, String txtError) {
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

    protected AbonadosCCDTO configureAbonado(Long codAbonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

        if (abonado == null)
            throw new DataErrorException("No existe el abonado");

        if (abonado.getAtributos() == null)
            abonado.setAtributos(abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId()))));

        abonado.setCliente(configureCliente(abonado.getCliente().getId()));
        abonado.setServicios(abonadoServiceLocator.acquireServices(abonado));

        return abonado;
    }

    protected ClienteCCDTO configureCliente(Long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = clientesCCService.findById(new ClienteCCDTO(codCliente));

        if (cliente.getAtributos() == null)
            cliente.setAtributos(clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId()))));

        if (cliente.getNacionalidad() != null) {
            cliente.setNacionalidad(paisGEService.findById(cliente.getNacionalidad()));
        } else {
            if (TipoIdentificacionEnum.inverse(cliente.getTipoIdentificador().getId()).equals(TipoIdentificacionEnum.NIF)
                    || TipoIdentificacionEnum.inverse(cliente.getTipoIdentificador().getId()).equals(TipoIdentificacionEnum.CIF)
                    || TipoIdentificacionEnum.inverse(cliente.getTipoIdentificador().getId()).equals(TipoIdentificacionEnum.DNI)) {
                cliente.setNacionalidad(paisGEService.findById(new PaisGEDTO(Constantes.Direcciones.PAIS_ESP)));
            } else {
                throw new DataRuleException(String.format("El cliente %d no tiene informada la nacionalidad.", cliente.getId()));
            }
        }

        if (StringUtils.isBlank(cliente.getNacionalidad().getCodIso())) {
            throw new DataRuleException(String.format("El país %s no tiene informado el código ISO.", cliente.getNacionalidad().getName()));
        }

        return cliente;
    }

    protected String addCustomerOtroTitular(AbonadosCCDTO abonado) throws DataErrorException {
        return StringUtils.EMPTY;
    }

    private void persistirAtributoEstadoTelefonia(Long codAbonado, String message) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO abonadoAtributo = new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAbonado),
                new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        abonadoAtributo.setName(StringUtils.substring(message, 0, 100));
        abonadosAtributosCCService.persistir(abonadoAtributo);
    }

    private ErrorMQDTO tratarRelaunchMessageException(MessageMQDTO message, AbonadosCCDTO abonado, RelaunchMessageException e) {
        ErrorMQDTO error = null;
        try {
            String atributoEstadoTelefoniaValue;

            if (message.getCodEx() < TRATAR_RELAUNCH_MESSAGE_EXCEPTION_NUMERO_REINTENTOS) {
                Calendar calendar = Calendar.getInstance();
                calendar.add(Calendar.MINUTE, e.getMinutes());

                message.setRelaunch(true);
                message.setRelaunchDate(calendar.getTime());

                atributoEstadoTelefoniaValue = String.format("%s Se reintenta en %d minutos.", e.getMessage(), e.getMinutes());
            } else {
                atributoEstadoTelefoniaValue = String.format("%s Número de reintento excedidos.", e.getMessage());

                sendMail(message, abonado, atributoEstadoTelefoniaValue);

                LOGGER.error(e.getMessage(), e);
            }

            error = ErrorMQBuilder.create.from(this.getClass(), atributoEstadoTelefoniaValue);

            persistirAtributoEstadoTelefonia(abonado.getId(), atributoEstadoTelefoniaValue);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }

        return error;
    }

    private ErrorMQDTO tratarException(MessageMQDTO message, AbonadosCCDTO abonado, Exception e) {
        ErrorMQDTO error = null;
        try {
            sendMail(message, abonado, e.getMessage());

            LOGGER.error(e.getMessage(), e);

            error = ErrorMQBuilder.create.from(this.getClass(), e);

            persistirAtributoEstadoTelefonia(abonado.getId(), String.format("Error: %s", e.getMessage()));
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }

        return error;
    }
}
