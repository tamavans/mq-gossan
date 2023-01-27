package es.gossan.mq.itx.personalize.parlem.paymefy.listeners;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.bi.facturacion.FacturaConceptoBIDTO;
import es.gossan.common.dto.app.bi.facturacion.TipoConcepto;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.co.cobros.CodigoProcesoPagoEnum;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.messages.MessageDevolucionDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.bi.FacturasBIService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.co.IntroCarteraCOService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.paymefy.connector.PaymefyConnector;

@Component("listenerPaymefyDevolucionParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPaymefyDevolucionParlem implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPaymefyDevolucionParlem.class);

    private static final int COD_EXECUTION_SEND_EMAIL_ERROR = 1;
    private static final int MAX_COD_EXECUTION = 10;
    private static final int MAX_HOURS_EXECUTION = 24 * 7; // 7 Días
    private static final String MAIL_PARAM_TITLE = "title";
    private static final String MAIL_PARAM_VALUES = "values";
    private static final String MAIL_VALUE_ERROR = "Error: ";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_NUM_FACTURA = "Factura: ";
    private static final String MAIL_VALUE_COD_CLIENTE = "Cliente: ";

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private ClientesCCService clienteCCBusiness;
    @Autowired
    private FacturasBIService facturaBIBusiness;
    @Autowired
    @Lazy
    private PaymefyConnector paymefyConnector;
    @Autowired
    private IntroCarteraCOService introCarteraCOBusiness;
    @Autowired
    private MailService mailService;
    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        IntroCarteraCODTO introCartera = null;

        try {
            Optional<ParamGSDTO> paramCustomerId = gsParamService.find(FinalParamGSEnum.PAYMEFY_CUSTOMER_ID);
            if (!paramCustomerId.isPresent())
                return ErrorMQBuilder.create.from(this.getClass(), "Falta parámetro " + FinalParamGSEnum.PAYMEFY_CUSTOMER_ID);

            MessageDevolucionDTO messageDevolucion = objectMapper.readValue(message.getMessage().getBytes(),
                    new TypeReference<MessageDevolucionDTO>() {
                    });

            introCartera = new IntroCarteraCODTO();
            introCartera.setCodIntroCartera(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));
            // Aunque en el mapper se considera como id la propiedad codIntroCartera cuando hacemos la petición a través del servicio REST
            // para hacer la búsqueda por id hay que usar la propiedad id
            introCartera.setId(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));

            introCartera = introCarteraCOBusiness.findById(introCartera);

            if (introCartera.getFactura().getId() != null) {
                introCartera.setFactura(facturaBIBusiness.findById(introCartera.getFactura()));
            } else {
                introCartera.getFactura().setFecVencimiento(introCartera.getFecIntro());
                introCartera.getFactura().setConceptos(new ArrayList<>());

                FacturaConceptoBIDTO facturaConcepto = new FacturaConceptoBIDTO();
                facturaConcepto.setDesConcepto("Listado de facturas refinanciadas");
                facturaConcepto.setImpFacturable(introCartera.getImpHaber());
                facturaConcepto.setIndDebe(1);
                facturaConcepto.setTipConcepto(TipoConcepto.CARGOS.getValue());

                introCartera.getFactura().getConceptos().add(facturaConcepto);

                this.conceptosRefinanciacion(introCartera.getFactura().getNumFactura(), introCartera.getFactura().getNumFactura(),
                        introCartera.getFactura().getConceptos());
            }

            introCartera.getFactura().setClienteDTO(clienteCCBusiness.findById(new ClienteCCDTO(introCartera.getCodCliente())));

            Long invoiceId;
            if (messageDevolucion.getDevolucion().getCartera() == null)
                invoiceId = this.buscarCodIntroCarteraOriginalDeuda(introCartera.getCodCliente(), introCartera.getFactura().getNumFactura(),
                        introCartera.getFactura().getId());
            else
                invoiceId = messageDevolucion.getDevolucion().getCartera().getId();

            paymefyConnector.createInvoice(Long.parseLong(paramCustomerId.get().getValor()), invoiceId, messageDevolucion.getDevolucion(),
                    introCartera);

            if (message.getCodEx() > COD_EXECUTION_SEND_EMAIL_ERROR) {
                enviarMail(message.getCodEx(), message.getId(), introCartera.getFactura().getClienteDTO().getId(),
                        introCartera.getFactura().getNumFactura(), null);
            }
        } catch (Exception ex) {
            if (LOGGER.isErrorEnabled())
                LOGGER.error(ex.getMessage(), ex);

            error = ErrorMQBuilder.create.from(this.getClass(), ex);

            Long codCliente = null;
            if (introCartera != null && introCartera.getFactura() != null && introCartera.getFactura().getClienteDTO() != null) {
                codCliente = introCartera.getFactura().getClienteDTO().getId();
            }

            String numFactura = null;
            if (introCartera != null && introCartera.getFactura() != null) {
                numFactura = introCartera.getFactura().getNumFactura();
            }

            tratarError(message, codCliente, numFactura, ex.getMessage());
        }

        return error;
    }

    // El formato para los números de refinanciación es "Refinanciación 10004. Pago 3 de 3. "
    private Long obtenerIdRefinanciacion(String numFactura) throws BusinessException {
        Pattern pattern = null;
        Matcher matcher = null;

        pattern = Pattern.compile("^([\\D]+)(\\d+)(.+)$");
        matcher = pattern.matcher(numFactura);

        if (matcher.matches()) {
            return Long.parseLong(matcher.group(2));
        } else {
            throw new BusinessException("El número de factura " + numFactura + " no es una refinanciación.", null);
        }
    }

    private Long buscarCodIntroCarteraOriginalDeuda(Long codCliente, String numFactura, Long numFactInterno)
            throws BusinessException, DataRuleException, DataErrorException {
        IntroCarteraCODTO introCartera = new IntroCarteraCODTO();
        List<IntroCarteraCODTO> listIntroCartera = null;

        introCartera.setCodCliente(codCliente);

        if (numFactInterno != null) {
            introCartera.addFactura(numFactInterno);
            introCartera.setCodOrigenIntro((long) CodigoProcesoPagoEnum.PASO_COBROS.getId());
        } else {
            introCartera.addNumFactura(numFactura); // Uso numFactura ya que podría ser una refinanciación
            introCartera.setCodOrigenIntro((long) CodigoProcesoPagoEnum.REFINANCIACION.getId());
        }

        listIntroCartera = introCarteraCOBusiness.find(introCartera);

        if (listIntroCartera != null && listIntroCartera.size() == 1) {
            return listIntroCartera.get(0).getId();
        } else {
            throw new BusinessException(
                    "No encontrado codIntroCartera original de la deuda para codCliente " + codCliente + " y numFactura " + numFactura, null);
        }
    }

    // El formato para el número de una refinanciación sera "Refinanciación 10004. Pago 3 de 3. "
    private void conceptosRefinanciacion(String numRefinanciacionOrigen, String numRefinanciacion, List<FacturaConceptoBIDTO> listFacturaConcepto)
            throws BusinessException, DataRuleException, DataErrorException {
        FacturaConceptoBIDTO facturaConcepto = null;
        IntroCarteraCODTO introCartera = null;
        List<IntroCarteraCODTO> listIntroCarteraDTO = null;

        introCartera = new IntroCarteraCODTO();
        introCartera.setIndRefinanciacion(this.obtenerIdRefinanciacion(numRefinanciacion));

        listIntroCarteraDTO = introCarteraCOBusiness.find(introCartera);
        for (IntroCarteraCODTO introCarteraLoop : listIntroCarteraDTO) {
            if (introCarteraLoop.getFactura().getId() == null) {
                this.conceptosRefinanciacion(numRefinanciacionOrigen, introCarteraLoop.getFactura().getNumFactura(), listFacturaConcepto);
            } else {
                facturaConcepto = new FacturaConceptoBIDTO();

                if (numRefinanciacion.contentEquals(numRefinanciacionOrigen)) {
                    facturaConcepto.setDesConcepto(introCarteraLoop.getFactura().getNumFactura());
                } else {
                    facturaConcepto.setDesConcepto(numRefinanciacion + "(" + introCarteraLoop.getFactura().getNumFactura() + ")");
                }

                facturaConcepto.setImpFacturable(0d);
                facturaConcepto.setIndDebe(1);
                facturaConcepto.setTipConcepto(TipoConcepto.CARGOS.getValue());

                listFacturaConcepto.add(facturaConcepto);
            }
        }
    }

    private void tratarError(MessageMQDTO message, Long codCliente, String numFactura, String exception) {
        if (message.getCodEx() == COD_EXECUTION_SEND_EMAIL_ERROR || message.getCodEx() == MAX_COD_EXECUTION) {
            enviarMail(message.getCodEx(), message.getId(), codCliente, numFactura, exception);
        }

        if (message.getCodEx() < MAX_COD_EXECUTION) {
            message.setRelaunch(true);
            message.setRelaunchDate(nextExecution(message.getCodEx() + 1));
        }
    }

    private void enviarMail(int codExecution, long messageId, Long codCliente, String numFactura, String exception) {
        try {
            Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION + "_PAYMEFY_DEVOLUCION_PARLEM");

            if (!email.isPresent() || StringUtils.isBlank(email.get().getValor())) {
                email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION);
            }

            if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {

                TreeMap<String, Object> values = new TreeMap<>();

                values.put(MAIL_VALUE_MENSAJE_ID, messageId);

                if (codCliente != null) {
                    values.put(MAIL_VALUE_COD_CLIENTE, codCliente);
                } else {
                    values.put(MAIL_VALUE_COD_CLIENTE, "No disponible");
                }

                if (StringUtils.isNotBlank(numFactura)) {
                    values.put(MAIL_VALUE_NUM_FACTURA, numFactura);
                } else {
                    values.put(MAIL_VALUE_NUM_FACTURA, "No disponible");
                }

                if (StringUtils.isNotBlank(exception)) {
                    values.put(MAIL_VALUE_ERROR, exception);
                }

                Map<String, Object> params = new HashMap<>();
                params.put(MAIL_PARAM_VALUES, values);

                if (StringUtils.isNotBlank(exception)) {
                    if (codExecution == COD_EXECUTION_SEND_EMAIL_ERROR) {
                        params.put(MAIL_PARAM_TITLE,
                                "Error de provisión. Corrija el problema, el sistema seguirá ejecutando el mensaje durante los próximos días.");
                    } else if (codExecution == MAX_COD_EXECUTION) {

                        params.put(MAIL_PARAM_TITLE,
                                "Error de provisión. Durante los últimos días se ha intentado provisionar pero no ha sido posible, se finaliza la ejecución.");
                    }
                } else {
                    params.put(MAIL_PARAM_TITLE, "Provisión ejecutada con éxito.");
                }

                MailDTO mail = new MailDTO();
                mail.setSubject("Provisión mensaje " + messageId + " en " + this.getClass().getName());
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(email.get().getValor())));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    /**
     * Devuelve la próxima fecha de ejecución dado el código de ejecución del mensaje
     * 
     * @param codExecution
     *            El valor debe de ser mayor o igual 1
     * @return
     */
    private Date nextExecution(int codExecution) {
        double incremento = Math.pow(MAX_HOURS_EXECUTION, 1.0 / (MAX_COD_EXECUTION - 1));

        Calendar calendar = Calendar.getInstance();

        calendar.add(Calendar.MILLISECOND,
                (int) Math.round((Math.pow(incremento, codExecution) - Math.pow(incremento, codExecution - 1.0)) * 3600 * 1000));

        return calendar.getTime();
    }
}
