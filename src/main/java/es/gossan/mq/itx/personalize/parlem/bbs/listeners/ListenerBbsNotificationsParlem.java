package es.gossan.mq.itx.personalize.parlem.bbs.listeners;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;

import es.gossan.common.dto.app.bi.facturacion.CargosBIDTO;
import es.gossan.common.dto.app.bi.facturacion.ClientesBIDTO;
import es.gossan.common.dto.app.bi.facturacion.ConceptosBIDTO;
import es.gossan.common.dto.app.bi.facturacion.PeriodosBIDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoObsCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.ge.MotivosOperGEDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.mk.comercial.ServiciosMKDTO;
import es.gossan.common.dto.app.pr.ServicioMasmovilExternalClientPRDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.it.masmovil.externalclient.client.ApiException;
import es.gossan.it.masmovil.externalclient.client.api.SubscriberEsApi;
import es.gossan.it.masmovil.externalclient.client.api.SubscriptionBasicWebApi;
import es.gossan.it.masmovil.externalclient.client.model.GetItemOrderRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetItemOrderResponse;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriberRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriberResponse;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriptionRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriptionResponse;
import es.gossan.it.masmovil.externalclient.client.model.ItemPackageInstance;
import es.gossan.it.masmovil.externalclient.client.model.ItemPackageInstanceAdvanced;
import es.gossan.it.masmovil.externalclient.client.model.LoginResponse;
import es.gossan.it.masmovil.externalclient.client.model.PackageTypeEnum;
import es.gossan.it.masmovil.externalclient.client.model.SearchSubscriptionPkgiRequest;
import es.gossan.it.masmovil.externalclient.client.model.SearchSubscriptionPkgiResponse;
import es.gossan.it.masmovil.externalclient.client.model.Subscription;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.bi.CargosBIService;
import es.gossan.mq.it.data.bi.ClientesBIService;
import es.gossan.mq.it.data.bi.PeriodosBIService;
import es.gossan.mq.it.data.cc.AbonadoServicioCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.ServiciosMKService;
import es.gossan.mq.it.data.pr.ServicioMasmovilExternalClientPRService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.masmovil.external.client.connector.MasmovilExternalClientAuthenticationConnector;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.Serialization;
import es.gossan.mq.itx.personalize.parlem.bbs.model.Notification;
import es.gossan.mq.itx.personalize.parlem.bbs.model.NotificationTypeEnum;
import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderLogisticCancellationError;
import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderLogisticOrderChanges;
import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderStatusChange;
import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderSubTypeEnum;
import es.gossan.mq.itx.personalize.parlem.bbs.model.PortabilityCancelled;
import es.gossan.mq.itx.personalize.parlem.bbs.model.PortabilityPortIn;
import es.gossan.mq.itx.personalize.parlem.bbs.model.PortabilityPortOut;
import es.gossan.mq.itx.personalize.parlem.bbs.model.PortabilitySubTypeEnum;
import es.gossan.mq.itx.personalize.parlem.bbs.model.SubscriptionStatus;
import es.gossan.mq.itx.personalize.parlem.bbs.model.SubscriptionSubTypeEnum;

