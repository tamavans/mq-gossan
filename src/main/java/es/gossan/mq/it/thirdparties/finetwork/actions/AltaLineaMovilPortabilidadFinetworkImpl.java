package es.gossan.mq.it.thirdparties.finetwork.actions;

import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.utils.Constantes;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AltaLineaMovilPortabilidadImpl;

@Component("altaLineaMovilPortabilidadFinetwork")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AltaLineaMovilPortabilidadFinetworkImpl extends AltaLineaMovilPortabilidadImpl {

    @Override
    protected void validarPortabilidad(Map<Long, String> attributes) throws DataRuleException {
        String iccid = attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID);
        if (StringUtils.isBlank(iccid)) {
            throw new DataRuleException("Falta ICCID");
        }

        String iccDonante = attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE);
        if (StringUtils.isBlank(iccDonante)) {
            throw new DataRuleException("Falta ICCID Donante");
        }

        String operadorDonante = attributes.get(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE);
        if (StringUtils.isBlank(operadorDonante)) {
            throw new DataRuleException("Falta Operador Donante");
        }

        String tienda = attributes.get(Constantes.Atributos.Telefonia.Finetwork.MOVIL_TIENDA);
        if (StringUtils.isBlank(tienda)) {
            throw new DataRuleException("Falta Tienda");
        }
    }
}