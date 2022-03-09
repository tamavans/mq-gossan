package es.gossan.mq.it.thirdparties.ptv.movil.listeners.components;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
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

public class ListenerPTVMovilAltaAbonadoComponent extends ListenerAltaAbonado {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPTVMovilAltaAbonadoComponent.class);

    @Autowired
    private GestionDocumentalCCService gestionDocumentalCCService;

    public ListenerPTVMovilAltaAbonadoComponent(PhoneAPIConnector servicePhoneConnector, AbonadoServiceLocator abonadoServiceLocator,
            AltaLineaNueva altaLineaMovilNueva, AltaLineaPortabilidad altaLineaMovilPortabilidad) {
        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilPortabilidad);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            abonado = configureAbonado(codAbonado);

            if (abonado.getCodProvision() != null //
                    && abonado.getCodProvision() == ProvisionEnum.PTV_MOVIL.getValue() //
                    && (error = validarSubirDocumentacion(codAbonado)) == null) {

                return super.doAction(message);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonado, ex.getMessage());
        }

        return error;
    }

    private void relanzarMensaje(long codAbonado) throws RuleBusinessException, BusinessException {
        Map<String, Object> valuesForMessage = new HashMap<>();
        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado);

        messageMQService
                .create(new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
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

    @Override
    protected boolean esOtroTitular(AbonadosCCDTO abonado) {
        String otroTitular = abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR);
        return !StringUtils.isBlank(otroTitular) && UtilsEnum.instance.esConfirmacionPositiva(otroTitular);
    }

    @Override
    protected ClienteCCDTO otroTitularToCliente(AbonadosCCDTO abonado) throws DataErrorException {

        StringBuilder msgValidacion = new StringBuilder();

        if (StringUtils.isBlank(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NOMBRE))) {
            msgValidacion.append("El atributo [Titular nombre] es obligatorio.");
        }

        if (StringUtils.isBlank(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_TIPO))) {
            if (!msgValidacion.toString().isEmpty())
                msgValidacion.append(" - ");

            msgValidacion.append("El atributo [Identificador fiscal tipo] es obligatorio.");
        }

        if (StringUtils.isBlank(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_ID))) {
            if (!msgValidacion.toString().isEmpty())
                msgValidacion.append(" - ");

            msgValidacion.append("El atributo [Identificador fiscal] es obligatorio.");
        }

        if (!msgValidacion.toString().isEmpty())
            throw new DataErrorException(msgValidacion.toString());

        ClienteCCDTO cliente = new ClienteCCDTO();
        cliente.setTxtIndfiscal(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_ID));
        cliente.setTipoIdentificador(
                txtToTipoIdentificadorFiscal(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_FISCAL_TIPO)));
        cliente.setNacionalidad(null);
        cliente.setTxtNombre(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_NOMBRE));
        cliente.setTxtApellido(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_PRIMER_APELLIDO));
        cliente.setTxtLastApellido(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_TITULAR_SEGUNDO_APELLIDO));

        return cliente;
    }

    @Override
    protected String addCustomerOtroTitular(AbonadosCCDTO abonado) throws DataErrorException {
        ClienteCCDTO cliente = otroTitularToCliente(abonado);
        abonado.setCliente(cliente);
        return addCustomer(cliente);
    }

    private TipoIdentificadorCCDTO txtToTipoIdentificadorFiscal(String txt) {
        if (txt.equalsIgnoreCase("CIF")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.CIF.getValue(), "CIF");
        } else if (txt.equalsIgnoreCase("DNI")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), "DNI");
        } else if (txt.equalsIgnoreCase("NIE")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.NIE.getValue(), "NIE");
        } else if (txt.equalsIgnoreCase("NIF")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.NIF.getValue(), "NIF");
        } else if (txt.equalsIgnoreCase("PAS")) {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.PASAPORTE.getValue(), "PAS");
        } else {
            return new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI_SIN_VALIDAR.getValue(), txt.toUpperCase());
        }
    }
}
