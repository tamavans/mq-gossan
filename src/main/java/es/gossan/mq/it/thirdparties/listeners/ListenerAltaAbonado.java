package es.gossan.mq.it.thirdparties.listeners;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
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
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerAltaAbonado implements ActionListener {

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

            if (!procesoEnCurso(abonado) //
                    && abonado.getServicios() != null //
                    && !abonado.getServicios().isEmpty() //
                    && servicePhoneConnector.hasContractableServices(abonado.getServicios())) {

                String idCustomer = addCustomer(abonado.getCliente());

                if (esOtroElTitularDeLinea(abonado)) {
                    ClienteCCDTO cliente = otroTitularToCliente(abonado);
                    idCustomer = addCustomer(cliente);
                    abonado.setCliente(cliente);
                }

                if (!existsLine(abonado.getCliente(), abonado)) {
                    if (UtilsEnum.instance.esTelefono(abonado.getTxtTerminal())) {
                        Optional<String> idOrder = altaLineaPortabilidad.crear(servicePhoneConnector, abonado.getCliente(), abonado);
                        crearMensajeEnColaDePortabilidad(abonado, idCustomer, idOrder.orElse(StringUtils.EMPTY));
                    } else {
                        Optional<String> idOrder = altaLineaNueva.crear(servicePhoneConnector, abonado.getCliente(), abonado);
                        crearMensajeEnColaDeAlta(abonado, idCustomer, idOrder.orElse(StringUtils.EMPTY));
                    }
                }
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonado, ex);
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

    private String addCustomer(ClienteCCDTO customer) throws DataErrorException {
        String idCustomer = null;

        Optional<String> locatedExternalId = servicePhoneConnector.getCustomerId(customer);
        if (locatedExternalId.isPresent()) {
            idCustomer = locatedExternalId.get();
        } else {
            idCustomer = servicePhoneConnector.createCustomer(customer);
        }

        return idCustomer;
    }

    private TipoIdentificadorCCDTO txtToTipoIdentificadorFiscal(String txt) throws DataErrorException {
        if (txt.equalsIgnoreCase("CIF")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.CIF.getValue(), "CIF");
        } else if (txt.equalsIgnoreCase("DNI")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), "DNI");
        } else if (txt.equalsIgnoreCase("NIE")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.NIE.getValue(), "NIE");
        } else if (txt.equalsIgnoreCase("NIF")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.NIF.getValue(), "NIF");
        } else if (txt.equalsIgnoreCase("PAS")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.PASAPORTE.getValue(), "PAS");
        } else {
            throw new DataErrorException("Identificador fiscal " + txt + " no válido");
        }
    }

    private boolean esOtroElTitularDeLinea(AbonadosCCDTO abonado) {
        String otroTitular = abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR);
        return !StringUtils.isBlank(otroTitular) && UtilsEnum.instance.esConfirmacionPositiva(otroTitular);
    }

    private ClienteCCDTO otroTitularToCliente(AbonadosCCDTO abonado) throws DataErrorException {
        ClienteCCDTO cliente = new ClienteCCDTO();
        cliente.setTxtIndfiscal(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_ID));
        cliente.setTipoIdentificador(
                txtToTipoIdentificadorFiscal(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_TIPO)));
        cliente.setNacionalidad(null);
        cliente.setTxtNombre(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NOMBRE));
        cliente.setTxtApellido(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_PRIMER_APELLIDO));
        cliente.setTxtLastApellido(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_SEGUNDO_APELLIDO));

        return cliente;
    }

    private boolean procesoEnCurso(AbonadosCCDTO abonado) {
        if (!abonado.getAttributeMap().containsKey(Constantes.Atributos.Telefonia.ESTADO_PROCESO)
                || abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO) == null)
            return false;

        return abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO).equals(ConstantesMQ.Messages.EN_CURSO);
    }

    protected void sendMail(MessageMQDTO message, AbonadosCCDTO abonado, Exception e) {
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

    private ClienteCCDTO configureCliente(Long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = clientesCCService.findById(new ClienteCCDTO(codCliente));

        if (cliente.getAtributos() == null)
            cliente.setAtributos(clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId()))));

        return cliente;
    }
}
