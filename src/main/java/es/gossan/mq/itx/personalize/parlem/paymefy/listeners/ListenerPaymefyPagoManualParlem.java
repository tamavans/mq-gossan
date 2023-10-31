package es.gossan.mq.itx.personalize.parlem.paymefy.listeners;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.paymefy.listeners.ListenerPaymefyPagoManual;

@Component("listenerPaymefyPagoManualParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPaymefyPagoManualParlem extends ListenerPaymefyPagoManual {

    @Override
    protected String collectorAlias(FacturaBIDTO factura) throws DataRuleException, DataErrorException {
        return ListenerPaymefyParlemCommon.collectorAlias(factura);
    }
}
