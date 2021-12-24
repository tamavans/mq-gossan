package es.gossan.mq.it.thirdparties.golix.listeners;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.GolixProcessStatusEnum;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.messages.MessageAbonadoDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.ExtractMessageException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerAltaFtthAbonado;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerAltaAbonadoGolix")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAltaAbonadoGolix extends ListenerAltaFtthAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAltaAbonadoGolix.class);

    @Autowired
    public ListenerAltaAbonadoGolix(

            @Qualifier("golixConnector") FtthAPIConnector ftthAPIConnector,

            @Qualifier("abonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator) {

        super(ftthAPIConnector, abonadoServiceLocator);
    }

    @Override
    protected void addCustomer(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        Optional<String> optionalCustomerId = serviceFtthConnector.getCustomerId(abonado);

        if (!optionalCustomerId.isPresent()) {
            serviceFtthConnector.createCustomer(abonado);
        }
    }

    @Override
    protected void addCustomer(ClienteCCDTO cliente) throws DataRuleException, DataErrorException {
        // No hacemos nada, en Golix el customer es el abonado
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
    protected void crearMensajeEnColaDeAlta(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        // No hacemos nada, en golix como sólo hemos realizado la reserva no hay nada que verificar
    }

    @Override
    protected Optional<String> addSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        Optional<String> referencia = Optional.empty();

        try {
            validarAddSuscription(abonado);

            referencia = super.addSuscription(cliente, abonado);

            updateProcessStatus(abonado, GolixProcessStatusEnum.OK, null);
        } catch (DataRuleException e) {
            updateProcessStatus(abonado, GolixProcessStatusEnum.ERROR, "Error " + ExtractMessageException.messages(e));
            throw e;
        } catch (Exception e) {
            updateProcessStatus(abonado, GolixProcessStatusEnum.ERROR, "Error " + e.getMessage());
            throw e;
        }

        return referencia;
    }

    private void validarAddSuscription(AbonadosCCDTO abonado) throws DataRuleException {
        if (StringUtils.isBlank(abonado.getAbonadoGolix().getIdHogar()))
            throw new DataRuleException("Falta el parámetro de Golix IdHogar");

        if (StringUtils.isBlank(abonado.getAbonadoGolix().getSerialNumber()))
            throw new DataRuleException("Falta el parámetro de Golix SerialNumber");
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
    protected Optional<String> updateSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        Optional<String> referencia = Optional.empty();

        try {
            referencia = super.updateSuscription(cliente, abonado);

            updateProcessStatus(abonado, GolixProcessStatusEnum.OK, null);
        } catch (DataRuleException e) {
            updateProcessStatus(abonado, GolixProcessStatusEnum.ERROR, "Error " + ExtractMessageException.messages(e));
            throw e;
        } catch (Exception e) {
            updateProcessStatus(abonado, GolixProcessStatusEnum.ERROR, "Error " + e.getMessage());
            throw e;
        }

        return referencia;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            MessageAbonadoDTO messageAbonado = objectMapper.readValue(message.getMessage().getBytes(), new TypeReference<MessageAbonadoDTO>() {
            });

            abonado = configureAbonado(messageAbonado.getCodAbonado());

            if (abonado.getCodProvision() != null) {
                if (abonado.getCodProvision() == ProvisionEnum.GOLIX.getValue()) {
                    super.doAction(message);
                } else if (abonado.getCodProvision() == ProvisionEnum.GOLIX_VOIP.getValue()) {
                    if (abonado.getCodAbonadoPadre() == null) {
                        super.doAction(message);
                    } else {
                        // Si es un abonado que tiene padre, el padré es que está dado de alta en Golix
                        messageAbonado.setCodAbonado(abonado.getCodAbonadoPadre());
                        messageAbonado.setHayCambioPaquete(false);
                        messageAbonado.setHayCambioServicios(false);
                        message.setMessage(objectMapper.writeValueAsString(messageAbonado));
                        super.doAction(message);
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
}
