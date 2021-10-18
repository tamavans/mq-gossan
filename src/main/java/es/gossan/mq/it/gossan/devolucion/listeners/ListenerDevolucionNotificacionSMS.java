package es.gossan.mq.it.gossan.devolucion.listeners;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.bi.facturacion.PeriodosBIDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.sms.SMSDTO;
import es.gossan.common.dto.app.co.cobros.CarteraCODTO;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.ra.alarmas.AlarmasRADTO;
import es.gossan.common.dto.app.sp.incidencias.AsignacionesSPDTO;
import es.gossan.common.dto.app.sp.incidencias.EstadosSPDTO;
import es.gossan.common.dto.app.sp.incidencias.IncidenciasPasosSPDTO;
import es.gossan.common.dto.app.sp.incidencias.IncidenciasSPDTO;
import es.gossan.common.dto.app.sp.incidencias.MensajesSPDTO;
import es.gossan.common.dto.app.sp.incidencias.TiposSPDTO;
import es.gossan.common.dto.app.sp.incidencias.TrabajosSPDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.messages.MessageDevolucionDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.it.comunication.SmsService;
import es.gossan.mq.it.data.bi.FacturasBIService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.co.CarteraCOService;
import es.gossan.mq.it.data.co.IntroCarteraCOService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.ra.AlarmasRAService;
import es.gossan.mq.it.data.sp.IncidenciasPasosSPService;
import es.gossan.mq.it.data.sp.MensajesSPService;
import es.gossan.mq.it.data.system.GSParamService;