@Component("listenerBbsNotificationsParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerBbsNotificationsParlem implements ActionListener {

    private static final String PARAM_MQ_LISTENER_BBS_NOTIFICATIONS_PARLEM_MOTIVO_OPER_BAJA = "MQ_LISTENER_BBS_NOTIFICATIONS_PARLEM_MOTIVO_OPER_BAJA";
    private static final String PARAM_MQ_LISTENER_BBS_NOTIFICATIONS_PARLEM_MOTIVO_OPER_REHABILITACION = "MQ_LISTENER_BBS_NOTIFICATIONS_PARLEM_MOTIVO_OPER_REHABILITACION";
    private static final int COD_EXECUTION_SEND_EMAIL_ERROR = 1;
    private static final int MAX_COD_EXECUTION = 10;
    private static final int MAX_HOURS_EXECUTION = 24 * 7; // 7 Días
    private static final String ERROR_SUB_TYPE_CODE_NO_VALIDO = "SubTypeCode no válido";
    private static final String MAIL_VALUE_MENSAJE_ID = "Mensaje id: ";
    private static final String MAIL_VALUE_ERROR = "Error: ";

    private static final Logger LOGGER = LogManager.getLogger(ListenerBbsNotificationsParlem.class);

    @Autowired
    private MasmovilExternalClientAuthenticationConnector masmovilExternalClientAuthenticationConnector;
    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private AbonadoServicioCCService abonadoServicioCCService;
    @Autowired
    private ServicioMasmovilExternalClientPRService servicioMasmovilExternalClientPRService;
    @Autowired
    private CargosBIService cargosBIService;
    @Autowired
    private ServiciosMKService serviciosMKService;
    @Autowired
    private PeriodosBIService periodosBIService;
    @Autowired
    private ClientesBIService clientesBIService;
    @Autowired
    protected GSParamService gsParamService;
    @Autowired
    protected MailService mailService;

    private SubscriptionBasicWebApi subscriptionBasicWebApi;
    private SubscriberEsApi subscriberEsApi;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            LoginResponse loginResponse = masmovilExternalClientAuthenticationConnector.login();

            if (LOGGER.isInfoEnabled())
                LOGGER.info(loginResponse);

            subscriptionBasicWebApi = new SubscriptionBasicWebApi(masmovilExternalClientAuthenticationConnector.getUrl());
            subscriberEsApi = new SubscriberEsApi(masmovilExternalClientAuthenticationConnector.getUrl());

            Notification notification = Serialization.deserializeNotification(message.getMessage());

            if (notification.getType() == NotificationTypeEnum.ORDER) {
                OrderSubTypeEnum orderSubTypeEnum = OrderSubTypeEnum.fromValue(notification.getSubTypeCode());

                if (orderSubTypeEnum == OrderSubTypeEnum.LOGISTIC_CANCELLATION_ERROR) {
                    OrderLogisticCancellationError orderLogisticCancellationError = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderLogisticCancellationError>() {
                            });

                    sincronizarSuscripcionAbonado(loginResponse.getWsSessionId(), orderLogisticCancellationError.getSubscriptionID());
                } else if (orderSubTypeEnum == OrderSubTypeEnum.LOGISTIC_ORDER_CHANGES) {
                    OrderLogisticOrderChanges orderLogisticOrderChanges = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderLogisticOrderChanges>() {
                            });

                    sincronizarSuscripcionAbonado(loginResponse.getWsSessionId(), orderLogisticOrderChanges.getSubscriptionID());
                } else if (orderSubTypeEnum == OrderSubTypeEnum.STATUS_CHANGE) {
                    OrderStatusChange orderStatusChange = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderStatusChange>() {
                            });

                    sincronizarSuscripcionAbonado(loginResponse.getWsSessionId(), orderStatusChange.getSubscriptionID());
                } else {
                    throw new RuleBusinessException(ERROR_SUB_TYPE_CODE_NO_VALIDO);
                }
            } else if (notification.getType() == NotificationTypeEnum.PORTA) {
                PortabilitySubTypeEnum portabilitySubTypeEnum = PortabilitySubTypeEnum.fromValue(notification.getSubTypeCode());

                if (portabilitySubTypeEnum == PortabilitySubTypeEnum.CANCELLED) {
                    PortabilityCancelled portabilityCancelled = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<PortabilityCancelled>() {
                            });

                    if (LOGGER.isInfoEnabled())
                        LOGGER.info(portabilityCancelled);
                } else if (portabilitySubTypeEnum == PortabilitySubTypeEnum.PORT_IN) {
                    PortabilityPortIn portabilityPortIn = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<PortabilityPortIn>() {
                            });

                    if (LOGGER.isInfoEnabled())
                        LOGGER.info(portabilityPortIn);
                } else if (portabilitySubTypeEnum == PortabilitySubTypeEnum.PORT_OUT) {
                    PortabilityPortOut portabilityPortOut = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<PortabilityPortOut>() {
                            });

                    if (LOGGER.isInfoEnabled())
                        LOGGER.info(portabilityPortOut);
                } else {
                    throw new RuleBusinessException(ERROR_SUB_TYPE_CODE_NO_VALIDO);
                }
            } else if (notification.getType() == NotificationTypeEnum.SUBSCRIPTION) {
                SubscriptionSubTypeEnum subscriptionSubTypeEnum = SubscriptionSubTypeEnum.fromValue(notification.getSubTypeCode());

                if (subscriptionSubTypeEnum == SubscriptionSubTypeEnum.STATUS) {
                    SubscriptionStatus subscriptionStatus = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<SubscriptionStatus>() {
                            });

                    sincronizarSuscripcionAbonado(loginResponse.getWsSessionId(), subscriptionStatus.getSid());

                } else {
                    throw new RuleBusinessException(ERROR_SUB_TYPE_CODE_NO_VALIDO);
                }
            } else {
                throw new RuleBusinessException("Type no válido");
            }
        } catch (Exception ex) {
            if (LOGGER.isErrorEnabled())
                LOGGER.error(ex.getMessage(), ex);

            error = ErrorMQBuilder.create.from(this.getClass(), ex);

            tratarError(message, ex);
        }

        return error;
    }

    private SearchSubscriptionPkgiResponse searchSubscriptionPkgiResponse(String wsSessionId, String subscriptionID) throws ApiException {
        SearchSubscriptionPkgiRequest searchSubscriptionPkgiRequest = new SearchSubscriptionPkgiRequest();

        searchSubscriptionPkgiRequest.setSubscriptionID(subscriptionID);
        searchSubscriptionPkgiRequest.setWsSessionId(wsSessionId);
        searchSubscriptionPkgiRequest.setPage(1);
        searchSubscriptionPkgiRequest.setEntriesPerPage(100);

        Calendar calendar = Calendar.getInstance();
        calendar.set(2000, 0, 1, 0, 0, 0);

        searchSubscriptionPkgiRequest.setContractStartDate(calendar.getTime());

        calendar = Calendar.getInstance();
        calendar.set(4000, 0, 1, 0, 0, 0);

        searchSubscriptionPkgiRequest.setContractEndDate(calendar.getTime());

        return subscriptionBasicWebApi.searchSubscriptionPkgiResponseProcess(searchSubscriptionPkgiRequest);
    }

    private GetSubscriberResponse getSubscriber(String wsSessionId, String idSubscriber) throws ApiException {
        GetSubscriberRequest getSubscriberRequest = new GetSubscriberRequest();

        getSubscriberRequest.setIdSubscriber(idSubscriber);
        getSubscriberRequest.setWsSessionId(wsSessionId);

        return subscriberEsApi.getSubscriber(getSubscriberRequest);
    }

    private GetSubscriptionResponse getSubscription(String wsSessionId, String subscriptionID) throws ApiException {
        GetSubscriptionRequest getSubscriptionRequest = new GetSubscriptionRequest();

        getSubscriptionRequest.setSubscriptionID(subscriptionID);
        getSubscriptionRequest.setWsSessionId(wsSessionId);

        return subscriptionBasicWebApi.getSubscription(getSubscriptionRequest);
    }

    private GetItemOrderResponse getItemOrder(String wsSessionId, Long orderTicket) throws ApiException {
        GetItemOrderRequest getItemOrderRequest = new GetItemOrderRequest();

        getItemOrderRequest.setOrderTicket(orderTicket);
        getItemOrderRequest.setWsSessionId(wsSessionId);

        return subscriptionBasicWebApi.getItemOrder(getItemOrderRequest);
    }

    private void sincronizarSuscripcionAbonado(String wsSessionId, String subscriptionID) throws ApiException, DataRuleException, DataErrorException {

        GetSubscriptionResponse getSubscriptionResponse = getSubscription(wsSessionId, subscriptionID);

        if (StringUtils.isNoneBlank(getSubscriptionResponse.getSubscription().getMsisdn())) {

            SearchSubscriptionPkgiResponse searchSubscriptionPkgiResponse = searchSubscriptionPkgiResponse(wsSessionId, subscriptionID);

            if (searchSubscriptionPkgiResponse != null) {

                AbonadosCCDTO abonado = configurarAbonado(getCodAbonadoFromExternalID(getSubscriptionResponse));

                abonado = sincronizarAnularBajaRehabilitacion(abonado, getSubscriptionResponse.getSubscription());

                // Si llegado este punto el abonado está en baja no hacemos nada.
                if (abonado.getFecBaja() == null) {
                    /*
                     * La fecha de operación la vamos a utilizar para ordenar los servicios de tal manera que, no podruzcan error de solape al
                     * modificar servicios que tienen más de un codsec
                     */
                    inicializarFecOperacionServicios(abonado);

                    List<ServicioMasmovilExternalClientPRDTO> servicioMasmovilExternalClientList = searchServicioMasmovilExternalClient(abonado);

                    boolean requiereGuardarAbonado = sincronizarFechaInstalacion(abonado, getSubscriptionResponse.getSubscription());

                    requiereGuardarAbonado = requiereGuardarAbonado
                            || sincronizarServiciosOpcionalesBorrados(abonado, searchSubscriptionPkgiResponse.getItemList());

                    requiereGuardarAbonado = requiereGuardarAbonado || sincronizarServiciosOpcionales(searchSubscriptionPkgiResponse.getItemList(),
                            abonado, servicioMasmovilExternalClientList);

                    if (requiereGuardarAbonado) {
                        ordenarAbonadoServicios(abonado);

                        limpiarFecOperacionServicios(abonado);

                        validarSolapeAbonadoServicio(abonado);

                        abonado.setPropagateMQ(false);

                        abonadosCCService.modify(abonado);
                    }

                    sincronizarCargoExtra(abonado, searchSubscriptionPkgiResponse.getItemList(), servicioMasmovilExternalClientList);

                    sincronizarFechaBaja(abonado, searchSubscriptionPkgiResponse.getItemList());
                }
            }
        }
    }

    private boolean sincronizarServiciosOpcionalesBorrados(AbonadosCCDTO abonado, List<ItemPackageInstanceAdvanced> itemPackageInstanceAdvancedList) {
        abonado.setServiciosBorrados(new ArrayList<>());

        for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {

            if (StringUtils.isNoneBlank(abonadoServicioLoop.getExtraData())) {
                boolean existe = false;

                for (ItemPackageInstanceAdvanced itemPackageInstanceAdvancedLoop : itemPackageInstanceAdvancedList) {
                    if (itemPackageInstanceAdvancedLoop.getItemPackageInstance().getPackageInstanceID().equals(abonadoServicioLoop.getExtraData())) {
                        existe = true;
                        break;
                    }
                }

                if (!existe) {
                    abonado.getServiciosBorrados().add(abonadoServicioLoop);
                }
            }
        }

        for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServiciosBorrados()) {
            abonado.getServicios().remove(abonadoServicioLoop);
        }

        return !abonado.getServiciosBorrados().isEmpty();
    }

    private AbonadosCCDTO configurarAbonado(long codAbonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonado = abonadosCCService.findById(new AbonadosCCDTO(codAbonado));

        abonado.setServicios(new ArrayList<>(abonadoServicioCCService.todos(abonado)));

        return abonado;
    }

    private List<Long> searchCodPaqueteAbonado(long codAbonado) throws DataRuleException, DataErrorException {
        List<Long> codPaqueteAbonadoList = new ArrayList<>();

        List<AbonadosCCDTO> abonadoHistorico = abonadosCCService.obtenerHistoricoAbonado(new AbonadosCCDTO(codAbonado));

        if (abonadoHistorico != null) {
            for (AbonadosCCDTO abonadoLoop : abonadoHistorico) {
                if (abonadoLoop.getPaquete() != null && abonadoLoop.getPaquete().getId() != null
                        && !codPaqueteAbonadoList.contains(abonadoLoop.getPaquete().getId())) {
                    codPaqueteAbonadoList.add(abonadoLoop.getPaquete().getId());
                }
            }
        }

        return codPaqueteAbonadoList;
    }

    private List<ServicioMasmovilExternalClientPRDTO> searchServicioMasmovilExternalClient(AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException {

        List<Long> codPaqueteAbonadoList = searchCodPaqueteAbonado(abonado.getId());

        if (codPaqueteAbonadoList.isEmpty()) {
            return new ArrayList<>();
        }

        List<ServicioMasmovilExternalClientPRDTO> servicioMasmovilExternalClientList = servicioMasmovilExternalClientPRService.findAll();

        if (servicioMasmovilExternalClientList == null) {
            return new ArrayList<>();
        }

        List<ServicioMasmovilExternalClientPRDTO> servicioMasmovilExternalClientListRemove = new ArrayList<>();

        for (ServicioMasmovilExternalClientPRDTO servicioMasmovilExternalClientLoop : servicioMasmovilExternalClientList) {
            if (!codPaqueteAbonadoList.contains(servicioMasmovilExternalClientLoop.getCodPaquete())) {
                servicioMasmovilExternalClientListRemove.add(servicioMasmovilExternalClientLoop);
            }
        }

        for (ServicioMasmovilExternalClientPRDTO servicioMasmovilExternalClientLoop : servicioMasmovilExternalClientListRemove) {
            servicioMasmovilExternalClientList.remove(servicioMasmovilExternalClientLoop);
        }

        if (servicioMasmovilExternalClientList.isEmpty()) {
            throw new DataErrorException(String.format("No existen servicios provisionables. Abonado: %s", abonado.getTxtTerminal()));
        }

        return servicioMasmovilExternalClientList;
    }

    private ConceptosBIDTO packageIDToConcepto(String packageID, List<ServicioMasmovilExternalClientPRDTO> servicioMasmovilExternalClientAllList)
            throws DataRuleException, DataErrorException {
        ServicioMasmovilExternalClientPRDTO servicioMasmovilExternalClient = null;

        for (ServicioMasmovilExternalClientPRDTO servicioMasmovilExternalClientLoop : servicioMasmovilExternalClientAllList) {
            if (servicioMasmovilExternalClientLoop.getPackageId().equals(packageID)) {
                servicioMasmovilExternalClient = servicioMasmovilExternalClientLoop;
                break;
            }
        }

        if (servicioMasmovilExternalClient != null) {
            ServiciosMKDTO servicio = serviciosMKService.findById(new ServiciosMKDTO(servicioMasmovilExternalClient.getCodServicio()));
            return servicio.getConceptoCargo();
        } else {
            return null;
        }
    }

    private boolean sincronizarServiciosOpcionales(List<ItemPackageInstanceAdvanced> itemPackageInstanceAdvancedList, AbonadosCCDTO abonado,
            List<ServicioMasmovilExternalClientPRDTO> servicioMasmovilExternalClientAllList) throws DataErrorException, DataRuleException {
        boolean requiereGuardar = false;

        for (ItemPackageInstanceAdvanced itemPackageInstanceAdvancedLoop : itemPackageInstanceAdvancedList) {

            ItemPackageInstance itemPackageInstance = itemPackageInstanceAdvancedLoop.getItemPackageInstance();

            if (itemPackageInstance.getPackageType() == PackageTypeEnum.SUBSCRIPTION_INITIAL) {

                AbonadoServicioCCDTO abonadoServicio = null;

                // Busco ItemPackageInstance en los servicios del abonado
                for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
                    if (StringUtils.equals(abonadoServicioLoop.getExtraData(), itemPackageInstance.getPackageInstanceID())) {
                        abonadoServicio = abonadoServicioLoop;
                        break;
                    }
                }

                // Busco el paquete OMV entre los servicios provisionables
                ServicioMasmovilExternalClientPRDTO servicioMasmovilExternalClient = null;

                for (ServicioMasmovilExternalClientPRDTO servicioMasmovilExternalClientLoop : servicioMasmovilExternalClientAllList) {
                    if (servicioMasmovilExternalClientLoop.getPackageId().equals(itemPackageInstance.getPackageID())) {
                        servicioMasmovilExternalClient = servicioMasmovilExternalClientLoop;
                        break;
                    }
                }

                if (servicioMasmovilExternalClient == null) {
                    if (LOGGER.isInfoEnabled())
                        LOGGER.info(String.format("No existen servicios provisionables. Abonado: %s y Paquete OMV: %s", abonado.getTxtTerminal(),
                                itemPackageInstance.getPackageID()));
                } else {
                    // Busco entre los paquetes configurados en el abonado el paquete que contiene el servicios a provisionar
                    List<AbonadosCCDTO> abonadoHistoricoList = abonadosCCService.obtenerHistoricoAbonado(abonado);

                    List<AbonadosCCDTO> abonadoHistoricoPaqueteList = new ArrayList<>();

                    for (AbonadosCCDTO abonadoHistoricoLoop : abonadoHistoricoList) {
                        if (abonadoHistoricoLoop.getPaquete().getId().equals(servicioMasmovilExternalClient.getCodPaquete())) {
                            abonadoHistoricoPaqueteList.add(abonadoHistoricoLoop);
                        }
                    }

                    if (abonadoHistoricoPaqueteList.isEmpty()) {
                        throw new DataErrorException(
                                String.format("El abonado no tiene asigando un paquete con servicios provisionables. Abonado: %s y Paquete OMV: %s",
                                        abonado.getTxtTerminal(), itemPackageInstance.getPackageName()));
                    }

                    // Verifico que la fecha de vigencia de itemPackageInstance está dentro de la fecha de vigencia de algún histórico.
                    boolean solape = false;

                    for (AbonadosCCDTO abonadoHistoricoPaqueteLoop : abonadoHistoricoPaqueteList) {
                        if (solapeRangoFechas(abonadoHistoricoPaqueteLoop.getFecDesde(), abonadoHistoricoPaqueteLoop.getFecHasta(),
                                itemPackageInstance.getContractStartDate(), itemPackageInstance.getContractEndDate())) {
                            solape = true;
                            break;
                        }
                    }

                    if (!solape) {
                        throw new DataErrorException(String.format(
                                "La fecha de vigencia del paquete OMV no coincide con la fecha de vigencia de algundos de los paquetes Gossan asignados al abonado. Abonado: %s, Paquete OMV: %s [%s-%s]",
                                abonado.getTxtTerminal(), itemPackageInstance.getPackageName(), itemPackageInstance.getContractStartDate(),
                                itemPackageInstance.getContractEndDate()));
                    }

                    /*
                     * Establecemos en fecOperacion un valor que nos indicará como hay que ordenadar los servicios para que al guardar los cambios no
                     * se produzca solape de fechas.
                     */
                    Calendar calendar = Calendar.getInstance();
                    calendar.set(4000, 0, 1, 0, 0, 0);

                    if (abonadoServicio != null) {
                        calendar.setTimeInMillis(calendar.getTimeInMillis()
                                + milisegundosEntreDosFechas(UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractStartDate()),
                                        UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractEndDate()))
                                - milisegundosEntreDosFechas(abonadoServicio.getFecDesde(), abonadoServicio.getFecHasta()));
                    }

                    // Si no encuentro el servicio relacionado hay que crearlo
                    if (abonadoServicio == null) {
                        abonadoServicio = new AbonadoServicioCCDTO();

                        abonadoServicio.setAbonado(abonado);
                        abonadoServicio.setServicio(new ServiciosMKDTO(servicioMasmovilExternalClient.getCodServicio()));
                        abonadoServicio.setTxtConcepto(itemPackageInstance.getPackageName());
                        abonadoServicio.setFecDesde(UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractStartDate()));
                        abonadoServicio.setFecHasta(UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractEndDate()));
                        abonadoServicio.setImpPrecio(itemPackageInstance.getPrice());
                        abonadoServicio.setExtraData(itemPackageInstance.getPackageInstanceID());

                        abonadoServicio.setFecOperacion(calendar.getTime());

                        abonado.getServicios().add(abonadoServicio);

                        requiereGuardar = true;
                    } else {

                        if (!abonadoServicio.getServicio().getId().equals(servicioMasmovilExternalClient.getCodServicio())) {
                            abonadoServicio.setServicio(new ServiciosMKDTO(servicioMasmovilExternalClient.getCodServicio()));
                            requiereGuardar = true;
                        }

                        if (StringUtils.equals(abonadoServicio.getTxtConcepto(), itemPackageInstance.getPackageName())) {
                            abonadoServicio.setTxtConcepto(itemPackageInstance.getPackageName());
                            requiereGuardar = true;
                        }

                        if (UtilsEnum.instance.compararFechas(abonadoServicio.getFecDesde(),
                                UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractStartDate())) != 0) {
                            abonadoServicio.setFecDesde(UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractStartDate()));
                            requiereGuardar = true;
                        }

                        if (UtilsEnum.instance.compararFechas(abonadoServicio.getFecHasta(),
                                UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractEndDate())) != 0) {
                            abonadoServicio.setFecHasta(UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractEndDate()));
                            requiereGuardar = true;
                        }

                        if (!abonadoServicio.getImpPrecio().equals(itemPackageInstance.getPrice())) {
                            abonadoServicio.setImpPrecio(itemPackageInstance.getPrice());
                            requiereGuardar = true;
                        }

                        abonadoServicio.setFecOperacion(calendar.getTime());
                    }
                }
            }
        }

        return requiereGuardar;
    }

    private void sincronizarCargoExtra(AbonadosCCDTO abonado, List<ItemPackageInstanceAdvanced> itemPackageInstanceAdvancedList,
            List<ServicioMasmovilExternalClientPRDTO> servicioMasmovilExternalClientAllList) throws DataRuleException, DataErrorException {

        for (ItemPackageInstanceAdvanced itemPackageInstanceAdvancedLoop : itemPackageInstanceAdvancedList) {

            ItemPackageInstance itemPackageInstance = itemPackageInstanceAdvancedLoop.getItemPackageInstance();

            if (itemPackageInstance.getPackageType() == PackageTypeEnum.CHANGE_PACKAGE) {

                ConceptosBIDTO concepto = packageIDToConcepto(itemPackageInstance.getPackageID(), servicioMasmovilExternalClientAllList);

                if (concepto == null) {
                    if (LOGGER.isInfoEnabled())
                        LOGGER.info(String.format("Concepto no encontrado. ItemPackageInstance: %s", itemPackageInstance.toString()));
                } else {
                    ClientesBIDTO clienteBi = searchPeriodoCliente(abonado.getCiclo().getId(), itemPackageInstance.getContractStartDate(),
                            abonado.getCliente().getId());

                    if (clienteBi.getIndFacturado() == 1) {
                        throw new DataErrorException(String.format(
                                "Periodo ya facturado. Periodo: %d, Cliente: %d, Abonado: %s y ItemPackageInstance: %s", abonado.getCiclo().getId(),
                                abonado.getCliente().getId(), abonado.getTxtTerminal(), itemPackageInstance.toString()));
                    }

                    CargosBIDTO cargo = new CargosBIDTO();

                    cargo.setCodCliente(abonado.getCliente().getId());
                    cargo.setCodAbonado(abonado.getId());
                    cargo.setConcepto(concepto);
                    cargo.setCodModulo(6l);
                    cargo.setNumUnidades(1d);
                    cargo.setImpCargo(itemPackageInstance.getPrice());
                    cargo.setFecCargos(UtilsEnum.instance.limpiarFecha(itemPackageInstance.getContractStartDate()));
                    cargo.setNumFactinterno(0l);
                    cargo.setPeriodo(new PeriodosBIDTO(clienteBi.getCodPeriodo()));
                    cargo.setIndFacturable(1);
                    cargo.setIndDebe(1);

                    if (!existsCargo(cargo)) {
                        cargosBIService.create(cargo);
                    }
                }
            }
        }
    }

    private boolean existsCargo(CargosBIDTO cargo) throws DataRuleException, DataErrorException {
        CargosBIDTO cargoFind = new CargosBIDTO();

        cargoFind.setCodCliente(cargo.getCodCliente());
        cargoFind.setCodAbonado(cargo.getCodAbonado());
        cargoFind.setConcepto(cargo.getConcepto());
        cargoFind.setPeriodo(cargo.getPeriodo());

        List<CargosBIDTO> cargoList = cargosBIService.find(cargoFind);

        if (cargoList != null && !cargoList.isEmpty()) {
            for (CargosBIDTO cargoLoop : cargoList) {
                if (cargoLoop.getImpCargo().equals(cargo.getImpCargo()) && cargoLoop.getFecCargos().compareTo(cargo.getFecCargos()) == 0) {
                    return true;
                }
            }
        }

        return false;
    }

    private ClientesBIDTO searchPeriodoCliente(long codCliclo, Date fecha, long codCliente) throws DataRuleException, DataErrorException {
        PeriodosBIDTO periodo = null;
        List<PeriodosBIDTO> periodosList = periodosBIService.findAll();

        if (periodosList != null) {
            for (PeriodosBIDTO periodosLoop : periodosList) {
                if (periodosLoop.getCodCiclo() == codCliclo && periodosLoop.getFecDesde().compareTo(fecha) <= 0
                        && fecha.compareTo(periodosLoop.getFecHasta()) < 0) {
                    periodo = periodosLoop;
                    break;
                }
            }
        }

        if (periodo == null) {
            throw new DataErrorException(
                    String.format("No encontrado un periodo para ciclo: %d y fecha: %tY-%tm-%td", codCliclo, fecha, fecha, fecha));
        }

        ClientesBIDTO cliente = new ClientesBIDTO();

        cliente.setCodCliente(codCliente);
        cliente.setCodPeriodo(periodo.getId());

        List<ClientesBIDTO> clientesBiList = clientesBIService.find(cliente);

        if (clientesBiList == null || clientesBiList.isEmpty()) {
            throw new DataErrorException(String.format("No encontrado un periodo para el cliente: %d, ciclo: %d y fecha: %tY-%tm-%td", codCliente,
                    codCliclo, fecha, fecha, fecha));
        }

        if (clientesBiList.size() == 1) {
            return clientesBiList.get(0);
        } else {
            throw new DataErrorException(String.format("Encontrado más del un periodo para el cliente: %d, ciclo: %d, fecha: %tY-%tm-%td", codCliente,
                    codCliclo, fecha, fecha, fecha));
        }
    }

    private boolean solapeRangoFechas(Date fecDesde1, Date fecHasta1, Date fecDesde2, Date fecHasta2) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(4000, 0, 1, 0, 0, 0);

        if (fecHasta1 == null) {
            fecHasta1 = calendar.getTime();
        }

        if (fecHasta2 == null) {
            fecHasta2 = calendar.getTime();
        }

        return !(fecHasta2.compareTo(fecDesde1) <= 0 || fecDesde2.compareTo(fecHasta1) >= 0);
    }

    private void validarSolapeAbonadoServicio(AbonadosCCDTO abonado) throws DataErrorException {
        StringBuilder error = new StringBuilder();

        if (abonado.getServicios() != null) {
            for (int vIndex1 = 0; vIndex1 < abonado.getServicios().size(); vIndex1++) {
                for (int vIndex2 = vIndex1 + 1; vIndex2 < abonado.getServicios().size(); vIndex2++) {
                    if (solapeAbonadoServicio(abonado.getServicios().get(vIndex1), abonado.getServicios().get(vIndex2))) {
                        if (!error.toString().isEmpty()) {
                            error.append(" ---- ");
                        }

                        error.append(String.format("El servicio %s (%d) [%s-%s] se solapa con el servicio %s (%d) [%s-%s]",
                                abonado.getServicios().get(vIndex1).getTxtConcepto() != null ? abonado.getServicios().get(vIndex1).getTxtConcepto()
                                        : abonado.getServicios().get(vIndex1).getServicio().getName(), //
                                abonado.getServicios().get(vIndex1).getServicio().getId(), //
                                abonado.getServicios().get(vIndex1).getFecDesde(), //
                                abonado.getServicios().get(vIndex1).getFecHasta(), //
                                abonado.getServicios().get(vIndex2).getTxtConcepto() != null ? abonado.getServicios().get(vIndex2).getTxtConcepto()
                                        : abonado.getServicios().get(vIndex2).getServicio().getName(), //
                                abonado.getServicios().get(vIndex2).getServicio().getId(), //
                                abonado.getServicios().get(vIndex2).getFecDesde(), //
                                abonado.getServicios().get(vIndex2).getFecHasta()));
                    }
                }
            }
        }

        if (!error.toString().isEmpty()) {
            throw new DataErrorException("No se puede asociar servicios al abonado " + abonado.getTxtTerminal() + " perteneciente al cliente "
                    + abonado.getCliente().getId() + " ya que hay al menos dos servicios que se solapan: ---- " + error.toString());
        }
    }

    private boolean solapeAbonadoServicio(AbonadoServicioCCDTO abonadoServicio1, AbonadoServicioCCDTO abonadoServicio2) {
        if (abonadoServicio1.getServicio().getId().equals(abonadoServicio2.getServicio().getId())) {
            return solapeRangoFechas(abonadoServicio1.getFecDesde(), abonadoServicio1.getFecHasta(), abonadoServicio2.getFecDesde(),
                    abonadoServicio2.getFecHasta());
        } else {
            return false;
        }
    }

    /**
     * Devuelve la próxima fecha de ejecución dado el código de ejecución del mensaje
     * 
     * @param codExecution
     *            El valor debe de ser mayor o igual 1
     * @return
     */
    private Date nextExecution(int codExecution) {
        double incremento = Math.pow(MAX_HOURS_EXECUTION, 1.0 / (MAX_COD_EXECUTION - 1));

        Calendar calendar = Calendar.getInstance();

        calendar.add(Calendar.MILLISECOND,
                (int) Math.round((Math.pow(incremento, codExecution) - Math.pow(incremento, codExecution - 1.0)) * 3600 * 1000));

        return calendar.getTime();
    }

    private void enviarMail(int codExecution, long messageId, Exception e) {
        try {
            Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION + "_BBS_NOTIFICATIONS_PARLEM");

            if (!email.isPresent() || StringUtils.isBlank(email.get().getValor())) {
                email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION);
            }

            if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {

                Map<String, Object> values = new HashMap<>();

                values.put(MAIL_VALUE_MENSAJE_ID, messageId);

                values.put(MAIL_VALUE_ERROR, e.getMessage());

                Map<String, Object> params = new HashMap<>();
                params.put("values", values);

                if (codExecution == COD_EXECUTION_SEND_EMAIL_ERROR) {
                    params.put("title",
                            "Error de provisión. Corrija el problema, el sistema seguirá ejecutando el mensaje durante los próximos días.");
                } else {
                    params.put("title",
                            "Error de provisión. Durante los últimos días se ha intentado provisionar pero no ha sido posible, se finaliza la ejecución.");
                }

                MailDTO mail = new MailDTO();
                mail.setSubject("Provisión mensaje " + messageId + " en " + this.getClass().getName());
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(email.get().getValor())));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    private void tratarError(MessageMQDTO message, Exception exception) {
        try {
            if (message.getCodEx() == COD_EXECUTION_SEND_EMAIL_ERROR || message.getCodEx() == MAX_COD_EXECUTION) {
                enviarMail(message.getCodEx(), message.getId(), exception);
            }

            if (message.getCodEx() < MAX_COD_EXECUTION) {
                message.setRelaunch(true);
                message.setRelaunchDate(nextExecution(message.getCodEx() + 1));
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    private boolean sincronizarFechaInstalacion(AbonadosCCDTO abonado, Subscription subscription) {
        boolean requiereGuardar = false;

        if (abonado.getFecInstalacion() == null && subscription.getFirstActivationDate() != null) {
            abonado.setFecInstalacion(subscription.getFirstActivationDate());
            requiereGuardar = true;
        }

        return requiereGuardar;
    }

    private void sincronizarFechaBaja(AbonadosCCDTO abonado, List<ItemPackageInstanceAdvanced> itemPackageInstanceAdvancedList)
            throws DataRuleException, DataErrorException {
        if (abonado.getFecBaja() == null) {
            MotivosOperGEDTO motivosOperBaja;

            Optional<ParamGSDTO> param = gsParamService.find(PARAM_MQ_LISTENER_BBS_NOTIFICATIONS_PARLEM_MOTIVO_OPER_BAJA);
            if (param.isPresent() && StringUtils.isNumeric(param.get().getValor())) {
                motivosOperBaja = new MotivosOperGEDTO(Long.parseLong(param.get().getValor()));
            } else {
                throw new DataErrorException(String.format("Falta parámetro %s", PARAM_MQ_LISTENER_BBS_NOTIFICATIONS_PARLEM_MOTIVO_OPER_BAJA));
            }

            Date fecBaja = null;

            for (ItemPackageInstanceAdvanced itemPackageInstanceAdvancedLoop : itemPackageInstanceAdvancedList) {

                ItemPackageInstance itemPackageInstance = itemPackageInstanceAdvancedLoop.getItemPackageInstance();

                if (itemPackageInstance.getPackageType() == PackageTypeEnum.SUBSCRIPTION_INITIAL) {
                    if (itemPackageInstance.getContractEndDate() == null) {
                        fecBaja = null;
                    } else {
                        if (fecBaja == null || itemPackageInstance.getContractEndDate().compareTo(fecBaja) > 0) {
                            fecBaja = itemPackageInstance.getContractEndDate();
                        }
                    }
                }
            }

            if (fecBaja != null) {
                abonado.setFecBaja(UtilsEnum.instance.addDaysToDate(fecBaja, 1));
                abonado.setAbonadoObs(new AbonadoObsCCDTO());
                abonado.getAbonadoObs().setMotivo(motivosOperBaja);
                abonadosCCService.bajaAbonado(abonado);
            }
        }
    }

    private AbonadosCCDTO sincronizarAnularBajaRehabilitacion(AbonadosCCDTO abonado, Subscription subscription)
            throws DataRuleException, DataErrorException {
        if (abonado.getFecInstalacion() != null && abonado.getFecBaja() != null && subscription.getFirstActivationDate() != null) {

            int comparacion = UtilsEnum.instance.limpiarFecha(subscription.getFirstActivationDate())
                    .compareTo(UtilsEnum.instance.addDaysToDate(abonado.getFecBaja(), -1));

            if (comparacion == 0) {
                abonadosCCService.anularBajaAbonado(abonado);
                return configurarAbonado(abonado.getId());
            } else if (comparacion > 0) {
                MotivosOperGEDTO motivosOperRehabilitacion;

                Optional<ParamGSDTO> param = gsParamService.find(PARAM_MQ_LISTENER_BBS_NOTIFICATIONS_PARLEM_MOTIVO_OPER_REHABILITACION);
                if (param.isPresent() && StringUtils.isNumeric(param.get().getValor())) {
                    motivosOperRehabilitacion = new MotivosOperGEDTO(Long.parseLong(param.get().getValor()));
                } else {
                    throw new DataErrorException(
                            String.format("Falta parámetro %s", PARAM_MQ_LISTENER_BBS_NOTIFICATIONS_PARLEM_MOTIVO_OPER_REHABILITACION));
                }

                abonado.setAbonadoObs(new AbonadoObsCCDTO());
                abonado.getAbonadoObs().setMotivo(motivosOperRehabilitacion);
                abonado.getAbonadoObs().setFecOperacion(subscription.getFirstActivationDate());
                abonadosCCService.rehabilitarAbonado(abonado);
                return configurarAbonado(abonado.getId());
            }
        }

        return abonado;
    }

    private long milisegundosEntreDosFechas(Date fecDesde, Date fecHasta) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(4000, 0, 1, 0, 0, 0);

        if (fecHasta == null) {
            fecHasta = calendar.getTime();
        }

        return fecHasta.getTime() - fecDesde.getTime();
    }

    private void inicializarFecOperacionServicios(AbonadosCCDTO abonado) {
        if (abonado.getServicios() != null) {
            for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
                abonadoServicioLoop.setFecOperacion(abonadoServicioLoop.getFecDesde());
            }
        }
    }

    private void limpiarFecOperacionServicios(AbonadosCCDTO abonado) {
        if (abonado.getServicios() != null) {
            for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
                abonadoServicioLoop.setFecOperacion(null);
            }
        }

        if (abonado.getServiciosBorrados() != null) {
            for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServiciosBorrados()) {
                abonadoServicioLoop.setFecOperacion(null);
            }
        }
    }

    private void ordenarAbonadoServicios(AbonadosCCDTO abonadoPadre) {
        Collections.sort(abonadoPadre.getServicios(), new Comparator<AbonadoServicioCCDTO>() {

            @Override
            public int compare(AbonadoServicioCCDTO o1, AbonadoServicioCCDTO o2) {
                if (o1 == o2) {
                    return 0;
                } else {
                    if (o1.getServicio().getId().equals(o2.getServicio().getId())) {
                        return o1.getFecOperacion().compareTo(o2.getFecOperacion());
                    } else {
                        return o1.getServicio().getId().compareTo(o2.getServicio().getId());
                    }
                }
            }
        });
    }

    private long getCodAbonadoFromExternalID(GetSubscriptionResponse getSubscriptionResponse) throws DataErrorException {
        if (StringUtils.isBlank(getSubscriptionResponse.getSubscription().getExternalID())) {
            throw new DataErrorException(String.format("La suscripción %s asociada a la línea %s no tiene asignado el identificador externo.",
                    getSubscriptionResponse.getSubscription().getSubscriptionID(), getSubscriptionResponse.getSubscription().getMsisdn()));
        }

        // Según Parlem, la cadena de texto estará delimitada por un espacio en blanco, antes del espacio en blanco estará la marca y después el
        // código del abonado.
        String[] splitExternalID = getSubscriptionResponse.getSubscription().getExternalID().split(" ");

        if (splitExternalID.length == 1 || !StringUtils.isNumeric(splitExternalID[1])) {
            throw new DataErrorException(String.format("La suscripción %s asociada a la línea %s tiene un valor de ExternlaID no válido \"%s.\"",
                    getSubscriptionResponse.getSubscription().getSubscriptionID(), getSubscriptionResponse.getSubscription().getMsisdn(),
                    getSubscriptionResponse.getSubscription().getExternalID()));
        }

        return Long.parseLong(splitExternalID[1]);
    }
}
