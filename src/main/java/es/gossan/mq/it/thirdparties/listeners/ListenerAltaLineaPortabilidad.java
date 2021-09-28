package es.gossan.mq.it.thirdparties.listeners;

import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class ListenerAltaLineaPortabilidad implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAltaLineaPortabilidad.class);

    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    private AbonadosCCService abonadosCCService;

    private PhoneAPIConnector servicePhoneConnector;
    private PostCreateLineAbonadoAction postCreateLineAbonadoAction;

    public ListenerAltaLineaPortabilidad(PhoneAPIConnector servicePhoneConnector, PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        this.servicePhoneConnector = servicePhoneConnector;
        this.postCreateLineAbonadoAction = postCreateLineAbonadoAction;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();
        String idOrden = (String) values.get(ConstantesMQ.AttributesJSON.ID);
        String iccid = (String) values.get(ConstantesMQ.AttributesJSON.ICCID);
        String idCustomer = (String) values.get(ConstantesMQ.AttributesJSON.REFRENCIA);
        String phone = (String) values.get(ConstantesMQ.AttributesJSON.PHONE);
        int codEjecucion = values.get(ConstantesMQ.AttributesJSON.COD_EJECUCION) == null ? 0
                : ((Number) values.get(ConstantesMQ.AttributesJSON.COD_EJECUCION)).intValue();

        try {
            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado == null)
                throw new DataErrorException("No existe el abonado");

            if (validaciones(abonado)) {
                LineInfo lineToSearch = new LineInfo(LineInfo.Action.PORT_LINE);
                lineToSearch.setId(idOrden);
                lineToSearch.setCustomerId(idCustomer);
                lineToSearch.setIccid(iccid);
                lineToSearch.setPhone(phone);
                Optional<LineInfo> lineInfo = servicePhoneConnector.statusLine(lineToSearch);

                if (lineInfo.isPresent()) {
                    if (StringUtils.isNotBlank(lineInfo.get().getId())) {
                        idOrden = lineInfo.get().getId();
                    }

                    if (lineInfo.get().getStatus().equals(LineInfo.Status.ACTIVE)) {
                        abonado = new AbonadosCCDTO(codAbonado);
                        abonado.setFechaOperacion(Date.from(lineInfo.get().getPortDate().atStartOfDay(ZoneId.systemDefault()).toInstant()));
                        abonado.setTxtTerminal(lineInfo.get().getPhone());
                        postCreateLineAbonadoAction.configure(abonado);

                        actualizarAtributoEstadoTelefonia(abonado, ConstantesMQ.Messages.PORTABILIDAD_LINEA_FINALIZADA);
                        return error;

                    } else if (lineInfo.get().getStatus().equals(LineInfo.Status.REJECTED)) {
                        abonado = new AbonadosCCDTO(codAbonado);
                        actualizarAtributoEstadoTelefonia(abonado, ConstantesMQ.Messages.PORTABILIDAD_LINEA_RECHAZADA);
                        return error;
                    }
                }
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        relanzarMensaje(error, codAbonado, idOrden, iccid, idCustomer, phone, codEjecucion);

        return error;

    }

    protected boolean validaciones(AbonadosCCDTO abonado) throws DataErrorException {
        if (abonado.getFecInstalacion() != null)
            throw new DataErrorException("Abonado ya instalado");

        return true;
    }

    private void actualizarAtributoEstadoTelefonia(AbonadosCCDTO abonado, String message) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO atributoEnCurso = new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        atributoEnCurso.setName(message);
        abonadosAtributosCCService.persistir(atributoEnCurso);
    }

    private void relanzarMensaje(ErrorMQDTO error, Long codAbonado, String idOrden, String iccid, String idCustomer, String phone, int codEjecucion) {
        try {
            if (error == null)
                codEjecucion = -1;

            if (codEjecucion < 4) {
                Map<String, Object> valuesForMessage = new HashMap<>();
                valuesForMessage.put(ConstantesMQ.AttributesJSON.ID, idOrden);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.ICCID, iccid);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.REFRENCIA, idCustomer);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.PHONE, phone);
                valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_EJECUCION, ++codEjecucion);

                messageMQService.create(
                        new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.LINEA_PORTABILIDAD)));
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

}
