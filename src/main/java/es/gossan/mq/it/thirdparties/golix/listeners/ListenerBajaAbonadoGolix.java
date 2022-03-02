package es.gossan.mq.it.thirdparties.golix.listeners;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.GolixProcessStatusEnum;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.messages.MessageAbonadoDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.ExtractMessageException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerBajaFtthAbonado;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerBajaAbonadoGolix")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerBajaAbonadoGolix extends ListenerBajaFtthAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerBajaAbonadoGolix.class);

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    public ListenerBajaAbonadoGolix(

            @Qualifier("golixConnector") FtthAPIConnector ftthAPIConnector,

            @Qualifier("abonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator) {

        super(ftthAPIConnector, abonadoServiceLocator);
    }

    @Override
    protected boolean validate(AbonadosCCDTO abonado) throws DataRuleException {
        if (abonado.getCodProvision() == null || abonado.getCodProvision() != ProvisionEnum.GOLIX.getValue())
            return false;

        if (abonado.getAbonadoGolix() == null)
            throw new DataRuleException("El abonado no tiene configurado los parámetros para Golix");

        return abonado.getAbonadoGolix().isBprovide();
    }

    @Override
    protected void unsubscribeSuscription(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        try {
            super.unsubscribeSuscription(abonado);

            AbonadosCCDTO abonadoModify = abonadosCCService.findByIdWithDependencies(abonado);
            abonadoModify.getAbonadoGolix().setBprovide(false);
            abonadoModify.getAbonadoGolix().setProcessStatus(GolixProcessStatusEnum.OK.getValue());
            abonadoModify.getAbonadoGolix().setProcessStatusDetail(null);
            abonadoModify.setPropagateMQ(false);
            abonadosCCService.modify(abonadoModify);
        } catch (DataRuleException e) {
            updateProcessStatus(abonado, GolixProcessStatusEnum.ERROR, "Error " + ExtractMessageException.messages(e));
            throw e;
        } catch (Exception e) {
            updateProcessStatus(abonado, GolixProcessStatusEnum.ERROR, "Error " + e.getMessage());
            throw e;
        }
    }

    private void updateProcessStatus(AbonadosCCDTO abonado, GolixProcessStatusEnum status, String statusDetail)
            throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonadoModify = abonadosCCService.findByIdWithDependencies(abonado);
        abonadoModify.getAbonadoGolix().setProcessStatus(status.getValue());
        abonadoModify.getAbonadoGolix().setProcessStatusDetail(statusDetail);
        abonadoModify.setPropagateMQ(false);
        abonadosCCService.modify(abonadoModify);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            abonado = configureAbonado(codAbonado);

            if (abonado.getCodProvision() != null) {
                if (abonado.getCodProvision() == ProvisionEnum.GOLIX.getValue()) {
                    return super.doAction(message);
                } else if (abonado.getCodProvision() == ProvisionEnum.GOLIX_VOIP.getValue()) {
                    if (abonado.getCodAbonadoPadre() == null) {
                        return super.doAction(message);
                    } else {
                        if (abonado.getFecBaja() != null) {
                            crearMensajeEditarAbonadoPadre(abonado.getCodAbonadoPadre());
                        }
                    }
                }
            }

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonado, ex);
        }

        return error;
    }

    private void crearMensajeEditarAbonadoPadre(long codAbonadoPadre) throws RuleBusinessException, BusinessException, JsonProcessingException {
        MessageAbonadoDTO messageAbonado = new MessageAbonadoDTO();
        messageAbonado.setCodAbonado(codAbonadoPadre);
        messageAbonado.setHayCambioPaquete(false);
        messageAbonado.setHayCambioServicios(false);

        messageMQService
                .create(new MessageMQDTO(objectMapper.writeValueAsString(messageAbonado), new QueueMQDTO(ConstantesMQ.Queues.EDITAR_ABONADO)));
    }
}