@Component("listenerDevolucionNotificacionSMS")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerDevolucionNotificacionSMS implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerDevolucionNotificacionSMS.class);

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private IntroCarteraCOService introCarteraCOBusiness;
    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private IncidenciasPasosSPService incidenciasPasosSPService;
    @Autowired
    private MensajesSPService mensajesSPService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;
    @Autowired
    private CarteraCOService carteraCOService;
    @Autowired
    private AlarmasRAService alarmasRAService;
    @Autowired
    private SmsService smsService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private FacturasBIService facturasBIService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            MessageDevolucionDTO messageDevolucion = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessageDevolucionDTO>() {
            });

            Optional<ParamGSDTO> param = null;
            Long estado = null;
            Long tipo = null;
            Long trabajo = null;
            Long trabajoPost = null;
            Long codasignacion = null;
            List<IncidenciasPasosSPDTO> list = null;
            String telefono;

            param = gsParamService.find(FinalParamGSEnum.GESTIONDEUDA_ESTADO);
            if (!param.isPresent())
                throw new BusinessException(
                        new StringBuilder("No existe el parámetro ").append(FinalParamGSEnum.GESTIONDEUDA_ESTADO.getKey()).toString(), null);

            estado = Long.parseLong(param.get().getValor().trim());

            param = gsParamService.find(FinalParamGSEnum.GESTIONDEUDA_TIPO);
            if (!param.isPresent())
                throw new BusinessException(
                        new StringBuilder("No existe el parámetro ").append(FinalParamGSEnum.GESTIONDEUDA_TIPO.getKey()).toString(), null);

            tipo = Long.parseLong(param.get().getValor().trim());

            param = gsParamService.find(FinalParamGSEnum.GESTIONDEUDA_TRABAJO);
            if (!param.isPresent())
                throw new BusinessException(
                        new StringBuilder("No existe el parámetro ").append(FinalParamGSEnum.GESTIONDEUDA_TRABAJO.getKey()).toString(), null);

            trabajo = Long.parseLong(param.get().getValor().trim());

            param = gsParamService.find(FinalParamGSEnum.GESTIONDEUDA_ASIGNA);
            if (!param.isPresent())
                throw new BusinessException(
                        new StringBuilder("No existe el parámetro ").append(FinalParamGSEnum.GESTIONDEUDA_ASIGNA.getKey()).toString(), null);

            codasignacion = Long.parseLong(param.get().getValor().trim());

            param = gsParamService.find(FinalParamGSEnum.GESTIONDEUDA_TRABAJO_POST);
            if (!param.isPresent())
                throw new BusinessException(
                        new StringBuilder("No existe el parámetro ").append(FinalParamGSEnum.GESTIONDEUDA_TRABAJO_POST.getKey()).toString(), null);

            trabajoPost = Long.parseLong(param.get().getValor().trim());

            IntroCarteraCODTO introCartera = new IntroCarteraCODTO();
            introCartera.setId(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));

            introCartera = introCarteraCOBusiness.findById(introCartera);

            if (introCartera != null && introCartera.getCodIncidencia() != null) {

                IncidenciasPasosSPDTO filtro = new IncidenciasPasosSPDTO();
                filtro.setIncidencia(new IncidenciasSPDTO(introCartera.getCodIncidencia()));
                filtro.setEstado(new EstadosSPDTO(estado));
                filtro.setTipo(new TiposSPDTO(tipo));
                filtro.setTrabajo(new TrabajosSPDTO(trabajo));
                filtro.setAsignaciones(new ArrayList<>());
                filtro.getAsignaciones().add(new AsignacionesSPDTO(codasignacion));

                list = incidenciasPasosSPService.find(filtro);

                if (list != null && !list.isEmpty()) {

                    list.get(0).getIncidencia().setCliente(clientesCCService.findById(list.get(0).getIncidencia().getCliente()));

                    if (list.get(0).getIncidencia().getFactura() != null && list.get(0).getIncidencia().getFactura().getId() != null) {
                        list.get(0).getIncidencia().setFactura(facturasBIService.findById(list.get(0).getIncidencia().getFactura()));
                    }

                    telefono = obtenerNumeroTelefono(list.get(0).getIncidencia().getCliente());

                    if (telefono != null) {

                        SMSDTO sms = new SMSDTO();
                        sms.setDestinatario(telefono);
                        sms.setMensaje(
                                parseoIncidenciaTxtSMS(parseoGeneralTxtSMS(obtenerTxtSMS(list.get(0).getIncidencia().getCliente())), list.get(0)));
                        sms.setCertificado(false);

                        smsService.enviar(sms);

                        // Avanazar la incidencia para marcarla como procesada (sp_inciencias_pasos y sp_incidencias_asignaciones)
                        IncidenciasPasosSPDTO incidencia = null;

                        incidencia = new IncidenciasPasosSPDTO();
                        incidencia.setIncidencia(list.get(0).getIncidencia());
                        incidencia.setCodSeq(list.get(0).getCodSeq());
                        incidencia.setTrabajo(new TrabajosSPDTO(trabajoPost));

                        incidenciasPasosSPService.anvanzarIncidenciaTrabajo(incidencia);

                        AlarmasRADTO alarma = null;

                        alarma = new AlarmasRADTO();
                        alarma.setCliente(list.get(0).getIncidencia().getCliente());
                        alarma.setPeriodo(new PeriodosBIDTO(0l));
                        alarma.setBoolEjecutado(1);
                        alarma.setNumCaducidad(1l);
                        alarma.setImpAlarma(0d);
                        alarma.setTxtDirmail("smsto:" + sms.getDestinatario());
                        alarma.setTxtSubject(sms.getMensaje());
                        alarma.setFecIntro(new Date());
                        alarma.setBoolCorteSoftsitch(0);
                        alarma.setNumIntentosSnmp(0l);
                        alarma.setCodTipAlarma(0l);
                        alarma = alarmasRAService.create(alarma);

                        // Por defecto al crear la alarma la FecEjecucion va nula, actualizo para establecer la fecha
                        alarmasRAService.updateProcesoEnvioAlarmaCliente(alarma);
                    }
                }
            }

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            relanzarMensaje(message);
        }

        return error;
    }

    private String obtenerNumeroTelefono(ClienteCCDTO cliente) {
        String telefono = null;

        if (cliente.getTxtNumtelf1() != null) {
            telefono = cliente.getTxtNumtelf1().trim();
            telefono = StringUtils.replace(telefono, " ", "");
            telefono = StringUtils.replace(telefono, "-", "");

            if (telefono.length() > 9) {
                telefono = telefono.substring(0, 9);
            }

            try {
                Long.parseLong(telefono);

                if (!telefono.startsWith("6") && !telefono.startsWith("71") && !telefono.startsWith("72") && !telefono.startsWith("73")
                        && !telefono.startsWith("74")) {
                    telefono = null;
                }
            } catch (Exception ex) {
                telefono = null;
                LOGGER.info(new StringBuilder("El cliente ").append(cliente.getId()).append(" tiene como número de teléfono 1 una cadena no válida.")
                        .toString());
            }
        }

        if (telefono == null && cliente.getTxtNumtelf2() != null) {
            telefono = cliente.getTxtNumtelf2().trim();
            telefono = StringUtils.replace(telefono, " ", "");
            telefono = StringUtils.replace(telefono, "-", "");

            if (telefono.length() > 9) {
                telefono = telefono.substring(0, 9);
            }

            try {
                Long.parseLong(telefono);

                if (!telefono.startsWith("6") && !telefono.startsWith("71") && !telefono.startsWith("72") && !telefono.startsWith("73")
                        && !telefono.startsWith("74")) {
                    telefono = null;
                }
            } catch (Exception ex) {
                telefono = null;
                LOGGER.info(new StringBuilder("El cliente ").append(cliente.getId()).append(" tiene como número de teléfono 2 una cadena no válida.")
                        .toString());
            }
        }

        return telefono;
    }

    private String obtenerTxtSMS(ClienteCCDTO cliente) throws BusinessException, DataErrorException, DataRuleException {
        String txtSMS = null;

        txtSMS = obtenerTxtSMSCliente(cliente);

        if (StringUtils.isBlank(txtSMS)) {
            txtSMS = obtenerTxtSMSGsParam(FinalParamGSEnum.GESTIONDEUDA_MENSAJE_SMS.toString());
        }

        if (StringUtils.isBlank(txtSMS)) {
            throw new BusinessException("No se ha podido obtener el texto del SMS a enviar.", null);
        }

        return txtSMS;
    }

    private String obtenerTxtSMSCliente(ClienteCCDTO cliente) throws DataRuleException, DataErrorException {
        ClienteAtributoCCDTO clienteAtributo = new ClienteAtributoCCDTO();
        List<ClienteAtributoCCDTO> clienteAtributoList;

        clienteAtributo.setCliente(cliente);
        clienteAtributo.setAtributo(new AtributosDTO(Constantes.Atributos.LOCALE_CLIENTE));

        clienteAtributoList = clienteAtributoCCService.find(clienteAtributo);

        if (clienteAtributoList == null || clienteAtributoList.isEmpty()) {
            return null;
        } else {
            return obtenerTxtSMSGsParam(FinalParamGSEnum.GESTIONDEUDA_MENSAJE_SMS + "_" + clienteAtributoList.get(0).getValue());
        }
    }

    private String obtenerTxtSMSGsParam(String txtParam) throws DataErrorException, DataRuleException {
        Optional<ParamGSDTO> param = null;
        String txtSMS = null;

        param = gsParamService.find(txtParam);
        if (param.isPresent()) {
            MensajesSPDTO sms = new MensajesSPDTO();
            sms.setId(Long.parseLong(param.get().getValor().trim()));
            sms = mensajesSPService.findById(sms);
            txtSMS = sms.getName();
        }

        return txtSMS;
    }

    private String parseoGeneralTxtSMS(String txtSMS) {
        SimpleDateFormat sdf = new SimpleDateFormat(GosFormatter.Date.DATE_FORMAT);
        GregorianCalendar gc = null;
        if (StringUtils.indexOf(txtSMS, "|FECHA|") >= 0) {
            gc = new GregorianCalendar();
            txtSMS = StringUtils.replace(txtSMS, "|FECHA|", sdf.format(gc.getTime()));
        }
        if (StringUtils.indexOf(txtSMS, "|FECHA+1|") >= 0) {
            gc = new GregorianCalendar();
            gc.add(Calendar.DAY_OF_YEAR, 1);
            txtSMS = StringUtils.replace(txtSMS, "|FECHA+1|", sdf.format(gc.getTime()));
        }
        if (StringUtils.indexOf(txtSMS, "|FECHA+2|") >= 0) {
            gc = new GregorianCalendar();
            gc.add(Calendar.DAY_OF_YEAR, 2);
            txtSMS = StringUtils.replace(txtSMS, "|FECHA+2|", sdf.format(gc.getTime()));
        }
        if (StringUtils.indexOf(txtSMS, "|FECHA+3|") >= 0) {
            gc = new GregorianCalendar();
            gc.add(Calendar.DAY_OF_YEAR, 3);
            txtSMS = StringUtils.replace(txtSMS, "|FECHA+3|", sdf.format(gc.getTime()));
        }
        if (StringUtils.indexOf(txtSMS, "|FECHA+4|") >= 0) {
            gc = new GregorianCalendar();
            gc.add(Calendar.DAY_OF_YEAR, 4);
            txtSMS = StringUtils.replace(txtSMS, "|FECHA+4|", sdf.format(gc.getTime()));
        }
        if (StringUtils.indexOf(txtSMS, "|FECHA+5|") >= 0) {
            gc = new GregorianCalendar();
            gc.add(Calendar.DAY_OF_YEAR, 5);
            txtSMS = StringUtils.replace(txtSMS, "|FECHA+5|", sdf.format(gc.getTime()));
        }
        if (StringUtils.indexOf(txtSMS, "|FECHA+6|") >= 0) {
            gc = new GregorianCalendar();
            gc.add(Calendar.DAY_OF_YEAR, 6);
            txtSMS = StringUtils.replace(txtSMS, "|FECHA+6|", sdf.format(gc.getTime()));
        }
        if (StringUtils.indexOf(txtSMS, "|FECHA+7|") >= 0) {
            gc = new GregorianCalendar();
            gc.add(Calendar.DAY_OF_YEAR, 7);
            txtSMS = StringUtils.replace(txtSMS, "|FECHA+7|", sdf.format(gc.getTime()));
        }

        return txtSMS;
    }

    private String parseoIncidenciaTxtSMS(String txtSMS, IncidenciasPasosSPDTO incidenciaPasos)
            throws BusinessException, DataErrorException, DataRuleException {
        DecimalFormat fdc = new DecimalFormat(GosFormatter.Numerics.DEF_DECIMAL_FORMATO);

        if (StringUtils.indexOf(txtSMS, "|ACUMDEUDA|") >= 0) {
            CarteraCODTO co = new CarteraCODTO();
            co.setCodCliente(incidenciaPasos.getIncidencia().getCliente().getId());
            txtSMS = StringUtils.replace(txtSMS, "|ACUMDEUDA|",
                    fdc.format(carteraCOService.obtenerImporteClienteCartera(new ClienteCCDTO(co.getCodCliente()))));
        }

        if (StringUtils.indexOf(txtSMS, "|DEUDADEV|") >= 0) {
            List<Double> valorDeuda = introCarteraCOBusiness.obtenerImporteIncidencia(incidenciaPasos.getIncidencia());

            if (valorDeuda == null || valorDeuda.isEmpty())
                throw new BusinessException((new StringBuilder("No se ha encontrado el valor de la deuda para la incidencia "))
                        .append(incidenciaPasos.getIncidencia().getId()).toString(), null);

            txtSMS = StringUtils.replace(txtSMS, "|DEUDADEV|", fdc.format(valorDeuda.get(0)));
        }

        Pattern pattern = Pattern.compile("\\|DEUDADEV\\+([0-9]+|[0-9]+[\\.,\\,][0-9]+)\\|");
        Matcher matcher = pattern.matcher(txtSMS);

        if (matcher.find()) {
            List<Double> valorDeuda = introCarteraCOBusiness.obtenerImporteIncidencia(incidenciaPasos.getIncidencia());

            if (valorDeuda == null || valorDeuda.isEmpty())
                throw new BusinessException((new StringBuilder("No se ha encontrado el valor de la deuda para la incidencia "))
                        .append(incidenciaPasos.getIncidencia().getId()).toString(), null);

            txtSMS = matcher.replaceAll(fdc.format(valorDeuda.get(0) + Double.parseDouble(matcher.group(1).replace(",", "."))));
        }

        if (StringUtils.indexOf(txtSMS, "|NUMFACTURA|") >= 0) {
            txtSMS = StringUtils.replace(txtSMS, "|NUMFACTURA|", incidenciaPasos.getIncidencia().getFactura().getNumFactura());
        }

        if (StringUtils.indexOf(txtSMS, "|CODCLIENTE|") >= 0) {
            txtSMS = StringUtils.replace(txtSMS, "|CODCLIENTE|", incidenciaPasos.getIncidencia().getCliente().getId().toString());
        }

        return txtSMS;
    }

    private void relanzarMensaje(MessageMQDTO message) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            MessageDevolucionDTO messageDevolucion = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessageDevolucionDTO>() {
            });

            // Relanzamos el mensaje sólo si el código de ejecución es menos de 4
            if (messageDevolucion.getCodEjecucion() < 4) {
                messageDevolucion.setCodEjecucion(messageDevolucion.getCodEjecucion() + 1);

                messageMQService
                        .create(new MessageMQDTO(mapper.writeValueAsString(messageDevolucion), new QueueMQDTO(ConstantesMQ.Queues.DEVOLUCION)));
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }
}
