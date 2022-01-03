package es.gossan.mq.it.thirdparties.ptv.ftth.connector;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.ServicioPTVFtthPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.telecom.ptv.ftth.client.ApiException;
import es.gossan.it.telecom.ptv.ftth.client.api.CoberturaApi;
import es.gossan.it.telecom.ptv.ftth.client.api.SubscripcionesApi;
import es.gossan.it.telecom.ptv.ftth.client.model.NormalizedAddress;
import es.gossan.it.telecom.ptv.ftth.client.model.RequestCreateSubscription;
import es.gossan.it.telecom.ptv.ftth.client.model.RequestNormalizedAddress;
import es.gossan.it.telecom.ptv.ftth.client.model.RequestOrderStatus;
import es.gossan.it.telecom.ptv.ftth.client.model.ResponseCoverage;
import es.gossan.it.telecom.ptv.ftth.client.model.ResponseCreateSubscription;
import es.gossan.it.telecom.ptv.ftth.client.model.ResponseOrderStatus;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.model.FtthInfo;
import es.gossan.mq.it.thirdparties.ptv.ftth.actions.ServiciosContratablesPTVFtth;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

public class PTVFtthConnectorImpl implements FtthAPIConnector {

    private ServiciosContratablesPTVFtth serviciosContratables;
    private PTVFtthAuthenticationService authenticationService;
    private SubscripcionesApi subscripcionesApi;
    private CoberturaApi coberturaApi;

    public PTVFtthConnectorImpl(//
            String url, //
            ServiciosContratablesPTVFtth serviciosContratables, //
            PTVFtthAuthenticationService authenticationService) {

        this(url, serviciosContratables, authenticationService, null, null);
    }

    public PTVFtthConnectorImpl(//
            String url, //
            ServiciosContratablesPTVFtth serviciosContratables, //
            PTVFtthAuthenticationService authenticationService, //
            SubscripcionesApi subscripcionesApi, //
            CoberturaApi coberturaApi) {

        this.serviciosContratables = serviciosContratables;
        this.authenticationService = authenticationService;

        if (subscripcionesApi != null) {
            this.subscripcionesApi = subscripcionesApi;
        } else {
            this.subscripcionesApi = new SubscripcionesApi();
            this.subscripcionesApi.getApiClient().setBasePath(url).setDebugging(true);
        }

        if (coberturaApi != null) {
            this.coberturaApi = coberturaApi;
        } else {
            this.coberturaApi = new CoberturaApi();
            this.coberturaApi.getApiClient().setBasePath(url).setDebugging(true);
        }
    }

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException {
        return Optional.empty();
    }

    @Override
    public boolean existsCustomer(ClienteCCDTO customer) throws DataErrorException {
        return true;
    }

