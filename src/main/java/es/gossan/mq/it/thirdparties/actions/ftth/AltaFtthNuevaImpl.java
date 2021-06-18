package es.gossan.mq.it.thirdparties.actions.ftth;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.ExtractMessageException;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("altaFtthNueva")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AltaFtthNuevaImpl implements AltaFtthNueva {

    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    protected void validarAltaNueva(AbonadosCCDTO abonado) throws DataRuleException {
        // Por defecto no hacemos nada
    }

    private void crearAtributoEstado(AbonadosCCDTO abonado, String estado) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO attrStatus = new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        attrStatus.setName(StringUtils.substring(estado, 0, 100));
        abonadosAtributosCCService.persistir(attrStatus);
    }

    @Override
    public Optional<String> crear(FtthAPIConnector serviceFtthConnector, ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException {

        Optional<String> idOrden = Optional.empty();

        validarAltaNueva(abonado);

        try {
            idOrden = serviceFtthConnector.createSuscription(cliente, abonado);
            crearAtributoEstado(abonado, ConstantesMQ.Messages.EN_CURSO);
        } catch (DataRuleException e) {
            crearAtributoEstado(abonado, "Error " + ExtractMessageException.messages(e));
            throw e;
        } catch (Exception e) {
            crearAtributoEstado(abonado, "Error " + e.getMessage());
            throw e;
        }

        return idOrden;
    }

}
