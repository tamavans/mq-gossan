package es.gossan.mq.it.thirdparties.paymefy.listeners;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.PostConstruct;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.common.dto.app.bi.facturacion.FacturaConceptoBIDTO;
import es.gossan.common.dto.app.bi.facturacion.TipoConcepto;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.co.cobros.CodigoProcesoPagoEnum;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.messages.MessageDevolucionDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.ErrorManager;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.it.data.bi.FacturasBIService;
import es.gossan.mq.it.data.bi.NumSerieBIService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.co.IntroCarteraCOService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.ge.PaisGEService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.paymefy.connector.PaymefyConnector;

@Component("listenerPaymefyDevolucion")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPaymefyDevolucion implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPaymefyDevolucion.class);

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private FacturasBIService facturasBIService;
    @Autowired
    private PaymefyConnector paymefyConnector;
    @Autowired
    private IntroCarteraCOService introCarteraCOBusiness;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ErrorManager errorManager;
    @Autowired
    private NumSerieBIService numSerieBIService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;
    @Autowired
    private PaisGEService paisGEService;

    @PostConstruct
    public void ini() throws DataErrorException {
        Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION + "_PAYMEFY_DEVOLUCION");

        if (email.isPresent()) {
            errorManager.setNotificationEmail(email.get().getValor());
        }
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        IntroCarteraCODTO introCartera = null;

        try {
            MessageDevolucionDTO messageDevolucion = objectMapper.readValue(message.getMessage().getBytes(),
                    new TypeReference<MessageDevolucionDTO>() {
                    });

            introCartera = new IntroCarteraCODTO();
            introCartera.setCodIntroCartera(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));
            // Aunque en el mapper se considera como id la propiedad codIntroCartera cuando hacemos la petición a través del servicio REST
            // para hacer la búsqueda por id hay que usar la propiedad id
            introCartera.setId(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));

            introCartera = introCarteraCOBusiness.findById(introCartera);

            configureFactura(introCartera);

            Long invoiceId;
            if (messageDevolucion.getDevolucion().getCartera() == null)
                invoiceId = this.buscarCodIntroCarteraOriginalDeuda(introCartera.getCodCliente(), introCartera.getFactura().getNumFactura(),
                        introCartera.getFactura().getId());
            else
                invoiceId = messageDevolucion.getDevolucion().getCartera().getId();

            paymefyConnector.createInvoice(invoiceId, collectorAlias(introCartera.getFactura()), messageDevolucion.getDevolucion(), introCartera);

            ErrorManager.Dto errorManagerDto = new ErrorManager.Dto();

            errorManagerDto.setCodCliente(introCartera.getFactura().getClienteDTO().getId());
            errorManagerDto.setNumFactura(introCartera.getFactura().getNumFactura());

            errorManager.trySuccess(message, errorManagerDto, this.getClass().getName());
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

            ErrorManager.Dto errorManagerDto = new ErrorManager.Dto();

            errorManagerDto.setCodCliente(codCliente);
            errorManagerDto.setNumFactura(numFactura);

            errorManager.tryError(message, errorManagerDto, this.getClass().getName(), ex.getMessage());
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

    private String collectorAlias(FacturaBIDTO factura) {
        if (factura.getNumSerieBIDTO() == null || StringUtils.isBlank(factura.getNumSerieBIDTO().getAliasPaymefy())) {
            return null;
        } else {
            return factura.getNumSerieBIDTO().getAliasPaymefy();
        }
    }

    private ClienteCCDTO configureCliente(long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = clientesCCService.findById(new ClienteCCDTO(codCliente));

        if (cliente.getAtributos() == null)
            cliente.setAtributos(clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId()))));

        return cliente;
    }

    private void configureFactura(IntroCarteraCODTO introCartera) throws DataRuleException, DataErrorException, BusinessException {
        if (introCartera.getFactura().getId() != null) {
            introCartera.setFactura(facturasBIService.findById(introCartera.getFactura()));
        } else {
            introCartera.getFactura().setFecVencimiento(introCartera.getFecIntro());
            introCartera.getFactura().setConceptos(new ArrayList<>());

            FacturaConceptoBIDTO facturaConcepto = new FacturaConceptoBIDTO();
            facturaConcepto.setDesConcepto("Listado de facturas refinanciadas");
            facturaConcepto.setImpFacturable(introCartera.getImpHaber());
            facturaConcepto.setIndDebe(1);
            facturaConcepto.setTipConcepto(TipoConcepto.CARGOS.getValue());

            introCartera.getFactura().getConceptos().add(facturaConcepto);

            conceptosRefinanciacion(introCartera.getFactura().getNumFactura(), introCartera.getFactura().getNumFactura(),
                    introCartera.getFactura().getConceptos());
        }

        introCartera.getFactura().setClienteDTO(configureCliente(introCartera.getCodCliente()));

        if (introCartera.getFactura().getNumSerieBIDTO() != null //
                && introCartera.getFactura().getNumSerieBIDTO().getId() != null //
                && introCartera.getFactura().getNumSerieBIDTO().getId() > 0) {
            introCartera.getFactura().setNumSerieBIDTO(numSerieBIService.findById(introCartera.getFactura().getNumSerieBIDTO()));
        }

        introCartera.getFactura().getLocalidad().setPaisGEDTO(paisGEService.findById(introCartera.getFactura().getLocalidad().getPaisGEDTO()));
    }
}