    @Override
    public String createCustomer(ClienteCCDTO customer) throws DataErrorException {
        return StringUtils.EMPTY;
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles = null;
        try {
            serviciosDisponibles = serviciosContratables.serviciosDisponibles();
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
        for (AbonadoServicioCCDTO servicio : serviciosContratados) {
            if (serviciosDisponibles.containsKey(servicio.getServicio().getId()))
                return true;
        }
        return false;
    }

    @Override
    public Optional<String> createSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Map<Long, String> attributesAbonado = abonado.getAttributeMap();

            RequestCreateSubscription requestCreateSubscription = ConfigDataAccount.from.customer(cliente, abonado);

            requestCreateSubscription.setContratoOficial(authenticationService.getContrato());
            requestCreateSubscription.setCodigoTarifa(searchTarifa(abonado).orElseThrow(() -> new DataRuleException("Tarifa no encontrada")));
            requestCreateSubscription
                    .setNormalizedAddress(normalizedAddress(requestCreateSubscription, attributesAbonado.get(Constantes.Atributos.Ftth.ADDRESS_ID))
                            .orElseThrow(() -> new DataRuleException("Dirección no encontrada")));

            validarCovertura(requestCreateSubscription.getNormalizedAddress());

            ResponseCreateSubscription responseCreateSubscription = subscripcionesApi.createSubscription(requestCreateSubscription,
                    authenticationService.getAuth());

            return Optional.of(responseCreateSubscription.getDetalle().getNumPeticion());
        } catch (DataRuleException e) {
            throw new DataErrorException(e.getMessage(), e);
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    @Override
    public Optional<FtthInfo> statusService(FtthInfo filter) throws DataErrorException {
        try {
            filter.setStatus(FtthInfo.Status.IN_PROGRESS);

            RequestOrderStatus requestOrderStatus = new RequestOrderStatus();

            requestOrderStatus.setSuscriptionID(filter.getId());

            ResponseOrderStatus responseOrderStatus = subscripcionesApi.orderStatus(requestOrderStatus, authenticationService.getAuth());

            if (responseOrderStatus.getStatus().toLowerCase().contains("processed")) {
                filter.setStatus(FtthInfo.Status.ACTIVE);

                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(sdf.parse(StringUtils.left(responseOrderStatus.getProcessDate(), 10)));
                filter.setActiveDate(calendar.getTime());
            } else {
                filter.setStatus(FtthInfo.Status.REJECTED);
            }

            return Optional.of(filter);

        } catch (ParseException e) {
            throw new DataErrorException(e.getMessage(), e);
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    private Optional<String> searchTarifa(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles = null;

        serviciosDisponibles = serviciosContratables.serviciosDisponibles();

        for (AbonadoServicioCCDTO servicioContratado : abonado.getServicios()) {
            if (serviciosDisponibles.containsKey(servicioContratado.getServicio().getId())) {
                return Optional.of(serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getIdPTV());
            }
        }

        return Optional.empty();
    }

    private Optional<NormalizedAddress> normalizedAddress(RequestCreateSubscription requestCreateSubCription, String id) throws ApiException {
        RequestNormalizedAddress requestNormalizedAddress = new RequestNormalizedAddress();

        requestNormalizedAddress.setCountry("SPAIN");
        requestNormalizedAddress.setCounty(".");
        requestNormalizedAddress.setState(requestCreateSubCription.getProvincia());
        requestNormalizedAddress.setCity(requestCreateSubCription.getPoblacion());
        requestNormalizedAddress.setStreet(requestCreateSubCription.getNombreVia());
        requestNormalizedAddress.setPostalCode(requestCreateSubCription.getCodigoPostal());
        requestNormalizedAddress.setNumber(requestCreateSubCription.getNumeroVia());
        requestNormalizedAddress.setSettlementType("24"); // Calle

        List<NormalizedAddress> listNormalizeAddress = coberturaApi.normalizedAddress(requestNormalizedAddress, authenticationService.getAuth());

        for (NormalizedAddress iNormalizedAddress : listNormalizeAddress) {
            if (iNormalizedAddress.getRefID().equals(id)) {

                return Optional.of(iNormalizedAddress);
            }
        }

        return Optional.empty();
    }

    private void validarCovertura(NormalizedAddress normalizedAddress) throws ApiException, DataErrorException {
        ResponseCoverage responseCoverage = coberturaApi.coverage(normalizedAddress, authenticationService.getAuth());

        if (!responseCoverage.getStatus().toLowerCase().endsWith("true")) {
            throw new DataErrorException("Direccion sin covertura");
        }
    }

    @Override
    public Optional<String> getCustomerId(AbonadosCCDTO abonado) throws DataErrorException {
        return Optional.empty();
    }

    @Override
    public boolean existsCustomer(AbonadosCCDTO abonado) throws DataErrorException {
        return false;
    }

    @Override
    public String createCustomer(AbonadosCCDTO abonado) throws DataErrorException {
        return StringUtils.EMPTY;
    }

    @Override
    public boolean existsSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        return false;
    }

    @Override
    public Optional<String> updateSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        return Optional.empty();
    }

    @Override
    public void unsubscribeSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public void activateSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public void deactivateSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }
}