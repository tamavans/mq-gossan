package es.gossan.mq.it.thirdparties.actions;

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
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("altaLineaNueva")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AltaLineaNuevaImpl implements AltaLineaNueva {

    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    @Override
    public Optional<String> crear(PhoneAPIConnector servicePhoneConnector, ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException {

        Optional<String> idOrden = Optional.empty();

        validarAltaLineaNueva(abonado);

        try {
            idOrden = servicePhoneConnector.createNewLine(cliente, abonado);
            crearAtributoEstadoTelefonia(abonado, ConstantesMQ.Messages.EN_CURSO);
        } catch (DataRuleException e) {
            crearAtributoEstadoTelefonia(abonado, "Error " + ExtractMessageException.messages(e));
            throw e;
        } catch (Exception e) {
            crearAtributoEstadoTelefonia(abonado, "Error " + e.getMessage());
            throw e;
        }
        return idOrden;
    }

    protected void validarAltaLineaNueva(AbonadosCCDTO abonado) throws DataRuleException {
        // Por defecto no hacemos nada
    }

    private void crearAtributoEstadoTelefonia(AbonadosCCDTO abonado, String estado) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO attrStatus = new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        attrStatus.setName(StringUtils.substring(estado, 0, 100));
        abonadosAtributosCCService.persistir(attrStatus);
    }

}
