package es.gossan.mq.itx.personalize.avz.listeners;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.mk.comercial.PaqueteServicioMKDTO;
import es.gossan.common.dto.app.mk.comercial.PaquetesMKDTO;
import es.gossan.common.dto.app.mk.comercial.ServiciosMKDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.dto.app.pr.ServicioPTVMovilPRDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadoServicioCCService;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.PaqueteServiciosMKService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.ptv.movil.actions.ServiciosContratablesPTV;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;
import es.gossan.mq.itx.personalize.avz.AvzSincronizarAbonadoPadre;

@Component("listenerAvzMovilEditarAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAvzMovilEditarAbonado implements ActionListener {

    private static final String MAIL_VALUE_ERROR = "Error: ";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_ABONADO = "Abonado: ";
    private static final Log LOGGER = LogFactory.getLog(ListenerAvzMovilEditarAbonado.class);

    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private AbonadoServicioCCService abonadoServicioCCService;
    @Autowired
    private PaqueteServiciosMKService paqueteServiciosMKService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    protected MailService mailService;
    @Autowired
    protected GSParamService gsParamService;
    @Autowired
    private ServiciosContratablesPTV serviciosContratablesPTV;
    @Autowired
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;
    @Autowired
    private AvzSincronizarAbonadoPadre avzSincronizarAbonadoPadre;
    @Autowired
    private PhoneAPIConnector masmovilConnector;
    @Autowired
    private PhoneAPIConnector pTVRestMovilConnector;
    @Autowired
    private ClientesCCService clientesCCService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO abonadoNew = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            abonadoNew = configureAbonado(codAbonado);

            if (abonadoNew.getFecInstalacion() != null) {
                abonadoNew.setFechaOperacion(message.getDateIn());

                if (UtilsEnum.instance.esTelefonoMovil(abonadoNew.getTxtTerminal())) {
                    if (lineaActiva(abonadoNew)) {
                        AbonadosCCDTO abonadoOld;

                        if (abonadoNew.getCodSec() == 1) {
                            abonadoOld = abonadosCCService.findById(new AbonadosCCDTO(codAbonado, abonadoNew.getCodSec()));
                            abonadoOld.setFecHasta(message.getDateIn());
                        } else {
                            abonadoOld = abonadosCCService.findById(new AbonadosCCDTO(codAbonado, abonadoNew.getCodSec() - 1));
                        }

                        if (abonadoOld.getPaquete().getId() != 99 && abonadoNew.getPaquete().getId() != 99) {
                            beforeXAfterX(abonadoOld, abonadoNew);
                        } else if (abonadoOld.getPaquete().getId() == 99 && abonadoNew.getPaquete().getId() != 99) {
                            before99AfterX(abonadoOld, abonadoNew);
                        } else if (abonadoOld.getPaquete().getId() != 99 && abonadoNew.getPaquete().getId() == 99) {
                            beforeXAfter99(abonadoOld, abonadoNew);
                        } else {
                            // before99After99(abonadoNew);
                        }

                        if (StringUtils.isNoneBlank(abonadoNew.getTxtAlias())) {
                            avzSincronizarAbonadoPadre.sincronizar(Long.parseLong(abonadoNew.getTxtAlias()));
                        }
                    }
                } else {
                    avzSincronizarAbonadoPadre.sincronizar(codAbonado);
                }
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            sendMail(message, abonadoNew, ex);
        }

        return error;
    }

    private boolean lineaActiva(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException, BusinessException {
        Optional<AbonadoAtributoCCDTO> movilProvisionable = getMovilProvisionable(abonado.getId());
        boolean activa = false;

        if (movilProvisionable.isPresent()) {
            if (!UtilsEnum.instance.esConfirmacionPositiva(movilProvisionable.get().getValue())) {
                activa = true;
            } else {
                if (abonado.getCodProvision() != null) {
                    String estadoProceso = abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.ESTADO_PROCESO);

                    if (!StringUtils.equalsIgnoreCase(estadoProceso, ConstantesMQ.Messages.EN_CURSO)) {
                        if (abonado.getCodProvision() == ProvisionEnum.MASMOVIL.getValue()) {
                            activa = masmovilConnector.existsLine(abonado.getCliente(), abonado.getTxtTerminal());
                        } else if (abonado.getCodProvision() == ProvisionEnum.PTV_MOVIL.getValue()) {
                            activa = pTVRestMovilConnector.existsLine(abonado.getCliente(), abonado.getTxtTerminal());
                        } else {
                            throw new DataRuleException(
                                    " El abonado " + abonado.getTxtTerminal() + " tiene asignado un valor del parámetro Provisión no válido.");
                        }
                    } else {
                        return false;
                    }
                } else {
                    throw new DataRuleException(" El abonado " + abonado.getTxtTerminal() + " no tiene asignado el parámetro Provisión.");
                }
            }
        } else {
            throw new DataRuleException(" El abonado " + abonado.getTxtTerminal() + " no tiene asignado el atributo Provisionable.");
        }

        if (!activa)
            throw new DataRuleException(
                    " El abonado " + abonado.getTxtTerminal() + " no está activo en el proveedor de servicios, no se permite la modificación.");

        return true;
    }

    private void beforeXAfterX(AbonadosCCDTO abonadoOld, AbonadosCCDTO abonadoNew) throws DataRuleException, DataErrorException {
        if (!abonadoOld.getPaquete().getId().equals(abonadoNew.getPaquete().getId())) {
            List<Long> listIdServiciosOpcionalesPaqueteAbonadoOld = getListIdServiciosOpcionalesPaquete(abonadoOld.getPaquete());
            List<Long> listIdServiciosOpcionalesPaqueteAbonadoNew = getListIdServiciosOpcionalesPaquete(abonadoNew.getPaquete());

            AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
            abonadoServicio.setAbonado(new AbonadosCCDTO(abonadoNew.getId()));
            abonadoNew.setServicios(lastCodSecAbonandoServicio(abonadoServicioCCService.find(abonadoServicio)));

            // Finalizo los servicios opcionales que pertenezcan al paquete anterior
            if (abonadoNew.getServicios() != null) {
                boolean modify = false;

                for (AbonadoServicioCCDTO iAbonadoServicioAbonadoNew : abonadoNew.getServicios()) {

                    if (iAbonadoServicioAbonadoNew.getFecHasta() == null
                            && listIdServiciosOpcionalesPaqueteAbonadoOld.contains(iAbonadoServicioAbonadoNew.getServicio().getId())
                            && !listIdServiciosOpcionalesPaqueteAbonadoNew.contains(iAbonadoServicioAbonadoNew.getServicio().getId())) {

                        modify = true;
                        iAbonadoServicioAbonadoNew.setFecHasta(abonadoOld.getFecHasta());
                        iAbonadoServicioAbonadoNew.setFinalizar(true);
                        logger(iAbonadoServicioAbonadoNew, false);
                    }
                }

                if (modify)
                    abonadosCCService.modify(abonadoNew);
            }
        }

        addServices(abonadoNew, null);
    }

    private void before99AfterX(AbonadosCCDTO abonadoOld, AbonadosCCDTO abonadoNew) throws DataErrorException, DataRuleException {
        List<Long> listIdServiciosOpcionalesPaquete99 = getListIdServiciosOpcionalesPaquete(new PaquetesMKDTO(99l));

        AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
        abonadoServicio.setAbonado(new AbonadosCCDTO(abonadoNew.getId()));
        abonadoNew.setServicios(lastCodSecAbonandoServicio(abonadoServicioCCService.find(abonadoServicio)));

        // Finalizo los servicios opcionales de abonadoNew que pertenezcan al paquete 99
        if (abonadoNew.getServicios() != null) {
            boolean modify = false;

            for (AbonadoServicioCCDTO iAbonadoServicio : abonadoNew.getServicios()) {
                if (iAbonadoServicio.getFecHasta() == null //
                        && iAbonadoServicio.getFecDesde().before(abonadoNew.getFecDesde())
                        && listIdServiciosOpcionalesPaquete99.contains(iAbonadoServicio.getServicio().getId())) {

                    modify = true;
                    iAbonadoServicio.setFecHasta(abonadoOld.getFecHasta());
                    iAbonadoServicio.setFinalizar(true);
                    logger(iAbonadoServicio, false);
                }
            }

            if (modify)
                abonadosCCService.modify(abonadoNew);
        }

        addServices(abonadoNew, null);
    }

    private void beforeXAfter99(AbonadosCCDTO abonadoOld, AbonadosCCDTO abonadoNew) throws DataErrorException, DataRuleException {
        List<Long> listIdServiciosOpcionalesPaqueteAbonadoOld = getListIdServiciosOpcionalesPaquete(abonadoOld.getPaquete());
        List<Long> listIdServiciosOpcionalesPaquete99 = getListIdServiciosOpcionalesPaquete(new PaquetesMKDTO(99l));

        AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
        abonadoServicio.setAbonado(new AbonadosCCDTO(abonadoNew.getId()));
        abonadoNew.setServicios(lastCodSecAbonandoServicio(abonadoServicioCCService.find(abonadoServicio)));

        // Finalizo los servicios opcionales que pertenezcan al paquete anterior y no pertenezca al paquete 99
        if (abonadoNew.getServicios() != null) {
            boolean modify = false;

            for (AbonadoServicioCCDTO iAbonadoServicio : abonadoNew.getServicios()) {
                if (iAbonadoServicio.getFecHasta() == null
                        && listIdServiciosOpcionalesPaqueteAbonadoOld.contains(iAbonadoServicio.getServicio().getId())
                        && !listIdServiciosOpcionalesPaquete99.contains(iAbonadoServicio.getServicio().getId())) {

                    modify = true;
                    iAbonadoServicio.setFecHasta(abonadoOld.getFecHasta());
                    iAbonadoServicio.setFinalizar(true);
                    logger(iAbonadoServicio, false);
                }
            }

            if (modify)
                abonadosCCService.modify(abonadoNew);
        }
    }

    private List<Long> getListIdServiciosOpcionalesPaquete(PaquetesMKDTO paquete) throws DataRuleException, DataErrorException {
        List<Long> listIdServiciosPaquete = new ArrayList<>();

        PaqueteServicioMKDTO paqueteServicio = new PaqueteServicioMKDTO();
        paqueteServicio.setPaquete(paquete);

        List<PaqueteServicioMKDTO> listServiciosPaquete;
        listServiciosPaquete = paqueteServiciosMKService.find(paqueteServicio);

        for (PaqueteServicioMKDTO iPaqueteServicio : listServiciosPaquete) {
            if (iPaqueteServicio.getbIndOpcional().equals(Boolean.TRUE)) {
                listIdServiciosPaquete.add(iPaqueteServicio.getServicio().getId());
            }
        }

        return listIdServiciosPaquete;
    }

    private AbonadoServicioCCDTO createOptionalService(AbonadosCCDTO abonado, Date fecDesde, PaqueteServicioMKDTO item, String txtConcepto) {
        AbonadoServicioCCDTO abonadoServicio;
        abonadoServicio = new AbonadoServicioCCDTO();
        abonadoServicio.setAbonado(abonado);
        abonadoServicio.setServicio(new ServiciosMKDTO(item.getServicio().getId(), item.getServicio().getName()));
        abonadoServicio.setFecHasta(null);
        abonadoServicio.setFecDesde(UtilsEnum.instance.limpiarFecha(fecDesde));
        abonadoServicio.setIndFacturable(item.getIndFacturable());
        abonadoServicio.setNumCiclosFact(item.getNumCiclosFact());
        abonadoServicio.setNumCiclosAplicar(item.getNumCiclosAplicar());
        abonadoServicio.setImpPrecio(item.getImpPrecio());
        abonadoServicio.setTxtConcepto(txtConcepto);

        logger(abonadoServicio, true);

        return abonadoServicio;
    }

    // Esta función recibe una lista de abonadoServicios y devuelve la misma lista sólo cón los codSec más altos por cada servicio.
    //
    // El motivo de utizar esta función es que el find de abonado-servicio al hacer el fitro por cod_sec filtra por "AND abs.FEC_DESDE =
    // sub.FEC_DESDE" y devuelve más resultados de los esperados
    //
    private List<AbonadoServicioCCDTO> lastCodSecAbonandoServicio(List<AbonadoServicioCCDTO> abonadoServicio) {
        List<AbonadoServicioCCDTO> list = new ArrayList<>();

        for (AbonadoServicioCCDTO iAbonadoServicioIn : abonadoServicio) {

            for (AbonadoServicioCCDTO iAbonadoServicioOut : list) {

                if (iAbonadoServicioIn.getServicio().getId().equals(iAbonadoServicioOut.getServicio().getId())) {

                    if (iAbonadoServicioIn.getId() > iAbonadoServicioOut.getId()) {
                        list.remove(iAbonadoServicioOut);
                    }
                    break;
                }
            }

            list.add(iAbonadoServicioIn);
        }

        return list;
    }

    private void logger(AbonadoServicioCCDTO abonadoServicio, boolean create) {
        StringBuilder sb = new StringBuilder();

        if (create)
            sb.append("Servicio opcional creado");
        else
            sb.append("Servicio opcional modificado");

        sb.append(" >> Abonado ").append(abonadoServicio.getAbonado().getId());
        sb.append(" >> Servicio ").append(abonadoServicio.getServicio().getId());
        sb.append(" >> Fecha desde ").append(new SimpleDateFormat(GosFormatter.Date.EXTEND_DATE_FORMAT).format(abonadoServicio.getFecDesde()));
        sb.append(" >> Fecha hasta ").append(abonadoServicio.getFecHasta() == null ? ""
                : new SimpleDateFormat(GosFormatter.Date.EXTEND_DATE_FORMAT).format(abonadoServicio.getFecHasta()));
        sb.append(" >> Importe ").append(abonadoServicio.getImpPrecio());
        sb.append(" >> Concepto ").append(abonadoServicio.getTxtConcepto());

        LOGGER.info(sb.toString());
    }

    private Optional<AbonadoAtributoCCDTO> getMovilProvisionable(Long codAboando) throws DataRuleException, DataErrorException, BusinessException {
        List<AbonadoAtributoCCDTO> atributos = abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAboando)));
        Optional<AbonadoAtributoCCDTO> atributo = atributos.stream()
                .filter(attr -> attr.getAtributo().getId().equals(Constantes.Atributos.Telefonia.MOVIL_PROVISIONABLE)).findFirst();

        if (atributo.isPresent() && atributo.get().getValue() == null)
            throw new BusinessException("Atributo " + Constantes.Atributos.Telefonia.MOVIL_PROVISIONABLE + " nulo", null);

        return atributo;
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

    private void addServices(AbonadosCCDTO abonado, Date fecFacturacion) throws DataRuleException, DataErrorException {

        if (abonado.getPaquete().getId() == 99)
            throw new DataRuleException(
                    " El abonado " + abonado.getTxtTerminal() + " no puede tener asociado el paquete " + abonado.getPaquete().getName());

        PaqueteServicioMKDTO filtroServicios = new PaqueteServicioMKDTO();
        filtroServicios.setPaquete(abonado.getPaquete());
        List<PaqueteServicioMKDTO> paqueteServicios = paqueteServiciosMKService.find(filtroServicios);
        boolean modify = false;

        if (paqueteServicios != null && !paqueteServicios.isEmpty()) {

            // Busco los servicios opcionales que tienen el abonado actualmente para no copiar los servicios que ya exista
            AbonadoServicioCCDTO abonadoServicio = new AbonadoServicioCCDTO();
            abonadoServicio.setAbonado(abonado);
            List<AbonadoServicioCCDTO> listAbonadoServicioActual = lastCodSecAbonandoServicio(abonadoServicioCCService.find(abonadoServicio));

            if (abonado.getServicios() == null)
                abonado.setServicios(new ArrayList<>());

            for (PaqueteServicioMKDTO item : paqueteServicios) {
                if (item.getbIndOpcional().equals(Boolean.TRUE) && hasServicioContratable(item.getServicio().getId(), abonado.getCodProvision())) {

                    // Busco el servicio que vamos a crear en los servicios actuales del abonado
                    AbonadoServicioCCDTO abonadoServicioActual = null;
                    for (AbonadoServicioCCDTO iAbonadoServicioActual : listAbonadoServicioActual) {
                        if (iAbonadoServicioActual.getServicio().getId().equals(item.getServicio().getId())) {

                            abonadoServicioActual = iAbonadoServicioActual;
                            break;
                        }
                    }

                    // Verificio si podemos crear el servicio
                    // 1- Si no he encontrado el sericio en el padre creo sin problemas
                    // 2- Si lo he encontrado en el padre verifico si puedo por crear por fecha
                    // 2.1- Si la fecha hasta del padre es indefinida no creo ya que el servicio esta activo
                    // 2.2- Si la fecha hasta del padre está definida ajusto la fecha desde del servicio para que no se solapen
                    Date fecDesdeServicio = (fecFacturacion == null) ? abonado.getFecDesde() : fecFacturacion;
                    boolean crear = true;

                    if (abonadoServicioActual != null) {
                        if (abonadoServicioActual.getFecHasta() == null) {
                            crear = false;
                        } else {
                            if (fecDesdeServicio.compareTo(abonadoServicioActual.getFecHasta()) < 0) {
                                fecDesdeServicio = abonadoServicioActual.getFecHasta();
                            }
                        }
                    }

                    if (crear && paqueteServicioValido(item, fecDesdeServicio)) {
                        modify = true;
                        abonado.getServicios().add(createOptionalService(abonado, fecDesdeServicio, item,
                                item.getServicio().getName() + " " + abonado.getTxtTerminal()));
                    }
                }
            }
        }

        if (modify)
            abonadosCCService.modify(abonado);
    }

    private boolean paqueteServicioValido(PaqueteServicioMKDTO item, Date fecha) {
        if (fecha.compareTo(item.getFecDesde()) < 0)
            return true;

        if (item.getFecHasta() == null) {
            return fecha.compareTo(item.getFecDesde()) >= 0;
        } else {
            return fecha.compareTo(item.getFecDesde()) >= 0 && fecha.compareTo(item.getFecHasta()) < 0;
        }
    }

    private boolean hasServicioContratablePTV(long codServicio) throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioPTVMovilPRDTO>> serviciosContratables = serviciosContratablesPTV.serviciosDisponibles();

        return serviciosContratables != null && !serviciosContratables.isEmpty() && serviciosContratables.containsKey(codServicio);
    }

    private boolean hasServicioContratableMasmovil(long codServicio) throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioMasMovilPRDTO>> serviciosContratables = serviciosContratablesMasMovil.serviciosDisponibles();

        return serviciosContratables != null && !serviciosContratables.isEmpty() && serviciosContratables.containsKey(codServicio);
    }

    private boolean hasServicioContratable(long codServicio, Integer codProvision) throws DataRuleException, DataErrorException {
        if (codProvision != null) {
            if (codProvision == ProvisionEnum.MASMOVIL.getValue()) {
                return hasServicioContratableMasmovil(codServicio);
            } else if (codProvision == ProvisionEnum.PTV_MOVIL.getValue()) {
                return hasServicioContratablePTV(codServicio);
            }
        }

        return false;
    }

    private AbonadosCCDTO configureAbonado(Long codAbonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonado = abonadosCCService.findById(new AbonadosCCDTO(codAbonado));

        if (abonado == null)
            throw new DataErrorException("No existe el abonado");

        if (abonado.getAtributos() == null)
            abonado.setAtributos(abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId()))));

        abonado.setCliente(configureCliente(abonado.getCliente().getId()));

        return abonado;
    }

    private ClienteCCDTO configureCliente(Long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = clientesCCService.findById(new ClienteCCDTO(codCliente));

        if (cliente.getAtributos() == null)
            cliente.setAtributos(clienteAtributoCCService.find(new ClienteAtributoCCDTO(new ClienteCCDTO(cliente.getId()))));

        return cliente;
    }
}
