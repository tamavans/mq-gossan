package es.gossan.mq.itx.personalize.avatel.felix.listeners;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerBajaFtthAbonado;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerBajaAbonadoFelixAvatel")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerBajaAbonadoFelixAvatel extends ListenerBajaFtthAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerBajaAbonadoFelixAvatel.class);

    @Autowired
    public ListenerBajaAbonadoFelixAvatel(

            @Qualifier("felixConnector") FtthAPIConnector ftthAPIConnector,

            @Qualifier("abonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator) {

        super(ftthAPIConnector, abonadoServiceLocator);
    }

    @Override
    protected boolean validate(AbonadosCCDTO abonado) throws DataRuleException {
        return true;
    }

    @Override
    protected void unsubscribeSuscription(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        // Avatel pide que se desactive la suscripción en lugar de una baja
        serviceFtthConnector.deactivateSuscription(abonado);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            abonado = configureAbonado(codAbonado);

            if (abonado.getCodProvision() != null//
                    && abonado.getCodProvision() == ProvisionEnum.FELIX.getValue()) {
                return super.doAction(message);
            }

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonado, ex);
        }

        return error;
    }
}
