package es.gossan.mq.it.thirdparties.listeners.ftth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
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
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.ftth.PostAltaFtthNuevaAction;
import es.gossan.mq.it.thirdparties.model.FtthInfo;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

public class ListenerAltaFtthNueva implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerAltaFtthNueva.class);

    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    protected AbonadosCCService abonadosCCService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    private FtthAPIConnector serviceFtthConnector;
    private PostAltaFtthNuevaAction postAltaNuevaAction;

    public ListenerAltaFtthNueva(FtthAPIConnector serviceFtthonnector, PostAltaFtthNuevaAction postAltaNuevaAction) {
        this.serviceFtthConnector = serviceFtthonnector;
        this.postAltaNuevaAction = postAltaNuevaAction;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);

            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            AbonadosCCDTO abonado = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (abonado != null) {

                configureAttributesAbonado(abonado);

                ClienteCCDTO cliente = clientesCCService.findById(abonado.getCliente());

                configureAttributesCliente(cliente);

                FtthInfo ftthToSearch = new FtthInfo();
                ftthToSearch.setId(abonado.getAttributeMap().get(Constantes.Atributos.Ftth.SERVICE_EXTERNAL_ID));

                Optional<ClienteAtributoCCDTO> optioinalCustomerExternalId = cliente.getAttribute(Constantes.Atributos.Ftth.CUSTOMER_EXTERNAL_ID);
                if (optioinalCustomerExternalId.isPresent()) {
                    ftthToSearch.setCustomerId(optioinalCustomerExternalId.get().getValue());
                }

                Optional<FtthInfo> ftthInfo = serviceFtthConnector.statusService(ftthToSearch);

                if (ftthInfo.isPresent() && ftthInfo.get().getStatus().equals(FtthInfo.Status.ACTIVE)) {
                    abonado.setFechaOperacion(ftthInfo.get().getActiveDate());

                    postAltaNuevaAction.configure(abonado);

                    actualizarAtributoEstado(abonado);

                    return error;
                }
            } else {
                error = ErrorMQBuilder.create.from(this.getClass(), "No existe el abonado " + codAbonado);
            }

            relanzarMensaje(codAbonado);

        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    private void configureAttributesAbonado(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        if (abonado.getAtributos() == null) {
            List<AbonadoAtributoCCDTO> atributos = abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId())));
            abonado.setAtributos(atributos);
        }
    }

    private void configureAttributesCliente(ClienteCCDTO cliente) throws DataErrorException, DataRuleException {
        if (cliente.getAtributos() == null) {
            List<ClienteAtributoCCDTO> atributos = clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId())));
            cliente.setAtributos(atributos);
        }
    }

    private void actualizarAtributoEstado(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        AbonadoAtributoCCDTO atributoEnCurso = new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.Telefonia.ESTADO_PROCESO));
        atributoEnCurso.setName(ConstantesMQ.Messages.ALTA_LINEA_FINALIZADA);
        abonadosAtributosCCService.persistir(atributoEnCurso);
    }

    private void relanzarMensaje(Long codAbonado) {
        try {
            Map<String, Object> valuesForMessage = new HashMap<>();
            valuesForMessage.put(ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado);

            messageMQService
                    .create(new MessageMQDTO(MessageTransform.instance.toJson(valuesForMessage), new QueueMQDTO(ConstantesMQ.Queues.FTTH_NUEVA)));
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

}
