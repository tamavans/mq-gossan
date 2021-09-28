package es.gossan.mq.it.thirdparties.ptv.movil.listeners.components;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaLineaNueva;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerPTVMovilAltaLineaNuevaComponent extends ListenerAltaLineaNueva {

    public ListenerPTVMovilAltaLineaNuevaComponent(PhoneAPIConnector servicePhoneConnector, PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }

    @Override
    protected boolean validaciones(AbonadosCCDTO abonado) throws DataErrorException {
        if (abonado.getCodProvision() != null //
                && abonado.getCodProvision() == ProvisionEnum.PTV_MOVIL.getValue()) {
            return super.validaciones(abonado);
        } else {
            return false;
        }
    }
}
