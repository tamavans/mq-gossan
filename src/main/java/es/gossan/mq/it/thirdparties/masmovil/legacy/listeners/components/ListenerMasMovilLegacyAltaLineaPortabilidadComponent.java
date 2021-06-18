package es.gossan.mq.it.thirdparties.masmovil.legacy.listeners.components;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.it.telefonia.masmovil.MasMovilConstantes;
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
public class ListenerMasMovilLegacyAltaLineaPortabilidadComponent implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerMasMovilLegacyAltaLineaPortabilidadComponent.class);

    @Autowired
    private MasMovilLegacyConnector masMovilConnector;
    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    private MasMovilPostCreateLineAbonadoAction masMovilPostCreateLineAbonadoAction;

    private SimpleDateFormat formatoFechaMasMovil = new SimpleDateFormat(MasMovilConstantes.Formatos.FECHA_PORTABILIDAD);

    public ListenerMasMovilLegacyAltaLineaPortabilidadComponent(MasMovilPostCreateLineAbonadoAction masMovilPostCreateLineAbonadoAction) {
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
            String codContrato = (String) values.get(ConstantesMQ.AttributesJSON.COD_CONTRATO);

            LineaTelefonicaDTO filtroBuscarLineaNueva = new LineaTelefonicaDTO();
            filtroBuscarLineaNueva.setReferenciaCliente(referenciaCliente);
            filtroBuscarLineaNueva.setIcc(iccid);

            LineaTelefonicaDTO lineaEnPortabilidad = masMovilConnector.consultaDetallePortabilidades(codContrato);
            if (lineaEnPortabilidad != null) {
                if (MasMovilConstantes.Estados.Fase.S.name().equals(lineaEnPortabilidad.getIdEstado())) {

                    try {
                        Date fechaCambio = formatoFechaMasMovil.parse(lineaEnPortabilidad.getFechaVentanaCambio());
                        AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
                        abonado.setFechaOperacion(fechaCambio);
                        abonado.setTxtTerminal(lineaEnPortabilidad.getTelefono());
                        masMovilPostCreateLineAbonadoAction.configure(abonado);

                        actualizarAtributoEstadoTelefonia(abonado, ConstantesMQ.Messages.PORTABILIDAD_LINEA_FINALIZADA);
                        return error;
                    } catch (ParseException ex) {
                        error = ErrorMQBuilder.create.from(this.getClass(), "Error al recuperar la fecha de ventana de cambio.");
                    }
                } else {
                    if (MasMovilConstantes.Estados.Fase.E.name().equals(lineaEnPortabilidad.getIdEstado())) {
                        AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
                        actualizarAtributoEstadoTelefonia(abonado, "Portabilidad RECHAZADA");
                        return error;
                    }
                }
            }

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        relanzarMensaje(message);

        return error;

    }

    private void actualizarAtributoEstadoTelefonia(AbonadosCCDTO abonado, String message) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO atributoEnCurso = new AbonadoAtributoCCDTO(abonado,
                new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        atributoEnCurso.setName(message);
        abonadosAtributosCCService.persistir(atributoEnCurso);
    }

    private void relanzarMensaje(MessageMQDTO message) {
        try {
            messageMQService.create(new MessageMQDTO(message.getMessage(), new QueueMQDTO(ConstantesMQ.Queues.LINEA_PORTABILIDAD)));
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

}
