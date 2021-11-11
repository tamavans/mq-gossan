package es.gossan.mq.it.thirdparties.golix.listeners;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.GolixProcessStatusEnum;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.ExtractMessageException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerAltaFtthAbonado;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerAltaAbonadoGolix")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAltaAbonadoGolix extends ListenerAltaFtthAbonado {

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
            abonado.setSubscribersChild(abonadosCCService.getChilds(abonado));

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
}
