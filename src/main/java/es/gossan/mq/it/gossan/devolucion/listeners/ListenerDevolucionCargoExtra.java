package es.gossan.mq.it.gossan.devolucion.listeners;

import java.util.Date;
import java.util.List;
import java.util.Optional;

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

import es.gossan.common.dto.app.bi.facturacion.CargosBIDTO;
import es.gossan.common.dto.app.bi.facturacion.ConceptosBIDTO;
import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.common.dto.app.bi.facturacion.PeriodosBIDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.messages.MessageDevolucionDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.it.data.bi.CargosBIService;
import es.gossan.mq.it.data.bi.FacturasBIService;
import es.gossan.mq.it.data.bi.PeriodosBIService;
import es.gossan.mq.it.data.system.GSParamService;

@Component("listenerDevolucionCargoExtra")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerDevolucionCargoExtra implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerDevolucionCargoExtra.class);

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private FacturasBIService facturaBIBusiness;
    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private PeriodosBIService periodosBIService;
    @Autowired
    private CargosBIService cargosBIService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            MessageDevolucionDTO messageDevolucion = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessageDevolucionDTO>() {
            });

            if (messageDevolucion.getDevolucion().getCartera() != null && messageDevolucion.getDevolucion().getCartera().getId() != null) {

                CargosBIDTO cargos = new CargosBIDTO();
                cargos.setCodCliente(messageDevolucion.getDevolucion().getCartera().getCodCliente());
                cargos.setCodIntroCartera(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));

                List<CargosBIDTO> listCargos = cargosBIService.find(cargos);

                if (listCargos == null || listCargos.isEmpty()) {
                    Long codConcepto = null;
                    Double importe = null;
                    boolean recuperarPeridoFactura = false;

                    Optional<ParamGSDTO> param = gsParamService.find(FinalParamGSEnum.IMPPORTE_CARGO_GESTION_DEV_N19);
                    if (param.isPresent())
                        importe = Double.parseDouble(StringUtils.replace(param.get().getValor(), ",", "."));

                    param = gsParamService.find(FinalParamGSEnum.COD_CONCEPTO_DEV_N19);
                    if (param.isPresent())
                        codConcepto = Long.parseLong(StringUtils.trim(param.get().getValor()));

                    param = gsParamService.find(FinalParamGSEnum.GESTION_DEV_PERIODO_FACTURA);
                    recuperarPeridoFactura = param.isPresent();

                    if (importe == null) {
                        throw new BusinessException(new StringBuilder("Error al aplicar el cargo Extra: no existe el parámetro ")
                                .append(FinalParamGSEnum.IMPPORTE_CARGO_GESTION_DEV_N19.getKey()).toString(), null);
                    }

                    if (codConcepto == null) {
                        throw new BusinessException(new StringBuilder("Error al aplicar el cargo Extra: no existe el parámetro ")
                                .append(FinalParamGSEnum.COD_CONCEPTO_DEV_N19.getKey()).toString(), null);
                    }

                    PeriodosBIDTO periodo = null;
                    if (recuperarPeridoFactura && messageDevolucion.getDevolucion().getCartera().getFactura() != null
                            && messageDevolucion.getDevolucion().getCartera().getFactura().getId() != null) {
                        FacturaBIDTO f = facturaBIBusiness.findHeader(messageDevolucion.getDevolucion().getCartera().getFactura());
                        if (f != null && f.getCodPeriodo() != null) {
                            periodo = periodosBIService.findById(new PeriodosBIDTO(f.getCodPeriodo()));
                        }
                    }

                    if (periodo == null) {
                        periodo = new PeriodosBIDTO();
                        periodo.setCodCliente(messageDevolucion.getDevolucion().getCartera().getCodCliente());
                        periodo = periodosBIService.obtenerSiguientePeriodoAFacturarCliente(periodo);
                    }

                    if (periodo == null) {
                        throw new BusinessException(new StringBuilder("Error al aplicar el cargo Extra: no existe periodo")
                                .append(messageDevolucion.getDevolucion().getRefInterna()).toString(), null);
                    }

                    cargos = new CargosBIDTO();
                    cargos.setPeriodo(periodo);
                    cargos.setCodCliente(messageDevolucion.getDevolucion().getCartera().getCodCliente());
                    cargos.setNumCargo(1l);
                    cargos.setCodAbonado(-1l);
                    cargos.setImpCargo(importe);
                    cargos.setIndDebe(1);
                    cargos.setCodModulo(1l);
                    cargos.setFecCargos(new Date());
                    cargos.setConcepto(new ConceptosBIDTO());
                    cargos.getConcepto().setId(codConcepto);
                    cargos.setNumUnidades(1d);
                    cargos.setNumFactinterno(0l); // Si facturado numero interno de la factura, sino pues un 0
                    cargos.setIndFacturable(1);
                    cargos.setCodIntroCartera(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));
                    cargosBIService.create(cargos);
                }
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            relanzarMensaje(message);
        }

        return error;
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
