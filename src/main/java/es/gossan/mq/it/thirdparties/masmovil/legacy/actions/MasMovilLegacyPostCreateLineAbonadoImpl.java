package es.gossan.mq.it.thirdparties.masmovil.legacy.actions;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class MasMovilLegacyPostCreateLineAbonadoImpl implements MasMovilPostCreateLineAbonadoAction {

    @Autowired
    private AbonadosCCService abonadosCCService;

    @Override
    public void configure(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {

        AbonadosCCDTO entity = abonadosCCService.findById(abonado);

        if (!StringUtils.isBlank(abonado.getTxtTerminal())) {
            entity.setTxtTerminal(abonado.getTxtTerminal());
        }

        if (!StringUtils.isBlank(abonado.getTxtAlias())) {
            entity.setTxtAlias(abonado.getTxtAlias());
        }

        if (entity.getFecInstalacion() == null) {
            entity.setFecInstalacion(abonado.getFechaOperacion());
        }

        abonadosCCService.modify(abonado);
    }

}
