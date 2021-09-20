package es.gossan.mq.itx.personalize.avz.listeners;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaAbonado;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerAvzMasMovilAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAvzMasMovilAltaAbonado extends ListenerAltaAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAvzMasMovilAltaAbonado.class);

    @Autowired
    @Qualifier("abonadosAtributosCCService")
    @Lazy
    private AbonadosAtributosCCService getAtributosService;

    @Autowired
    @Lazy
    @Qualifier("masMovilAvzPostCreateLineAbonadoActionImpl")
    private PostCreateLineAbonadoAction postCreateLineAbonadoAction;

    @Autowired
    public ListenerAvzMasMovilAltaAbonado(

            @Qualifier("masmovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("masMovilAvzServicePackageServiceOptional") AbonadoServiceLocator abonadoServiceLocator,

            AltaLineaNueva altaLineaMovilNueva,

            AltaLineaPortabilidad altaLineaMovilPortabilidad) {

        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilPortabilidad);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado != null //
                    && (abonado.getCodProvision() == null //
                            || abonado.getCodProvision() == ProvisionEnum.MASMOVIL.getValue())) {

                if (tieneAtributoProvision(codAbonado)) {
                    if (esProvisionable(codAbonado)) {
                        super.doAction(message);
                    } else {
                        abonado = new AbonadosCCDTO(codAbonado);
                        abonado.setFechaOperacion(new Date());
                        postCreateLineAbonadoAction.configure(abonado);
                    }
                }
            }

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    private boolean tieneAtributoProvision(Long codAboando) throws DataRuleException, DataErrorException {
        List<AbonadoAtributoCCDTO> atributos = getAtributosService
                .find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAboando), new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_PROVISIONABLE)));

        return (atributos != null && !atributos.isEmpty());
    }

    private boolean esProvisionable(Long codAboando) throws DataRuleException, DataErrorException {
        List<AbonadoAtributoCCDTO> atributos = getAtributosService
                .find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAboando), new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_PROVISIONABLE)));
        if (atributos != null && !atributos.isEmpty()) {
            String value = atributos.get(0).getValue();
            return StringUtils.equalsAnyIgnoreCase(value, Constantes.Values.CONFIRMACION_POSITIVA);
        }

        return false;
    }
}
