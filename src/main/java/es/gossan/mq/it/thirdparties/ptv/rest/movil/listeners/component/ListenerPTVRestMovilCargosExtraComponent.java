package es.gossan.mq.it.thirdparties.ptv.rest.movil.listeners.component;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.bi.facturacion.CargosBIDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.ModificarLinea;
import es.gossan.mq.it.thirdparties.listeners.ListenerModificacionAbonado;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerPTVRestMovilCargosExtraComponent extends ListenerModificacionAbonado {

    private static final String MAIL_VALUE_LISTENER = "Listener: ";
    private static final String MAIL_VALUE_DESCRIPCION_CONCEPTO = "Descripción concepto: ";
    private static final String MAIL_VALUE_ID_CONCEPTO = "Id concepto: ";
    private static final String MAIL_VALUE_ID_ABONADO = "Id abonado: ";
    private static final String MAIL_VALUE_CLIENTE = "Cliente: ";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final Logger LOGGER = LogManager.getLogger(ListenerPTVRestMovilCargosExtraComponent.class);

    public ListenerPTVRestMovilCargosExtraComponent(

            PhoneAPIConnector servicePhoneConnector,

            AbonadoServiceLocator abonadoServiceLocator,

            ModificarLinea modificarLinea) {

        super(servicePhoneConnector, abonadoServiceLocator, modificarLinea);
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        CargosBIDTO cargo = null;

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            cargo = mapper.readValue(message.getMessage().getBytes(), new TypeReference<CargosBIDTO>() {
            });

            Map<String, Object> valuesForMessage = new HashMap<>();
            valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, cargo.getCodAbonado());

            MessageMQDTO messageForListenerModificacionAbonado = UtilsEnum.instance.clone(message);
            messageForListenerModificacionAbonado.setMessage(MessageTransform.instance.toJson(valuesForMessage));

            error = super.doAction(messageForListenerModificacionAbonado);
        } catch (IOException e) {
            LOGGER.error(e.getMessage(), e);
            error = ErrorMQBuilder.create.from(this.getClass(), e);
            sendMail(message, cargo, e);
        }

        return error;
    }

    private void sendMail(MessageMQDTO message, CargosBIDTO cargo, Exception e) {
        try {
            Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION);
            if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {

                Map<String, Object> values = new HashMap<>();

                values.put(MAIL_VALUE_LISTENER, this.getClass().getName());
                values.put(MAIL_VALUE_MENSAJE_ID, message.getId());

                if (cargo != null) {
                    values.put(MAIL_VALUE_CLIENTE, cargo.getCodCliente());
                    values.put(MAIL_VALUE_ID_ABONADO, cargo.getCodAbonado());

                    if (cargo.getConcepto() != null) {
                        values.put(MAIL_VALUE_ID_CONCEPTO, cargo.getConcepto().getId());
                    } else {
                        values.put(MAIL_VALUE_ID_CONCEPTO, "No disponible");
                    }

                    if (StringUtils.isNotBlank(cargo.getTxtConcepto())) {
                        values.put(MAIL_VALUE_DESCRIPCION_CONCEPTO, cargo.getTxtConcepto());
                    } else if (cargo.getConcepto() != null && StringUtils.isNotBlank(cargo.getConcepto().getDescription())) {
                        values.put(MAIL_VALUE_DESCRIPCION_CONCEPTO, cargo.getConcepto().getDescription());
                    } else {
                        values.put(MAIL_VALUE_DESCRIPCION_CONCEPTO, "No disponible");
                    }
                } else {
                    values.put(MAIL_VALUE_CLIENTE, "No disponible");
                    values.put(MAIL_VALUE_ID_ABONADO, "No disponible");
                    values.put(MAIL_VALUE_ID_CONCEPTO, "No disponible");
                    values.put(MAIL_VALUE_DESCRIPCION_CONCEPTO, "No disponible");
                }

                values.put("Error", e.getMessage());

                Map<String, Object> params = new HashMap<>();
                params.put("values", values);
                params.put("title", "Error al modificar los servicios provisionados a traves de cargos extra " + this.getClass().getName());

                MailDTO mail = new MailDTO();
                mail.setSubject("Error al modificar los servicios provisionados a traves de cargos extra" + this.getClass().getName());
                mail.setMails(Collections.singletonList(email.get().getValor()));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }
}
