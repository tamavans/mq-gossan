package es.gossan.mq.it.thirdparties.ptv.ftth.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.ftth.PostAltaFtthNuevaAction;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerAltaFtthNueva;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerAltaFtthNuevaPTV")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAltaFtthNuevaPTV extends ListenerAltaFtthNueva {

    @Autowired
    public ListenerAltaFtthNuevaPTV(

            @Qualifier("pTVFtthConnector") FtthAPIConnector ftthAPIConnector,

            PostAltaFtthNuevaAction postAltaFtthNuevaAction) {

        super(ftthAPIConnector, postAltaFtthNuevaAction);
    }

}
