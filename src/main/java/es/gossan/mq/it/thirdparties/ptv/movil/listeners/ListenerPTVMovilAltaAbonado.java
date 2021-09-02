package es.gossan.mq.it.thirdparties.ptv.movil.listeners;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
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
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaAbonado;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerPTVMovilAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPTVMovilAltaAbonado extends ListenerAltaAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPTVMovilAltaAbonado.class);

    @Autowired
    private GestionDocumentalCCService gestionDocumentalCCService;
    @Autowired
    private GSParamService gsParamService;

    @Autowired
    public ListenerPTVMovilAltaAbonado(

            @Qualifier("pTVConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("abonadoLocatorServiceRequiredOptionalImpl") AbonadoServiceLocator abonadoServiceLocator,

            AltaLineaNueva altaLineaMovilNueva,

            @Qualifier("altaLineaMovilPortabilidadPTV") AltaLineaPortabilidad altaLineaMovilPortabilidad) {

        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilPortabilidad);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            /*
             * Verifico que es un abonado de telefonía si tienen el atributo ICCID
             */

            Map<String, ?> values = MessageTransform.instance.toMap(message);

            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado != null //
                    && abonado.getCodProvision() != null //
                    && abonado.getCodProvision() == ProvisionEnum.PTV_MOVIL.getValue()) {

                configureAttributes(abonado);

                Optional<String> iccid = abonado.getAttribute(Constantes.Atributos.Telefonia.MOVIL_ICCID);

                if (iccid.isPresent() && (error = validarSubirDocumentacion(codAbonado)) == null) {
                    return super.doAction(message);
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
        return super.addCustomer(customer, Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);
    }

    private ErrorMQDTO validarSubirDocumentacion(long codAbonado)
            throws DataErrorException, RuleBusinessException, BusinessException, DataRuleException {

        Optional<ParamGSDTO> param = gsParamService.find(FinalParamGSEnum.MQ_PTV_MOVIL_SUBIR_DOCUMENTACION);
        if (param.isPresent() && param.get().getValor().equals("1")) {
            // Verifico si ha subido el documento para proceder con el alta/portabilidad, si no lo ha subido creo de nuevo el mensaje
            GestionDocumentalCCDTO gestionDocumental = new GestionDocumentalCCDTO();
            gestionDocumental.setTipo("PTV");
            gestionDocumental.setCodAbonado(codAbonado);

            List<GestionDocumentalCCDTO> listGestionDocumental = gestionDocumentalCCService.find(gestionDocumental);

            if (listGestionDocumental.isEmpty()) {
                relanzarMensaje(codAbonado);
                return ErrorMQBuilder.create.from(this.getClass(), "No existe el documento PTV en la gestión documental del abonado");
            }
        }

        return null;
    }
}
