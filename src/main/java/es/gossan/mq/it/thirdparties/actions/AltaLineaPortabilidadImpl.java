package es.gossan.mq.it.thirdparties.actions;

import java.util.Map;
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
import es.gossan.mq.it.data.ge.PaisGEService;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("altaLineaPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AltaLineaPortabilidadImpl implements AltaLineaPortabilidad {

    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    private PaisGEService paisGEService;

    @Override
    public Optional<String> crear(PhoneAPIConnector servicePhoneConnector, ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException {
        Optional<String> idOrden = Optional.empty();

        validarPortabilidad(abonado.getAttributeMap());

        try {
            setNationality(cliente);
            idOrden = servicePhoneConnector.createPortLine(cliente, abonado);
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

    protected void validarPortabilidad(Map<Long, String> attributes) throws DataRuleException {
        // Por defecto no establecemos ninguna validación
    }

    private void setNationality(ClienteCCDTO cliente) throws DataErrorException {
        try {
            if (cliente.getNacionalidad() != null && !cliente.getNacionalidad().getId().equals(Constantes.Direcciones.PAIS_ESP))
                cliente.setNacionalidad(paisGEService.findById(cliente.getNacionalidad()));
        } catch (DataRuleException dre) {
            throw new DataErrorException(dre);
        }
    }

    private void crearAtributoEstadoTelefonia(AbonadosCCDTO abonado, String status) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO atributoEnCurso = new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        atributoEnCurso.setName(StringUtils.substring(status, 0, 100));

        abonadosAtributosCCService.persistir(atributoEnCurso);
    }
}
