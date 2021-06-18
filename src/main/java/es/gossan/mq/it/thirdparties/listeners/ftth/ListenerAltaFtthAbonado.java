package es.gossan.mq.it.thirdparties.listeners.ftth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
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
import es.gossan.mq.it.thirdparties.actions.ftth.AltaFtthNueva;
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
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    private DireccionGEService direccionGEService;

    protected FtthAPIConnector serviceFtthConnector;
    protected AbonadoServiceLocator abonadoServiceLocator;
    private AltaFtthNueva altaNueva;

    public ListenerAltaFtthAbonado(FtthAPIConnector serviceFtthonnector, AbonadoServiceLocator abonadoServiceLocator, AltaFtthNueva altaNueva) {
        this.serviceFtthConnector = serviceFtthonnector;
        this.abonadoServiceLocator = abonadoServiceLocator;
        this.altaNueva = altaNueva;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);

            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado != null) {

                configureAttributesAbonado(abonado);
                configureDireccionAbonado(abonado);

                if (!existsService(abonado)) {

                    List<AbonadoServicioCCDTO> serviciosContratados = abonadoServiceLocator.acquireServices(abonado);

                    if (serviciosContratados != null //
                            && !serviciosContratados.isEmpty() //
                            && serviceFtthConnector.hasContractableServices(serviciosContratados)) {

                        ClienteCCDTO cliente = clientesCCService.findById(abonado.getCliente());

                        configureAttributesCliente(cliente);

                        abonado.setCliente(cliente);
                        abonado.setServicios(serviciosContratados);

                        addCustomer(cliente);
                        addService(cliente, abonado);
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

    private void crearMensajeEnColaDeAlta(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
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

            if (org.apache.commons.lang3.StringUtils.isNoneBlank(customerId)) {
                ClienteAtributoCCDTO attrCustomerExternalId = new ClienteAtributoCCDTO(cliente);
                attrCustomerExternalId.setAtributo(new AtributosDTO(atributoCustomerExternalId));
                attrCustomerExternalId.setValue(customerId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                cliente.addAtribute(attrCustomerExternalId);
            }
        }
    }

    private boolean existsService(AbonadosCCDTO abonado) {
        return abonado.getAttributeMap().containsKey(Constantes.Atributos.Ftth.SERVICE_EXTERNAL_ID);
    }

    protected String addService(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        return addService(cliente, abonado, Constantes.Atributos.Ftth.SERVICE_EXTERNAL_ID);
    }

    protected String addService(ClienteCCDTO cliente, AbonadosCCDTO abonado, long atributoServiceExternalId)
            throws DataRuleException, DataErrorException {

        Optional<String> referencia = altaNueva.crear(serviceFtthConnector, cliente, abonado);

        if (referencia.isPresent()) {

            AbonadoAtributoCCDTO attrCustomerExternalId = new AbonadoAtributoCCDTO(abonado);
            attrCustomerExternalId.setAtributo(new AtributosDTO(atributoServiceExternalId));
            attrCustomerExternalId.setValue(referencia.get());
            abonadosAtributosCCService.persistir(attrCustomerExternalId);
            abonado.getAttributeMap().put(atributoServiceExternalId, referencia.get());

            return referencia.get();
        } else {
            throw new DataErrorException("Referencia no presente");
        }
    }
}
