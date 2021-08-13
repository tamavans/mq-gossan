package es.gossan.mq.it.thirdparties.golix.actions;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.GolixStatusEnum;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.ftth.AltaFtthNueva;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("altaFtthNuevaGolix")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AltaNuevaGolix implements AltaFtthNueva {

    @Autowired
    protected AbonadosCCService abonadosCCService;

    protected void validarAltaNueva(AbonadosCCDTO abonado) throws DataRuleException {
        if (StringUtils.isBlank(abonado.getAbonadoGolix().getIdHogar()))
            throw new DataRuleException("Falta el parámetro de Golix IdHogar");

        if (StringUtils.isBlank(abonado.getAbonadoGolix().getSerialNumber()))
            throw new DataRuleException("Falta el parámetro de Golix SerialNumber");
    }

    @Override
    public Optional<String> crear(FtthAPIConnector serviceFtthConnector, ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException {

        validarAltaNueva(abonado);

        Optional<String> referencia = serviceFtthConnector.createSuscription(cliente, abonado);

        abonado.getAbonadoGolix().setProcessStatus(GolixStatusEnum.RESERVATION_MADE.getValue());
        abonadosCCService.modify(abonado);

        return referencia;
    }

}
