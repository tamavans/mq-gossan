package es.gossan.mq.it.thirdparties.ptv.fijo.listeners;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaAbonado;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerPTVFijoAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPTVFijoAltaAbonado extends ListenerAltaAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPTVFijoAltaAbonado.class);

    @Autowired
    private GestionDocumentalCCService gestionDocumentalCCService;

    @Autowired
    public ListenerPTVFijoAltaAbonado(

            @Qualifier("pTVFijoConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("abonadoLocatorServiceRequiredOptionalImpl") AbonadoServiceLocator abonadoServiceLocator,

            AltaLineaNueva altaLineaFijoNueva,

            AltaLineaPortabilidad altaLineaFijoPortabilidad) {

        super(servicePhoneConnector, abonadoServiceLocator, altaLineaFijoNueva, altaLineaFijoPortabilidad);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);

            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado != null) {
                // Verificio si es un abonado de telefonía fija si tiene servicios asociados a telefonía fija contratado
                List<AbonadoServicioCCDTO> serviciosContratados = abonadoServiceLocator.acquireServices(abonado);

                if (serviciosContratados != null && !serviciosContratados.isEmpty()
                        && servicePhoneConnector.hasContractableServices(serviciosContratados)) {

                    // Verifico si ha subido el documento para proceder con el alta/portabilidad, si no lo ha subido creo de nuevo el mensaje
                    GestionDocumentalCCDTO gestionDocumental = new GestionDocumentalCCDTO();
                    gestionDocumental.setTipo("PTV");
                    gestionDocumental.setCodAbonado(codAbonado);

                    List<GestionDocumentalCCDTO> listGestionDocumental = gestionDocumentalCCService.find(gestionDocumental);

                    if (listGestionDocumental.isEmpty()) {
                        error = ErrorMQBuilder.create.from(this.getClass(), "No existe el documento PTV en la gestión documental del abonado");
                        this.relanzarMensaje(codAbonado);
                    } else {
                        return super.doAction(message);
                    }
                }
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    private void relanzarMensaje(long codAbonado) throws RuleBusinessException, BusinessException {
        Map<String, Object> valuesForMessage = new HashMap<>();
        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado);

        messageMQService
                .create(new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
    }

    @Override
    protected String addCustomer(ClienteCCDTO customer) throws DataRuleException, DataErrorException {
        return super.addCustomer(customer, Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID);
    }
}
