package es.gossan.mq.itx.personalize.parlem.paymefy.listeners;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.paymefy.listeners.ListenerPaymefyPagoManual;

/**
 * @deprecated Dado que la funcionalidad utilizada por Parlem se ha transformado en genérica, el listener de Parlem se puede reemplazar por el
 *             listener genérico.
 */
@Deprecated
@Component("listenerPaymefyPagoManualParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPaymefyPagoManualParlem extends ListenerPaymefyPagoManual {

}
