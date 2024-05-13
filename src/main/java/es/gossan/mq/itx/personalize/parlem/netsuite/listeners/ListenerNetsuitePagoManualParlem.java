package es.gossan.mq.itx.personalize.parlem.netsuite.listeners;

import java.util.Date;
import java.util.Optional;

import javax.annotation.PostConstruct;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.co.cobros.CodigoProcesoPagoEnum;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.messages.MessagePagoManualDTO;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.ErrorManager;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.itx.personalize.parlem.dto.PayRefundDTO;

@Component("listenerNetsuitePagoManualParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerNetsuitePagoManualParlem implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerNetsuitePagoManualParlem.class);

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    private ErrorManager errorManager;

    @PostConstruct
    public void ini() throws DataErrorException {
        Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION + "_NETSUITE_PAGO_MANUAL_PARLEM");

        if (email.isPresent()) {
            errorManager.setNotificationEmail(email.get().getValor());
        }
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        MessagePagoManualDTO messagePagoManual = null;

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            messagePagoManual = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessagePagoManualDTO>() {
            });

            // Ferran solicita que no se notifique las amortizaciones
            if (messagePagoManual.getIntroCarteraCreado().getCodOrigenIntro() != CodigoProcesoPagoEnum.AMORTIZACION.getId()) {

                Double deuda = (double) Math
                        .round((messagePagoManual.getCartera().getImpSaldo() - messagePagoManual.getIntroCarteraCreado().getImpHaber())
                                * GosFormatter.Numerics.Redondeo.DOS_DECIMALES)
                        / GosFormatter.Numerics.Redondeo.DOS_DECIMALES;

                if (deuda < 0) { // Ha pagado más del importe que adeuda
                    notificar(messagePagoManual.getCartera().getFactura().getId(), //
                            messagePagoManual.getCartera().getImpSaldo(), //
                            messagePagoManual.getIntroCarteraCreado().getCodOrigenIntro().toString(), //
                            messagePagoManual.getIntroCarteraCreado().getFecIntro());
                } else {
                    notificar(messagePagoManual.getCartera().getFactura().getId(), //
                            messagePagoManual.getIntroCarteraCreado().getImpHaber(), //
                            messagePagoManual.getIntroCarteraCreado().getCodOrigenIntro().toString(), //
                            messagePagoManual.getIntroCarteraCreado().getFecIntro());
                }
            }

            ErrorManager.Dto errorManagerDto = new ErrorManager.Dto();

            errorManagerDto.setCodCliente(messagePagoManual.getIntroCarteraCreado().getCodCliente());
            errorManagerDto.setNumFactura(messagePagoManual.getIntroCarteraCreado().getFactura().getNumFactura());

            errorManager.trySuccess(message, errorManagerDto, this.getClass().getName());
        } catch (Exception ex) {
            if (LOGGER.isErrorEnabled())
                LOGGER.error(ex.getMessage(), ex);

            error = ErrorMQBuilder.create.from(this.getClass(), ex);

            Long codCliente = null;
            if (messagePagoManual != null && messagePagoManual.getIntroCarteraCreado() != null) {
                codCliente = messagePagoManual.getIntroCarteraCreado().getCodCliente();
            }

            String numFactura = null;
            if (messagePagoManual != null//
                    && messagePagoManual.getIntroCarteraCreado() != null //
                    && messagePagoManual.getIntroCarteraCreado().getFactura() != null) {
                numFactura = messagePagoManual.getIntroCarteraCreado().getFactura().getNumFactura();
            }

            ErrorManager.Dto errorManagerDto = new ErrorManager.Dto();

            errorManagerDto.setCodCliente(codCliente);
            errorManagerDto.setNumFactura(numFactura);

            errorManager.tryError(message, errorManagerDto, this.getClass().getName(), ex.getMessage());
        }

        return error;
    }

    protected HttpHeaders httpHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Host", "k-api.parlem.com");
        return headers;
    }

    private void notificar(Long facturaId, Double importePagado, String idMotive, Date fecha) throws DataErrorException, BusinessException {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            Optional<ParamGSDTO> paramUrlNotificarNetsuiteParlemGossan = gsParamService.find(FinalParamGSEnum.URL_NOTIFICAR_NETSUITE_PARLEM_GOSSAN);
            if (!paramUrlNotificarNetsuiteParlemGossan.isPresent())
                throw new BusinessException("Falta parámetro " + FinalParamGSEnum.URL_NOTIFICAR_NETSUITE_PARLEM_GOSSAN, null);

            String url = new StringBuilder(paramUrlNotificarNetsuiteParlemGossan.get().getValor()).append("/payRefund").toString();

            PayRefundDTO payRefundDTO = new PayRefundDTO();

            payRefundDTO.setIdGossan(facturaId.toString());
            payRefundDTO.setIdMotive(idMotive);
            payRefundDTO.setAmount(importePagado);
            payRefundDTO.setDate(fecha);

            StringBuilder sb = new StringBuilder().append(">> Netsuite >> POST ").append(url).append(" >> Request >> ")
                    .append(mapper.writeValueAsString(payRefundDTO)).append(" >> Headers >> ").append(this.httpHeaders());

            if (LOGGER.isInfoEnabled())
                LOGGER.info(sb.toString());

            System.out.println(sb.toString());

            ResponseEntity<String> response = restTemplate.postForEntity(url, new HttpEntity<PayRefundDTO>(payRefundDTO, this.httpHeaders()),
                    String.class);

            sb = new StringBuilder().append(">> Netsuite >> POST ").append(url).append(">> Response >> ").append(response.getBody());

            System.out.println(sb.toString());

            if (LOGGER.isInfoEnabled())
                LOGGER.info(sb.toString());

            if (!response.getStatusCode().equals(HttpStatus.OK))
                throw new BusinessException(response.getBody(), null);

        } catch (JsonProcessingException e) {
            throw new BusinessException(e.getMessage(), e);
        }
    }
}
