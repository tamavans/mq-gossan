package es.gossan.mq.it.thirdparties.atenea.listener;

import java.util.Collections;
import java.util.HashMap;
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
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.mk.comercial.PaquetesMKDTO;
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
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.PaqueteMKService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.atenea.factory.AteneaFactory;

@Component("listenerDismissAteneaSubscriber")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerDismissAteneaSubscriber implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerDismissAteneaSubscriber.class);

    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private AteneaFactory ateneaFactory;
    @Autowired
    private PaqueteMKService paqueteMKService;
    @Autowired
    private MailService mailService;
    @Autowired
    private GSParamService gsParamService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();
            Optional<Long> domain = Optional.empty();
            if (values.containsKey(ConstantesMQ.AttributesJSON.DOMAIN))
                domain = Optional.ofNullable(((Number) values.get(ConstantesMQ.AttributesJSON.DOMAIN)).longValue());
            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado != null) {
                if (isProcessableSubscriber(abonado)) {
                    // addSubscriberChild(abonado);
                    try {
                        ateneaFactory.getConnector(domain).dismissSubscriber(abonado);
                    } catch (Exception e) {
                        sendMail(abonado, e);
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

    private void sendMail(AbonadosCCDTO abonado, Exception e) throws DataErrorException {
        Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.AVATEL_EMAIL_NOTIFICATION);
        if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {
            MailDTO mail = new MailDTO();
            mail.setSubject("Error Baja Abonado");
            mail.setMails(Collections.singletonList(email.get().getValor()));
            mail.setTemplate("notificacion_generico.vm");
            Map<String, Object> params = new HashMap<>();
            mail.setParamsTemplate(params);

            Map<String, Object> values = new HashMap<>();

            Optional<ParamGSDTO> nombrePerfil = gsParamService.find(FinalParamGSEnum.NOMBRE_PERFIL);
            if (nombrePerfil.isPresent() && !StringUtils.isBlank(nombrePerfil.get().getValor())) {
                values.put("APPId: ", nombrePerfil.get().getValor());
            }
            values.put("Abonado", abonado.getId());
            values.put("Identificador: ", abonado.getTxtTerminal());

            values.put("Error", e.getMessage());
            params.put("values", values);
            params.put("title", "Error comunicación con Atenea");

            mailService.send(mail);
        }
    }

    private boolean isProcessableSubscriber(AbonadosCCDTO subscriber) throws DataRuleException, DataErrorException {
        if (subscriber.getFecBaja() != null && UtilsEnum.instance.esNumero(subscriber.getTxtTerminal()) && subscriber.getPaquete() != null
                && subscriber.getPaquete().getId() != null) {
            PaquetesMKDTO packageContract = paqueteMKService.findById(new PaquetesMKDTO(subscriber.getPaquete().getId()));
            if (packageContract.getProducto().getId().equals(Constantes.Product.ATENEA_MOVIL)
                    || packageContract.getProducto().getId().equals(Constantes.Product.ATENEA_MOVIL_COMPARTIDO)) {

                if (subscriber.getCodAbonadoPadre() != null) {
                    AbonadosCCDTO father = abonadosCCService.getMinimalById(new AbonadosCCDTO(subscriber.getCodAbonadoPadre()));
                    if (father.getFecBaja() != null && UtilsEnum.instance.compararFechas(father.getFecBaja(), subscriber.getFecBaja()) <= 0) {
                        return false;
                    }
                }
                return true;
            }
        }
        return false;
    }

    // private void addSubscriberChild(AbonadosCCDTO fatherSubscriber) throws DataRuleException, DataErrorException {
    // List<AbonadosCCDTO> list = abonadosCCService.getMinimalByFather(fatherSubscriber.getId());
    // if (list != null) {
    // fatherSubscriber.setSubscribersChild(list);
    // }
    // }
}
