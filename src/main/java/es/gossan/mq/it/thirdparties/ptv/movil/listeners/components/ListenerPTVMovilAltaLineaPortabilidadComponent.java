package es.gossan.mq.it.thirdparties.ptv.movil.listeners.components;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerPTVMovilAltaLineaPortabilidadComponent extends ListenerAltaLineaPortabilidad {

    public ListenerPTVMovilAltaLineaPortabilidadComponent(PhoneAPIConnector servicePhoneConnector,
            PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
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

    @Override
    protected void changeCustomer(AbonadosCCDTO abonado) throws DataErrorException {
        servicePhoneConnector.changeCustomer(abonado.getCliente(), abonado);
    }

    @Override
    protected boolean esOtroTitular(AbonadosCCDTO abonado) {
        String otroTitular = abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR);
        return !StringUtils.isBlank(otroTitular) && UtilsEnum.instance.esConfirmacionPositiva(otroTitular);
    }
}
