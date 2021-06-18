package es.gossan.mq.it.thirdparties.actions;

import java.util.Optional;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.it.data.exception.DataRuleException;

@Component("altaLineaMovilNueva")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AltaLineaMovilNuevaImpl extends AltaLineaNuevaImpl {

    @Override
    protected void validarAltaLineaNueva(AbonadosCCDTO abonado) throws DataRuleException {
        if (abonado.getAtributos() == null || abonado.getAtributos().isEmpty())
            throw new DataRuleException("Falta Datos telefonía móvil");

        Optional<String> iccid = abonado.getAttribute(Constantes.Atributos.Telefonia.MOVIL_ICCID);
        if (!iccid.isPresent()) {
            throw new DataRuleException("Falta ICCID");
        }
    }
}
