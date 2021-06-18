package es.gossan.mq.it.thirdparties.masmovil.legacy.actions;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class MasMovilLegacyAbonadoLocatorServiceRequiredOptionalImpl implements MasMovilAbonadoServiceLocator {

    @Autowired
    private AbonadosCCService abonadosCCService;

    @Override
    public List<AbonadoServicioCCDTO> acquireServices(AbonadosCCDTO abonado) throws DataErrorException {
        return abonadosCCService.serviciosVigentesObligatoriosYOpcionales(abonado);
    }

}
