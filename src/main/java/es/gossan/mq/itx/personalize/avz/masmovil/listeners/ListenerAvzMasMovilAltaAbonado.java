package es.gossan.mq.itx.personalize.avz.masmovil.listeners;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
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
import es.gossan.mq.it.thirdparties.masmovil.listeners.components.ListenerMasMovilAltaAbonadoComponents;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerAvzMasMovilAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAvzMasMovilAltaAbonado extends ListenerMasMovilAltaAbonadoComponents {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAvzMasMovilAltaAbonado.class);

    @Autowired
    @Lazy
    private AbonadosAtributosCCService abonadosAtributosCCService;

    @Autowired
    @Lazy
    @Qualifier("masMovilAvzPostCreateLineAbonadoActionImpl")
    private PostCreateLineAbonadoAction postCreateLineAbonadoAction;

    private static final String ATTRIBUTE_JSON_CONFIGURE = "configure"; // Vendrá definida una fecha como yyyy-mm-dd y ejecutará configure
                                                                        // estableciendo dicha fecha como fecha de operacion del abonado

    @Autowired
    public ListenerAvzMasMovilAltaAbonado(

            @Qualifier("masmovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("avzAbonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator,

            AltaLineaNueva altaLineaMovilNueva,

            AltaLineaPortabilidad altaLineaMovilMasMovilPortabilidad) {

        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilMasMovilPortabilidad);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            if (values.containsKey(ATTRIBUTE_JSON_CONFIGURE)) {
                abonado = new AbonadosCCDTO(codAbonado);
                abonado.setFechaOperacion(new SimpleDateFormat("yyyy-MM-dd").parse(values.get(ATTRIBUTE_JSON_CONFIGURE).toString()));
                postCreateLineAbonadoAction.configure(abonado);
            } else {
                abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

                if (abonado == null)
                    throw new DataErrorException("No existe el abonado");

                if (abonado.getCodProvision() != null //
                        && abonado.getCodProvision() == ProvisionEnum.MASMOVIL.getValue()) {

                    if (tieneAtributoProvision(codAbonado)) {
                        if (esProvisionable(codAbonado)) {
                            return super.doAction(message);
                        } else {
                            postCreateLineAbonadoAction.configure(new AbonadosCCDTO(codAbonado));
                        }
                    }
                }
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonado, ex.getMessage());
        }

        return error;
    }

    private boolean tieneAtributoProvision(Long codAboando) throws DataRuleException, DataErrorException {
        List<AbonadoAtributoCCDTO> atributos = abonadosAtributosCCService
                .find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAboando), new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_PROVISIONABLE)));

        return (atributos != null && !atributos.isEmpty());
    }

    private boolean esProvisionable(Long codAboando) throws DataRuleException, DataErrorException {
        List<AbonadoAtributoCCDTO> atributos = abonadosAtributosCCService
                .find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAboando), new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_PROVISIONABLE)));
        if (atributos != null && !atributos.isEmpty()) {
            return UtilsEnum.instance.esConfirmacionPositiva(atributos.get(0).getValue());
        }

        return false;
    }

    @Override
    protected ClienteCCDTO configureCliente(Long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = super.configureCliente(codCliente);

        cliente.setTxtEmail("infoportas@avanzafibra.com");

        return cliente;
    }
}
