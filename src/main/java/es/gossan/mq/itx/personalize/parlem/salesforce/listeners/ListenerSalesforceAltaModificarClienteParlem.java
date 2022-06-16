package es.gossan.mq.itx.personalize.parlem.salesforce.listeners;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.itx.personalize.parlem.salesforce.connector.SalesforceParlemConnector;

@Component("listenerSalesforceAltaModificarClienteParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerSalesforceAltaModificarClienteParlem implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerSalesforceAltaModificarClienteParlem.class);

    @Autowired
    @Lazy
    private SalesforceParlemConnector salesforceParlemConnector;
    @Autowired
    private ClientesCCService clientesCCService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codCliente = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_CLIENTE)).longValue();

            ClienteCCDTO cliente = clientesCCService.findById(new ClienteCCDTO(codCliente));

            salesforceParlemConnector.createUpdateCustomerParlem(cliente);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }
}
