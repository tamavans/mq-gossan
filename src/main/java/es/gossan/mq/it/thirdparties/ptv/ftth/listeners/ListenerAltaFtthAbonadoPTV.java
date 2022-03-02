package es.gossan.mq.it.thirdparties.ptv.ftth.listeners;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.ExtractMessageException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerAltaFtthAbonado;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerAltaFtthAbonadoPTV")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAltaFtthAbonadoPTV extends ListenerAltaFtthAbonado {

    @Autowired
    public ListenerAltaFtthAbonadoPTV(

            @Qualifier("pTVFtthConnector") FtthAPIConnector ftthAPIConnector,

            @Qualifier("abonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator) {

        super(ftthAPIConnector, abonadoServiceLocator);
    }

    @Override
    protected void addCustomer(AbonadosCCDTO abonado, long atributoCustomerExternalId) throws DataRuleException, DataErrorException {
        String customerId = null;
        Optional<ClienteAtributoCCDTO> attribute = abonado.getCliente().getAttribute(atributoCustomerExternalId);

        if (!attribute.isPresent()) {

            Optional<String> optionalCustomerId = serviceFtthConnector.getCustomerId(abonado);

            if (optionalCustomerId.isPresent()) {
                customerId = optionalCustomerId.get();
            } else {
                customerId = serviceFtthConnector.createCustomer(abonado);
            }

            if (StringUtils.isNoneBlank(customerId)) {
                ClienteAtributoCCDTO attrCustomerExternalId = new ClienteAtributoCCDTO(abonado.getCliente());
                attrCustomerExternalId.setAtributo(new AtributosDTO(atributoCustomerExternalId));
                attrCustomerExternalId.setValue(customerId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                abonado.getCliente().addAtribute(attrCustomerExternalId);
            }
        }
    }

    @Override
    protected Optional<String> addSuscription(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        validarAddSuscription(abonado);

        Optional<String> referencia = Optional.empty();

        try {
            referencia = super.addSuscription(abonado);

            if (!referencia.isPresent()) {
                throw new DataErrorException("Referencia alta de servicio no presente");
            }

            crearAtributoExternalServiceId(abonado, referencia.get());
            crearAtributoEstado(abonado, ConstantesMQ.Messages.EN_CURSO);
        } catch (DataRuleException e) {
            crearAtributoEstado(abonado, "Error " + ExtractMessageException.messages(e));
            throw e;
        } catch (Exception e) {
            crearAtributoEstado(abonado, "Error " + e.getMessage());
            throw e;
        }

        return referencia;
    }

    protected void validarAddSuscription(AbonadosCCDTO abonado) throws DataRuleException {
        // Por defecto no hacemos nada
    }

    private void crearAtributo(AbonadosCCDTO abonado, long codAtributo, String value) throws DataRuleException, DataErrorException {
        AbonadoAtributoCCDTO abonadoAtributo = new AbonadoAtributoCCDTO(abonado, new AtributosDTO(codAtributo));
        abonadoAtributo.setName(value);
        abonadosAtributosCCService.persistir(abonadoAtributo);
        abonado.getAttributeMap().put(codAtributo, value);
    }

    private void crearAtributoEstado(AbonadosCCDTO abonado, String estado) throws DataErrorException, DataRuleException {
        crearAtributo(abonado, Constantes.Atributos.Telefonia.ESTADO_PROCESO, StringUtils.substring(estado, 0, 100));
    }

    private void crearAtributoExternalServiceId(AbonadosCCDTO abonado, String externalServiceId) throws DataErrorException, DataRuleException {
        crearAtributo(abonado, Constantes.Atributos.Ftth.SERVICE_EXTERNAL_ID, externalServiceId);
    }
}
