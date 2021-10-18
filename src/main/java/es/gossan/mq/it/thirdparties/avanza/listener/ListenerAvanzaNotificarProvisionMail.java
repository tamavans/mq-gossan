package es.gossan.mq.it.thirdparties.avanza.listener;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.cc.DireccionGEService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;

@Component("listenerAvanzaNotificarProvisionMail")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAvanzaNotificarProvisionMail implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAvanzaNotificarProvisionMail.class);

    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private MailService mailService;
    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private DireccionGEService direccionGEService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.findByIdWithDependencies(new AbonadosCCDTO(codAbonado));

            if (abonado == null)
                throw new DataErrorException("No existe el abonado");

            if (isProcessableSubscriber(abonado)) {
                sendMail(abonado);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    private void sendMail(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        Optional<ParamGSDTO> cuentas = gsParamService.find(FinalParamGSEnum.AVANZA_NOTIFICAR_PROVISION_MAIL_CUENTAS);
        if (!cuentas.isPresent())
            throw new DataErrorException("Falta parametro " + FinalParamGSEnum.AVANZA_NOTIFICAR_PROVISION_MAIL_CUENTAS.getKey());

        Optional<ParamGSDTO> asunto = gsParamService.find(FinalParamGSEnum.AVANZA_NOTIFICAR_PROVISION_MAIL_ASUNTO);
        if (!asunto.isPresent())
            throw new DataErrorException("Falta parametro " + FinalParamGSEnum.AVANZA_NOTIFICAR_PROVISION_MAIL_ASUNTO.getKey());

        configureAttributes(abonado);

        abonado.setCliente(clientesCCService.findById(abonado.getCliente()));
        abonado.setDireccion(direccionGEService.findById(abonado.getDireccion()));

        Map<Long, String> attributesAbonado = abonado.getAttributeMap();

        MailDTO mail = new MailDTO();
        mail.setSubject(asunto.get().getValor() + ": " + abonado.getCliente().getName());
        mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(cuentas.get().getValor())));
        mail.setTemplate("notificacion_generico.vm");

        if (StringUtils.isNoneBlank(attributesAbonado.get(Constantes.Atributos.Avanza.AVANZA_EMAIL_RESPUESTA)))
            mail.setReply(attributesAbonado.get(Constantes.Atributos.Avanza.AVANZA_EMAIL_RESPUESTA));

        Map<String, Object> params = new HashMap<>();
        mail.setParamsTemplate(params);

        Map<String, Object> values = new LinkedHashMap<>();

        if (abonado.getCliente().getId() != null)
            values.put("Código cliente: ", abonado.getCliente().getId());
        else
            values.put("Código cliente: ", "");

        if (StringUtils.isNoneBlank(abonado.getCliente().getName()))
            values.put("Nombre cliente: ", abonado.getCliente().getName());
        else
            values.put("Nombre cliente: ", "");

        if (StringUtils.isNoneBlank(abonado.getCliente().getTxtIndfiscal()))
            values.put("Identificación fiscal: ", abonado.getCliente().getTxtIndfiscal());
        else
            values.put("Identificación fiscal: ", "");

        if (StringUtils.isNoneBlank(abonado.getCliente().getTxtNumtelf1()))
            values.put("Telefono contacto 1: ", abonado.getCliente().getTxtNumtelf1());
        else
            values.put("Telefono contacto 1: ", "");

        if (StringUtils.isNoneBlank(abonado.getCliente().getTxtNumtelf2()))
            values.put("Telefono contacto 2: ", abonado.getCliente().getTxtNumtelf2());
        else
            values.put("Telefono contacto 2: ", "");

        if (StringUtils.isNoneBlank(attributesAbonado.get(Constantes.Atributos.Avanza.AVANZA_CUSTOMER_ID)))
            values.put("ID cliente Avanza: ", attributesAbonado.get(Constantes.Atributos.Avanza.AVANZA_CUSTOMER_ID));
        else
            values.put("ID cliente Avanza: ", "");

        if (StringUtils.isNoneBlank(abonado.getDireccion().getTxtFormatoCalle()))
            values.put("Dirección instalación: ",
                    abonado.getDireccion().getTipoCalle().getName() + " " + abonado.getDireccion().getTxtFormatoCalle() + " - "
                            + abonado.getDireccion().getCodPostal() + " " + abonado.getDireccion().getLocalidad().getName() + " - "
                            + abonado.getDireccion().getLocalidad().getProvinciaGEDTO().getName());
        else
            values.put("Dirección instalación: ", "");

        if (StringUtils.isNoneBlank(attributesAbonado.get(Constantes.Atributos.Avanza.AVANZA_DIRECCION_ID)))
            values.put("ID del domicilio: ", attributesAbonado.get(Constantes.Atributos.Avanza.AVANZA_DIRECCION_ID));
        else
            values.put("ID del domicilio: ", "");

        StringBuilder txtServicios = new StringBuilder();

        for (AbonadoServicioCCDTO servicio : abonado.getServicios()) {

            if (servicio.getFecHasta() == null || servicio.getFecHasta().compareTo(new Date()) > 0) {

                if (StringUtils.isNoneBlank(txtServicios.toString())) {
                    txtServicios.append(", ");
                }

                txtServicios.append(servicio.getServicio().getName());
            }
        }

        values.put("Servicios contratados: ", txtServicios.toString());

        if (StringUtils.isNoneBlank(attributesAbonado.get(Constantes.Atributos.Avanza.AVANZA_ALTA_TELEFONO)))
            values.put("Número de teléfono alta: ", attributesAbonado.get(Constantes.Atributos.Avanza.AVANZA_ALTA_TELEFONO));
        else
            values.put("Número de teléfono alta: ", "");

        params.put("values", values);
        params.put("title", asunto.get().getValor());

        mailService.send(mail);
    }

    private boolean isProcessableSubscriber(AbonadosCCDTO abonado) throws DataErrorException {
        Optional<ParamGSDTO> strParamServicio = gsParamService.find(FinalParamGSEnum.AVANZA_NOTIFICAR_PROVISION_MAIL_SERVICIOS);
        if (!strParamServicio.isPresent())
            throw new DataErrorException("Falta parametro " + FinalParamGSEnum.AVANZA_NOTIFICAR_PROVISION_MAIL_SERVICIOS.getKey());

        if (abonado.getServicios() == null || abonado.getServicios().isEmpty())
            throw new DataErrorException("El abonado no tiene servicios activos");

        List<String> listParamServicios = Arrays.asList(UtilsEnum.instance.tokenizer(strParamServicio.get().getValor()));

        for (AbonadoServicioCCDTO iAbonadoServicio : abonado.getServicios()) {
            if (listParamServicios.contains(iAbonadoServicio.getServicio().getId().toString())) {
                return true;
            }
        }

        return false;
    }

    protected void configureAttributes(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        List<AbonadoAtributoCCDTO> atributos = abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId())));
        abonado.setAtributos(atributos);
    }
}
