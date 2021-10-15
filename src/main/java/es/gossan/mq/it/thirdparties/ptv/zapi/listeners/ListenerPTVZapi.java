package es.gossan.mq.it.thirdparties.ptv.zapi.listeners;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.common.utils.validate.EmailValidator;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.service.TVAPIService;

@Component("listenerPTVZapi")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPTVZapi implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPTVZapi.class);
    @Autowired
    private ClientesCCService clientesCCService;

    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    @Autowired
    private AbonadosCCService abonadosCCService;

    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    @Autowired
    @Qualifier("abonadoServiceLocatorImpl")
    private AbonadoServiceLocator abonadoServiceLocator;

    @Autowired
    @Qualifier("zapiConnector")
    @Lazy
    private TVAPIService tvAPIService;

    @Autowired
    private MailService mailService;

    @Autowired
    protected GSParamService gsParamService;

    private boolean instalarAbonadoPosProvision;

    public ListenerPTVZapi() {
        this.instalarAbonadoPosProvision = true;
    }

    public ListenerPTVZapi(boolean instalarAbonadoPosProvision) {
        this.instalarAbonadoPosProvision = instalarAbonadoPosProvision;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado != null) {
                List<AbonadoServicioCCDTO> serviciosContratados = abonadoServiceLocator.acquireServices(abonado);
                if (serviciosContratados != null && !serviciosContratados.isEmpty()) {

                    if (tvAPIService.hasContractableServices(serviciosContratados)) {
                        ClienteCCDTO cliente = clientesCCService.findById(abonado.getCliente());

                        abonado.setCliente(cliente);
                        abonado.setServicios(serviciosContratados);

                        if (cliente.getAtributos() == null || cliente.getAtributos().isEmpty()) {
                            cliente.setAtributos(clienteAtributoCCService.find(new ClienteAtributoCCDTO(cliente)));
                        }
                        Optional<ClienteAtributoCCDTO> zapiCustomerId = cliente.getAttribute(Constantes.Atributos.TV.ZAPI_CUSTOMER_ID);
                        if (!zapiCustomerId.isPresent() || StringUtils.isBlank(zapiCustomerId.get().getValue())) {
                            String zapiCode = tvAPIService.createCustomer(cliente);
                            ClienteAtributoCCDTO attrZapiCustomerID = new ClienteAtributoCCDTO(cliente,
                                    new AtributosDTO(Constantes.Atributos.TV.ZAPI_CUSTOMER_ID), zapiCode);
                            clienteAtributoCCService.persistir(attrZapiCustomerID);
                            cliente.addAtribute(attrZapiCustomerID);
                        }

                        if (abonado.getAtributos() == null || abonado.getAtributos().isEmpty()) {
                            abonado.setAtributos(abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(abonado)));
                        }

                        Optional<String> zapiSubscriberId = abonado.getAttribute(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE);
                        if (!zapiSubscriberId.isPresent()) {
                            List<AbonadoAtributoCCDTO> subscriberValues = tvAPIService.createSubscriber(cliente, abonado);
                            if (!subscriberValues.isEmpty()) {
                                subscriberValues.stream().forEach(attr -> abonado.addAttribute(attr));

                                if (instalarAbonadoPosProvision)
                                    abonado.setFecInstalacion(new Date());

                                abonado.setServicios(null);
                                abonadosCCService.modify(abonado);

                                enviarCorreoBienvenida(cliente, abonado);
                            } else {
                                error = ErrorMQBuilder.create.from(this.getClass(), "No se produce alta subscriptor.");
                            }
                        }
                    }
                }
            } else {
                error = ErrorMQBuilder.create.from(this.getClass(), "No existe");
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    protected Map<String, Object> configParamsTemplate(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        Map<String, Object> paramsTemplate = new HashMap<>();

        paramsTemplate.put("NOMBRE", StringUtils.isNotBlank(cliente.getTxtNombre()) ? cliente.getTxtNombre() : "");
        paramsTemplate.put("APELLIDO1", StringUtils.isNotBlank(cliente.getTxtApellido()) ? cliente.getTxtApellido() : "");
        paramsTemplate.put("APELLIDO2", StringUtils.isNotBlank(cliente.getTxtLastApellido()) ? cliente.getTxtLastApellido() : "");
        paramsTemplate.put("USER",
                StringUtils.isNotBlank(abonado.getAttributeMap().get(Constantes.Atributos.TV.ZAPI_USER))
                        ? abonado.getAttributeMap().get(Constantes.Atributos.TV.ZAPI_USER)
                        : "");
        paramsTemplate.put("PASSWORD",
                StringUtils.isNotBlank(abonado.getAttributeMap().get(Constantes.Atributos.TV.ZAPI_PASSWD))
                        ? abonado.getAttributeMap().get(Constantes.Atributos.TV.ZAPI_PASSWD)
                        : "");

        return paramsTemplate;
    }

    private void enviarCorreoBienvenida(ClienteCCDTO cliente, AbonadosCCDTO abonado) {
        try {
            Optional<ParamGSDTO> enviarCorreoBienvenida = gsParamService.find(FinalParamGSEnum.ZAPI_ENVIAR_CORREO_BIENVENIDA);
            if (!enviarCorreoBienvenida.isPresent() || enviarCorreoBienvenida.get().getValor().equals("0"))
                return;

            Optional<ParamGSDTO> enviarCorreoBienvenidaSubject = gsParamService.find(FinalParamGSEnum.ZAPI_ENVIAR_CORREO_BIENVENIDA_SUBJECT);
            if (!enviarCorreoBienvenidaSubject.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.ZAPI_ENVIAR_CORREO_BIENVENIDA_SUBJECT);

            Optional<ParamGSDTO> enviarCorreoBienvenidaTemplate = gsParamService.find(FinalParamGSEnum.ZAPI_ENVIAR_CORREO_BIENVENIDA_TEMPLATE);
            if (!enviarCorreoBienvenidaTemplate.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.ZAPI_ENVIAR_CORREO_BIENVENIDA_TEMPLATE);

            if (StringUtils.isBlank(cliente.getTxtEmail()))
                throw new DataErrorException("El cliente no tiene dirección de correo");

            MailDTO mail = new MailDTO();

            mail.setMails(Arrays.stream(UtilsEnum.instance.tokenizer(cliente.getTxtEmail())).filter(m -> EmailValidator.instance.validarMail(m))
                    .collect(Collectors.toList()));
            mail.setSubject(enviarCorreoBienvenidaSubject.get().getValor());
            mail.setTemplate(enviarCorreoBienvenidaTemplate.get().getValor());
            mail.setParamsTemplate(configParamsTemplate(cliente, abonado));

            mailService.send(mail, cliente);
        } catch (Exception e) {
            LOGGER.error(e);
        }
    }
}
