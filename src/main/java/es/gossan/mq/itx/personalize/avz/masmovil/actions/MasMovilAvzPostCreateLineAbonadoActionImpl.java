package es.gossan.mq.itx.personalize.avz.masmovil.actions;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.itx.personalize.avz.actions.AvzPostCreateLineAbonadoActionImpl;

@Component("masMovilAvzPostCreateLineAbonadoActionImpl")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class MasMovilAvzPostCreateLineAbonadoActionImpl extends AvzPostCreateLineAbonadoActionImpl {

    @Autowired
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;

    @Override
    protected boolean hasServicioContratable(long codServicio) throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioMasMovilPRDTO>> serviciosContratables = serviciosContratablesMasMovil.serviciosDisponibles();

        return serviciosContratables != null && !serviciosContratables.isEmpty() && serviciosContratables.containsKey(codServicio);
    }
}
