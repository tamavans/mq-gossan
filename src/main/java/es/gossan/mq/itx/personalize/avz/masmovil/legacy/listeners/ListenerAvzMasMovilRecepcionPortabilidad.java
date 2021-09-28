package es.gossan.mq.itx.personalize.avz.masmovil.legacy.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerAvzMasMovilLegacyRecepcionPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@Deprecated
public class ListenerAvzMasMovilRecepcionPortabilidad extends ListenerAltaLineaPortabilidad {

    @Autowired
    public ListenerAvzMasMovilRecepcionPortabilidad(

            @Qualifier("masMovilLegacyConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("masMovilAvzPostCreateLineAbonadoActionImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }

    @Override
    protected boolean validaciones(AbonadosCCDTO abonado) throws DataErrorException {
        if (abonado.getCodProvision() == null //
                || abonado.getCodProvision() == ProvisionEnum.MASMOVIL.getValue()) {
            return super.validaciones(abonado);
        } else {
            return false;
        }
    }
}
