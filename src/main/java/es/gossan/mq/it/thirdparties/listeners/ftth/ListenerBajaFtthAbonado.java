package es.gossan.mq.it.thirdparties.listeners.ftth;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

public class ListenerBajaFtthAbonado implements ActionListener {

    private static final String MAIL_VALUE_ERROR = "Error: ";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_ABONADO = "Abonado: ";
    private static final Logger LOGGER = LogManager.getLogger(ListenerBajaFtthAbonado.class);

    @Autowired
    protected AbonadosCCService abonadosCCService;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    protected MessageMQService messageMQService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;
    @Autowired
    protected AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    protected MailService mailService;
    @Autowired
    protected GSParamService gsParamService;

    protected FtthAPIConnector serviceFtthConnector;
    protected AbonadoServiceLocator abonadoServiceLocator;

    public ListenerBajaFtthAbonado(FtthAPIConnector serviceFtthonnector, AbonadoServiceLocator abonadoServiceLocator) {
        this.serviceFtthConnector = serviceFtthonnector;
        this.abonadoServiceLocator = abonadoServiceLocator;
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonado = null;

        try {
            Map<String, ?> values = MessageTransform.instance.toMap(message);
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            abonado = configureAbonado(codAbonado);

            if (validate(abonado) //
                    && abonado.getFecBaja() != null //
                    && abonado.getServicios() != null //
                    && !abonado.getServicios().isEmpty() //
                    && serviceFtthConnector.hasContractableServices(abonado.getServicios()) //
                    && serviceFtthConnector.existsSuscription(abonado.getCliente(), abonado)) {

                unsubscribeSuscription(abonado);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonado, ex);
        }

        return error;
    }

    protected void unsubscribeSuscription(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        serviceFtthConnector.unsubscribeSuscription(abonado);
    }

    protected boolean validate(AbonadosCCDTO abonado) throws DataRuleException {
        return !abonado.getAttributeMap().containsKey(Constantes.Atributos.Ftth.SERVICE_EXTERNAL_ID);
    }

    protected AbonadosCCDTO configureAbonado(Long codAbonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonado = abonadosCCService.findById(new AbonadosCCDTO(codAbonado));

        if (abonado == null)
            throw new DataErrorException("No existe el abonado");

        if (abonado.getAtributos() == null)
            abonado.setAtributos(abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId()))));

        if (abonado.getSubscribersChild() == null)
            abonado.setSubscribersChild(abonadosCCService.getChilds(abonado));

        if (abonado.getSubscribersChild() != null) {
            for (AbonadosCCDTO abonadoLoop : abonado.getSubscribersChild()) {
                if (abonadoLoop.getCodProvision() == ProvisionEnum.GOLIX_VOIP.getValue()) {
                    abonadoLoop.setAbonadoGolixVoip(abonadosCCService.findById(abonadoLoop).getAbonadoGolixVoip());
                }
            }
        }

        abonado.setCliente(configureCliente(abonado.getCliente().getId()));
        abonado.setServicios(abonadoServiceLocator.acquireServices(abonado));

        /*
         * Asocio a todos los servicios contratado el abonado, en alguna ocasión es necesario tener información sobre el abonado al operar con los
         * servicios contratado.
         */
        for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
            abonadoServicioLoop.setAbonado(abonado);
        }

        return abonado;
    }

    private ClienteCCDTO configureCliente(Long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = clientesCCService.findById(new ClienteCCDTO(codCliente));

        if (cliente.getAtributos() == null)
            cliente.setAtributos(clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId()))));

        return cliente;
    }

    protected void sendMail(MessageMQDTO message, AbonadosCCDTO abonado, Exception e) {
        try {
            Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION);
            if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {

                Map<String, Object> values = new HashMap<>();

                values.put(MAIL_VALUE_MENSAJE_ID, message.getId());

                if (abonado != null) {
                    values.put(MAIL_VALUE_ABONADO, abonado.getTxtTerminal());
                } else {
                    values.put(MAIL_VALUE_ABONADO, "No disponible");
                }

                values.put(MAIL_VALUE_ERROR, e.getMessage());

                Map<String, Object> params = new HashMap<>();
                params.put("values", values);
                params.put("title", "Error de provisión en " + this.getClass().getName());

                MailDTO mail = new MailDTO();
                mail.setSubject("Error de provisión en " + this.getClass().getName());
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(email.get().getValor())));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }
}
