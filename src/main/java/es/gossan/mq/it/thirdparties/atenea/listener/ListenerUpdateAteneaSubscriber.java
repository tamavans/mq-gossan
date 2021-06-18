package es.gossan.mq.it.thirdparties.atenea.listener;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.ge.PaisGEService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.atenea.factory.AteneaFactory;

@Component("listenerUpdateAteneaSubscriber")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerUpdateAteneaSubscriber implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerUpdateAteneaSubscriber.class);

    @Autowired
    private AteneaFactory ateneaFactory;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private PaisGEService paisGEService;
    @Autowired
    private MailService mailService;
    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private GSParamService gsParamService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long customerId = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_CLIENTE)).longValue();
            Optional<Long> domain = Optional.empty();
            if (values.containsKey(ConstantesMQ.AttributesJSON.DOMAIN))
                domain = Optional.ofNullable(((Number) values.get(ConstantesMQ.AttributesJSON.DOMAIN)).longValue());

            ClienteCCDTO customer = clientesCCService.findById(new ClienteCCDTO(customerId));

            if (customer != null) {
                if (isProcessableCustomer(customer)) {
                    try {
                        setNation(customer);
                        ateneaFactory.getConnector(domain).updateCustomer(customer);
                    } catch (Exception e) {
                        sendMail(customer, e);
                        throw e;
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

    private void setNation(ClienteCCDTO customer) throws DataRuleException, DataErrorException {
        if (customer.getNacionalidad().getId().equals(Constantes.Direcciones.PAIS_ESP)) {
            customer.getNacionalidad().setName("España");
        } else {
            customer.setNacionalidad(paisGEService.findById(new PaisGEDTO(customer.getNacionalidad().getId())));
        }
    }

    private boolean isProcessableCustomer(ClienteCCDTO cliente) throws DataRuleException, DataErrorException {
        AbonadosCCDTO subscriberCustomer = new AbonadosCCDTO();
        subscriberCustomer.setCliente(new ClienteCCDTO(cliente.getId()));
        List<AbonadosCCDTO> subscribers = abonadosCCService.findBasic(subscriberCustomer);
        if (subscribers != null && !subscribers.isEmpty()) {
            for (AbonadosCCDTO sub : subscribers) {
                if (sub.getCodProvision() != null && sub.getCodProvision().equals(ProvisionEnum.ATENEA.getValue()) && sub.getFecBaja() == null)
                    return true;
            }
        }
        return false;
    }

    private void sendMail(ClienteCCDTO customer, Exception e) throws DataErrorException {
        Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.AVATEL_EMAIL_NOTIFICATION);
        if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {
            MailDTO mail = new MailDTO();
            mail.setSubject("Error Actualiar Datos Cliente");
            mail.setMails(Collections.singletonList(email.get().getValor()));
            mail.setTemplate("notificacion_generico.vm");
            Map<String, Object> params = new HashMap<>();
            mail.setParamsTemplate(params);

            Map<String, Object> values = new HashMap<>();

            Optional<ParamGSDTO> nombrePerfil = gsParamService.find(FinalParamGSEnum.NOMBRE_PERFIL);
            if (nombrePerfil.isPresent() && !StringUtils.isBlank(nombrePerfil.get().getValor())) {
                values.put("APPId: ", nombrePerfil.get().getValor());
            }
            values.put("Cliente:", customer.getId());
            values.put("Error", e.getMessage());

            params.put("values", values);
            params.put("title", "Error comunicación con Atenea");

            mailService.send(mail);
        }
    }
}
