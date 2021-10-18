package es.gossan.mq.it.thirdparties.listeners.ftth;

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
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.cc.DireccionGEService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

public class ListenerAltaFtthAbonado implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAltaFtthAbonado.class);

    @Autowired
    protected AbonadosCCService abonadosCCService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    protected MessageMQService messageMQService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;
    @Autowired
    protected AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    private DireccionGEService direccionGEService;

    protected FtthAPIConnector serviceFtthConnector;
    protected AbonadoServiceLocator abonadoServiceLocator;

    public ListenerAltaFtthAbonado(FtthAPIConnector serviceFtthonnector, AbonadoServiceLocator abonadoServiceLocator) {
        this.serviceFtthConnector = serviceFtthonnector;
        this.abonadoServiceLocator = abonadoServiceLocator;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);

            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.findById(new AbonadosCCDTO(codAbonado));

            if (abonado != null) {

                configureAttributesAbonado(abonado);
                configureDireccionAbonado(abonado);

                if (validate(abonado)) {

                    List<AbonadoServicioCCDTO> serviciosContratados = searchServiciosContratados(abonado);

                    if (serviciosContratados != null //
                            && !serviciosContratados.isEmpty() //
                            && serviceFtthConnector.hasContractableServices(serviciosContratados)) {

                        ClienteCCDTO cliente = clientesCCService.findById(abonado.getCliente());

                        configureAttributesCliente(cliente);

                        abonado.setCliente(cliente);
                        abonado.setServicios(serviciosContratados);

                        // El cliente dependiendo del proveedor puede ser el propio cliente o el abonado
                        addCustomer(cliente);
                        addCustomer(abonado);

                        if (serviceFtthConnector.existsSuscription(cliente, abonado)) {
                            updateSuscription(cliente, abonado);
                        } else {
                            addSuscription(cliente, abonado);
                        }

                        crearMensajeEnColaDeAlta(abonado);
                    }
                }
            } else {
                error = ErrorMQBuilder.create.from(this.getClass(), "No existe el abonado " + codAbonado);
            }

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    protected Optional<String> addSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        return serviceFtthConnector.createSuscription(cliente, abonado);
    }

    protected Optional<String> updateSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        return serviceFtthConnector.updateSuscription(cliente, abonado);
    }

    private List<AbonadoServicioCCDTO> searchServiciosContratados(AbonadosCCDTO abonado) throws DataErrorException {
        List<AbonadoServicioCCDTO> serviciosContratados = abonadoServiceLocator.acquireServices(abonado);

        /*
         * Asocio a todos los servicios contratado el abonado, en alguna ocasión es necesario tener información sobre el abonado al operar con los
         * servicios contratado.
         */
        for (AbonadoServicioCCDTO abonadoServicioLoop : serviciosContratados) {
            abonadoServicioLoop.setAbonado(abonado);
        }

        return serviciosContratados;
    }

    private void configureDireccionAbonado(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        abonado.setDireccion(direccionGEService.findById(abonado.getDireccion()));
    }

    private void configureAttributesAbonado(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        if (abonado.getAtributos() == null) {
            List<AbonadoAtributoCCDTO> atributos = abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId())));
            abonado.setAtributos(atributos);
        }
    }

    private void configureAttributesCliente(ClienteCCDTO cliente) throws DataErrorException, DataRuleException {
        if (cliente.getAtributos() == null) {
            List<ClienteAtributoCCDTO> atributos = clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId())));
            cliente.setAtributos(atributos);
        }
    }

    protected void crearMensajeEnColaDeAlta(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        Map<String, Object> valuesForMessage = new HashMap<>();

        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, abonado.getId());

        try {
            messageMQService
                    .create(new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.FTTH_NUEVA)));
        } catch (RuleBusinessException e) {
            throw new DataRuleException(e.getMessage());
        } catch (BusinessException e) {
            throw new DataErrorException(e.getMessage());
        }
    }

    protected void addCustomer(ClienteCCDTO cliente) throws DataRuleException, DataErrorException {
        addCustomer(cliente, Constantes.Atributos.Ftth.CUSTOMER_EXTERNAL_ID);
    }

    protected void addCustomer(ClienteCCDTO cliente, long atributoCustomerExternalId) throws DataRuleException, DataErrorException {
        String customerId = null;
        Optional<ClienteAtributoCCDTO> attribute = cliente.getAttribute(atributoCustomerExternalId);

        if (!attribute.isPresent()) {

            Optional<String> optionalCustomerId = serviceFtthConnector.getCustomerId(cliente);

            if (optionalCustomerId.isPresent()) {
                customerId = optionalCustomerId.get();
            } else {
                customerId = serviceFtthConnector.createCustomer(cliente);
            }

            if (StringUtils.isNoneBlank(customerId)) {
                ClienteAtributoCCDTO attrCustomerExternalId = new ClienteAtributoCCDTO(cliente);
                attrCustomerExternalId.setAtributo(new AtributosDTO(atributoCustomerExternalId));
                attrCustomerExternalId.setValue(customerId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                cliente.addAtribute(attrCustomerExternalId);
            }
        }
    }

    protected void addCustomer(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        addCustomer(abonado, Constantes.Atributos.Ftth.CUSTOMER_EXTERNAL_ID);
    }

    protected void addCustomer(AbonadosCCDTO abonado, long atributoCustomerExternalId) throws DataRuleException, DataErrorException {
        String customerId = null;

        if (abonado.getAttributeMap().get(atributoCustomerExternalId) == null) {

            Optional<String> optionalCustomerId = serviceFtthConnector.getCustomerId(abonado);

            if (optionalCustomerId.isPresent()) {
                customerId = optionalCustomerId.get();
            } else {
                customerId = serviceFtthConnector.createCustomer(abonado);
            }

            if (StringUtils.isNoneBlank(customerId)) {
                AbonadoAtributoCCDTO attrCustomerExternalId = new AbonadoAtributoCCDTO(abonado);
                attrCustomerExternalId.setAtributo(new AtributosDTO(atributoCustomerExternalId));
                attrCustomerExternalId.setValue(customerId);
                abonadosAtributosCCService.persistir(attrCustomerExternalId);
                abonado.getAttributeMap().put(atributoCustomerExternalId, customerId);
            }
        }
    }

    protected boolean validate(AbonadosCCDTO abonado) throws DataRuleException {
        return !abonado.getAttributeMap().containsKey(Constantes.Atributos.Ftth.SERVICE_EXTERNAL_ID);
    }
}
