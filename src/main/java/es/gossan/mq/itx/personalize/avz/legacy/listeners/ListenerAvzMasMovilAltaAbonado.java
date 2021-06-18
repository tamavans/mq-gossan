package es.gossan.mq.itx.personalize.avz.legacy.listeners;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.MasMovilAbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.MasMovilPostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.masmovil.legacy.listeners.components.ListenerMasMovilLegacyAltaAbonadoComponent;

@Component("listenerAvzMasMovilLegacyAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@Deprecated
public class ListenerAvzMasMovilAltaAbonado extends ListenerMasMovilLegacyAltaAbonadoComponent {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAvzMasMovilAltaAbonado.class);

    @Autowired
    private AbonadosCCService abonadosCCService;

    @Autowired
    @Qualifier("abonadosAtributosCCService")
    @Lazy
    private AbonadosAtributosCCService getAtributosService;

    @Autowired
    @Lazy
    @Qualifier("masMovilLegacyAvzPostCreateLineAbonadoActionImpl")
    private MasMovilPostCreateLineAbonadoAction masMovilPostCreateLineAbonadoAction;

    private static final String ATTRIBUTE_JSON_CONFIGURE = "configure"; // Vendrá definida una fecha como yyyy-mm-dd y ejecutará configure
                                                                        // estableciendo dicha fecha como fecha de operacion del abonado

    @Autowired
    public ListenerAvzMasMovilAltaAbonado(
            @Qualifier("masMovilLegacyAvzServicePackageServiceOptional") MasMovilAbonadoServiceLocator masMovilAbonadoServiceLocator) {
        super(masMovilAbonadoServiceLocator);
    }

    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            if (values.containsKey(ATTRIBUTE_JSON_CONFIGURE)) {
                AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
                abonado.setFechaOperacion(new SimpleDateFormat("yyyy-MM-dd").parse(values.get(ATTRIBUTE_JSON_CONFIGURE).toString()));
                masMovilPostCreateLineAbonadoAction.configure(abonado);
            } else {
                if (isMovil(codAbonado)) {
                    Optional<AbonadoAtributoCCDTO> movilProvisionable = getMovilProvisionable(codAbonado);
                    if (movilProvisionable.isPresent()) {
                        if (StringUtils.equalsAnyIgnoreCase(movilProvisionable.get().getValue(), Constantes.Values.CONFIRMACION_POSITIVA)) {
                            error = super.doAction(message);
                        } else {
                            masMovilPostCreateLineAbonadoAction.configure(new AbonadosCCDTO(codAbonado));
                        }
                    }
                }
            }

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    private boolean isMovil(Long codAbonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO subscriber = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));
        return UtilsEnum.instance.esTelefonoMovil(subscriber.getTxtTerminal());
    }

    private Optional<AbonadoAtributoCCDTO> getMovilProvisionable(Long codAboando) throws DataRuleException, DataErrorException {
        List<AbonadoAtributoCCDTO> atributos = getAtributosService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAboando)));
        return atributos.stream().filter(attr -> attr.getAtributo().getId().equals(Constantes.Atributos.Telefonia.MOVIL_PROVISIONABLE)).findFirst();
    }

}
