package es.gossan.mq.itx.personalize.avz.masmovil.legacy.listeners;

import java.util.Map;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerAvzMasMovilLegacyRecepcionPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@Deprecated
public class ListenerAvzMasMovilRecepcionPortabilidad extends ListenerAltaLineaPortabilidad {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAvzMasMovilRecepcionPortabilidad.class);

    @Autowired
    protected AbonadosCCService abonadosCCService;

    @Autowired
    public ListenerAvzMasMovilRecepcionPortabilidad(

            @Qualifier("masMovilLegacyConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("masMovilAvzPostCreateLineAbonadoActionImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);

        Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

        try {
            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado == null)
                throw new DataErrorException("No existe el abonado");

            if (abonado.getFecInstalacion() != null)
                throw new DataErrorException("Abonado ya instalado");

            if (abonado.getCodProvision() == null //
                    || abonado.getCodProvision() == ProvisionEnum.MASMOVIL.getValue()) {

                return super.doAction(message);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }
}
