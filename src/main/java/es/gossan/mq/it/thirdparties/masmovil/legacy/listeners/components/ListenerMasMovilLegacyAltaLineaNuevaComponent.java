package es.gossan.mq.it.thirdparties.masmovil.legacy.listeners.components;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.it.telefonia.movil.LineaTelefonicaDTO;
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
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.MasMovilPostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.masmovil.legacy.connector.MasMovilLegacyConnector;

@Deprecated
public class ListenerMasMovilLegacyAltaLineaNuevaComponent implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerMasMovilLegacyAltaLineaNuevaComponent.class);

    @Autowired
    private MasMovilLegacyConnector masMovilConnector;
    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    private MasMovilPostCreateLineAbonadoAction masMovilPostCreateLineAbonadoAction;

    public ListenerMasMovilLegacyAltaLineaNuevaComponent(MasMovilPostCreateLineAbonadoAction masMovilPostCreateLineAbonadoAction) {
        this.masMovilPostCreateLineAbonadoAction = masMovilPostCreateLineAbonadoAction;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            String referenciaCliente = (String) values.get(ConstantesMQ.AttributesJSON.REFRENCIA);
            String iccid = (String) values.get(ConstantesMQ.AttributesJSON.ICCID);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            LineaTelefonicaDTO filtroBuscarLineaNueva = new LineaTelefonicaDTO();
            filtroBuscarLineaNueva.setReferenciaCliente(referenciaCliente);
            filtroBuscarLineaNueva.setIcc(iccid);

            List<LineaTelefonicaDTO> list = masMovilConnector.findLine(filtroBuscarLineaNueva);
            if (list != null && !list.isEmpty()) {
                LineaTelefonicaDTO linea = list.get(0);
                AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
                abonado.setTxtTerminal(linea.getTelefono());
                abonado.setFechaOperacion(new Date());

                masMovilPostCreateLineAbonadoAction.configure(abonado);

                actualizarAtributoEstadoTelefonia(abonado);

                return error;
            }

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        relanzarMensaje(message);

        return error;
    }

    private void actualizarAtributoEstadoTelefonia(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO atributoEnCurso = new AbonadoAtributoCCDTO(abonado,
                new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        atributoEnCurso.setName(ConstantesMQ.Messages.ALTA_LINEA_FINALIZADA);
        abonadosAtributosCCService.persistir(atributoEnCurso);
    }

    private void relanzarMensaje(MessageMQDTO message) {
        try {
            messageMQService.create(new MessageMQDTO(message.getMessage(), new QueueMQDTO(ConstantesMQ.Queues.LINEA_NUEVA)));
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

}
