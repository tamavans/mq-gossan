package es.gossan.mq.it.thirdparties.actions;

import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.it.data.exception.DataRuleException;

@Component("altaLineaMovilPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AltaLineaMovilPortabilidadImpl extends AltaLineaPortabilidadImpl {

    @Override
    protected void validarPortabilidad(Map<Long, String> attributes) throws DataRuleException {
        String iccid = attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID);
        if (StringUtils.isBlank(iccid)) {
            throw new DataRuleException("Falta ICCID");
        }

        if (esPortabilidadLineaPrepago(attributes)) {
            String iccDonante = attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE);
            if (StringUtils.isBlank(iccDonante))
                throw new DataRuleException("Falta ICCID Donante");
        }

        String operadorDonante = attributes.get(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE);
        if (StringUtils.isBlank(operadorDonante)) {
            throw new DataRuleException("Falta Operador Donante");
        }
        operadorDonante = null;

        String fechaPortabilidad = attributes.get(Constantes.Atributos.Telefonia.MOVIL_FEC_PORTABILIDAD);
        if (StringUtils.isBlank(fechaPortabilidad)) {
            throw new DataRuleException("Falta Fecha portabilidad");
        }
        fechaPortabilidad = null;

        if (esOtroElTitularDeLinea(attributes)) {
            String idFiscalTitular = attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_ID);
            if (StringUtils.isBlank(idFiscalTitular)) {
                throw new DataRuleException("Falta Identificador Fiscal Titular");
            }
            idFiscalTitular = null;

            String tipoFiscalTitular = attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_TIPO);
            if (StringUtils.isBlank(tipoFiscalTitular)) {
                throw new DataRuleException("Falta Tipo Identificador Fiscal Titular");
            }
            tipoFiscalTitular = null;

            String nombreTitular = attributes.get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NOMBRE);
            if (StringUtils.isBlank(nombreTitular)) {
                throw new DataRuleException("Falta Nombre Titular");
            }
            nombreTitular = null;
        }
    }

    private boolean esOtroElTitularDeLinea(Map<Long, String> attributes) {
        String otroTitularDeLinea = attributes.get(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR);
        return !StringUtils.isBlank(otroTitularDeLinea) && UtilsEnum.instance.esConfirmacionPositiva(otroTitularDeLinea);
    }

    private boolean esPortabilidadLineaPrepago(Map<Long, String> attributes) {
        String prepago = attributes.get(Constantes.Atributos.Telefonia.MOVIL_PREPAGO);
        return !StringUtils.isBlank(prepago) && UtilsEnum.instance.esConfirmacionPositiva(prepago);
    }
}
