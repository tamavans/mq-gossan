package es.gossan.mq.it.thirdparties.masmovil.legacy.listeners.components;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.it.telefonia.movil.ClienteTelfoniaDTO;
import es.gossan.common.dto.app.it.telefonia.movil.LineaTelefonicaDTO;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.AltaLineaMovilNueva;
import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.AltaLineaMovilPortabilidad;
import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.MasMovilAbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.masmovil.legacy.connector.MasMovilLegacyConnector;

@Deprecated
public class ListenerMasMovilLegacyAltaAbonadoComponent implements ActionListener {

    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private MasMovilLegacyConnector masMovilConnector;
    @Autowired
    private AltaLineaMovilNueva altaLineaMovilNueva;
    @Autowired
    private AltaLineaMovilPortabilidad altaLineaMovilPortabilidad;
    @Autowired
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;
    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    private MasMovilAbonadoServiceLocator masMovilAbonadoServiceLocator;

    public ListenerMasMovilLegacyAltaAbonadoComponent(MasMovilAbonadoServiceLocator masMovilAbonadoServiceLocator) {
        this.masMovilAbonadoServiceLocator = masMovilAbonadoServiceLocator;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado != null) {
                configureAttributes(abonado);

                if (!procesoEnCurso(abonado)) {

                    List<AbonadoServicioCCDTO> serviciosContratados = masMovilAbonadoServiceLocator.acquireServices(abonado);
                    if (serviciosContratados != null && !serviciosContratados.isEmpty()) {

                        if (tienenServiciosContrtadosEnMasMovil(serviciosContratados)) {
                            ClienteCCDTO cliente = clientesCCService.findById(abonado.getCliente());

                            abonado.setCliente(cliente);
                            abonado.setServicios(serviciosContratados);

                            ClienteTelfoniaDTO clienteRegistradoEnMasMovil = altaCliente(cliente);

                            if (!existeLineaEnMM(abonado, cliente, clienteRegistradoEnMasMovil)) {

                                if (UtilsEnum.instance.esTelefono(abonado.getTxtTerminal())) {
                                    LineaTelefonicaDTO lineaPortada = altaLineaMovilPortabilidad.crear(clienteRegistradoEnMasMovil, abonado);
                                    crearMensajeEnColaDePortabilidad(abonado, clienteRegistradoEnMasMovil, lineaPortada);
                                } else {
                                    LineaTelefonicaDTO lineaNueva = altaLineaMovilNueva.crear(clienteRegistradoEnMasMovil, abonado);
                                    crearMensajeEnColaDeAlta(abonado, clienteRegistradoEnMasMovil, lineaNueva);
                                }
                            }
                        }
                    }
                }
            } else {
                error = ErrorMQBuilder.create.from(this.getClass(), "No existe");
            }

        } catch (Exception ex) {
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    private boolean existeLineaEnMM(AbonadosCCDTO abonado, ClienteCCDTO cliente, ClienteTelfoniaDTO clienteRegistradoEnMasMovil)
            throws DataRuleException, DataErrorException {
        List<LineaTelefonicaDTO> lineas = null;

        if (UtilsEnum.instance.esTelefono(abonado.getTxtTerminal())) {
            LineaTelefonicaDTO filtroLinea = new LineaTelefonicaDTO(cliente.getTxtIndfiscal(), abonado.getTxtTerminal());
            filtroLinea.setReferenciaCliente(clienteRegistradoEnMasMovil.getReferencia());
            lineas = masMovilConnector.findLine(filtroLinea);
            for (LineaTelefonicaDTO item : lineas)
                if (!"B".equalsIgnoreCase(item.getEstado()))
                    return true;
        }
        return false;
    }

    private void crearMensajeEnColaDeAlta(AbonadosCCDTO abonado, ClienteTelfoniaDTO clienteRegistradoEnMasMovil, LineaTelefonicaDTO lineaNueva)
            throws DataErrorException, DataRuleException {
        Map<String, Object> valuesForMessage = new HashMap<>();
        valuesForMessage.put(ConstantesMQ.AttributesJSON.REFRENCIA, clienteRegistradoEnMasMovil.getReferencia());
        valuesForMessage.put(ConstantesMQ.AttributesJSON.ICCID, lineaNueva.getIcc());
        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, abonado.getId());

        try {
            messageMQService
                    .create(new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.LINEA_NUEVA)));
        } catch (RuleBusinessException e) {
            throw new DataRuleException(e.getMessage());
        } catch (BusinessException e) {
            throw new DataErrorException(e.getMessage());
        }
    }

    private void crearMensajeEnColaDePortabilidad(AbonadosCCDTO abonado, ClienteTelfoniaDTO clienteRegistradoEnMasMovil,
            LineaTelefonicaDTO lineaContrato) throws DataErrorException, DataRuleException {
        Map<String, Object> valuesForMessage = new HashMap<>();
        valuesForMessage.put(ConstantesMQ.AttributesJSON.REFRENCIA, clienteRegistradoEnMasMovil.getReferencia());
        valuesForMessage.put(ConstantesMQ.AttributesJSON.ICCID, lineaContrato.getIcc());
        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, abonado.getId());
        valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_CONTRATO, lineaContrato.getCod());
        try {
            messageMQService.create(
                    new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.LINEA_PORTABILIDAD)));
        } catch (RuleBusinessException e) {
            throw new DataRuleException(e.getMessage());
        } catch (BusinessException e) {
            throw new DataErrorException(e.getMessage());
        }
    }

    private boolean tienenServiciosContrtadosEnMasMovil(List<AbonadoServicioCCDTO> serviciosContratados)
            throws DataRuleException, DataErrorException {
        Map<Long, List<ServicioMasMovilPRDTO>> relacionServiciosMasMovil = serviciosContratablesMasMovil.serviciosDisponibles();
        for (AbonadoServicioCCDTO servicio : serviciosContratados) {
            if (relacionServiciosMasMovil.containsKey(servicio.getServicio().getId()))
                return true;
        }
        return false;
    }

    private ClienteTelfoniaDTO altaCliente(ClienteCCDTO cliente) throws DataRuleException, DataErrorException {
        List<ClienteTelfoniaDTO> customerFind = masMovilConnector.findCustomer(cliente);
        if (customerFind == null || customerFind.isEmpty()) {
            ClienteTelfoniaDTO clienteNuevo = masMovilConnector.createCustomer(cliente);
            return clienteNuevo;
        }
        return customerFind.get(0);
    }

    private boolean procesoEnCurso(AbonadosCCDTO abonado) {
        if (!abonado.getAttributeMap().containsKey(Constantes.Atributos.Telefonia.ESTADO_PROCESO)
                || abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO) == null)
            return false;

        return abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO).equals(ConstantesMQ.Messages.EN_CURSO);
    }

    protected void configureAttributes(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        List<AbonadoAtributoCCDTO> atributos = abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId())));
        abonado.setAtributos(atributos);
    }
}
