package es.gossan.mq.it.thirdparties.ptv.rest.movil.listeners.component;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.ModificarLinea;
import es.gossan.mq.it.thirdparties.listeners.ListenerModificacionAbonado;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerPTVRestMovilModificacionAbonadoComponent extends ListenerModificacionAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPTVRestMovilModificacionAbonadoComponent.class);

    @Autowired
    public ListenerPTVRestMovilModificacionAbonadoComponent(

            PhoneAPIConnector servicePhoneConnector,

            AbonadoServiceLocator abonadoServiceLocator,

            ModificarLinea modificarLinea) {

        super(servicePhoneConnector, abonadoServiceLocator, modificarLinea);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);

            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado == null)
                throw new DataErrorException("No existe el abonado");

            if (abonado.getCodProvision() != null //
                    && abonado.getCodProvision() == ProvisionEnum.PTV_MOVIL.getValue()) {

                return super.doAction(message);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }
}
