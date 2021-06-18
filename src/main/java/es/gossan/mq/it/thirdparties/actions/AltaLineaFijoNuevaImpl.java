package es.gossan.mq.it.thirdparties.actions;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

@Component("altaLineaFijoNueva")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AltaLineaFijoNuevaImpl extends AltaLineaNuevaImpl {

}
