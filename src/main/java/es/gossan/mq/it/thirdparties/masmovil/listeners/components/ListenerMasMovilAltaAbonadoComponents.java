package es.gossan.mq.it.thirdparties.masmovil.listeners.components;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaAbonado;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerMasMovilAltaAbonadoComponents extends ListenerAltaAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerMasMovilAltaAbonadoComponents.class);

    public ListenerMasMovilAltaAbonadoComponents(PhoneAPIConnector servicePhoneConnector, AbonadoServiceLocator abonadoServiceLocator,
            AltaLineaNueva altaLineaMovilNueva, AltaLineaPortabilidad altaLineaMovilPortabilidad) {
        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilPortabilidad);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            abonado = configureAbonado(codAbonado);

            if (abonado.getCodProvision() != null //
                    && abonado.getCodProvision() == ProvisionEnum.MASMOVIL.getValue()) {

                return super.doAction(message);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonado, ex.getMessage());
        }

        return error;
    }

    @Override
    protected ClienteCCDTO configureCliente(Long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = super.configureCliente(codCliente);

        cliente.setTxtEmail("infoportas@avanzafibra.com");

        return cliente;
    }
}