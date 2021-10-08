package es.gossan.mq.it.thirdparties.ptv.rest.movil.connector;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.PTVMovilServicioTipoEnum;
import es.gossan.common.dto.app.pr.ServicioPTVMovilPRDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.it.telecom.ptv.rest.movil.client.ApiException;
import es.gossan.it.telecom.ptv.rest.movil.client.api.LineasMovilesApi;
import es.gossan.it.telecom.ptv.rest.movil.client.model.Linea;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasActivateBonusBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasActivateBonusResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasAdvancedFindBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasBonusForLineBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasBonusForLineResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasBonusForLineResponseObjetoModelo;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasForzarCambioTarifaBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGetBonosBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGetBonosResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGetBonosResponseRegistro;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasUpdateTarifaBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasUpdateTarifaResponse;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.ptv.movil.actions.ServiciosContratablesPTV;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class PTVRestMovilConnectorImpl implements PhoneAPIConnector {

    private ServiciosContratablesPTV serviciosContratablesPTV;
    private PTVRestMovilAuthenticationService pTVAuthenticationService;
    private GestionDocumentalCCService gestionDocumentalCCService;
    private LineasMovilesApi lineasMovilesApi;

    public PTVRestMovilConnectorImpl(//
            String url, //
            ServiciosContratablesPTV serviciosContratablesPTV, //
            PTVRestMovilAuthenticationService pTVAuthenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        this(url, serviciosContratablesPTV, pTVAuthenticationService, gestionDocumentalCCService, null);
    }

    public PTVRestMovilConnectorImpl(//
            String url, //
            ServiciosContratablesPTV serviciosContratablesPTV, //
            PTVRestMovilAuthenticationService pTVAuthenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService, //
            LineasMovilesApi lineasMovilesApi) {

        this.serviciosContratablesPTV = serviciosContratablesPTV;
        this.pTVAuthenticationService = pTVAuthenticationService;
        this.gestionDocumentalCCService = gestionDocumentalCCService;

        if (lineasMovilesApi == null) {
            lineasMovilesApi = new LineasMovilesApi();
            lineasMovilesApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false);
        }
    }

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException {
        return Optional.empty();
    }

    @Override
    public boolean existsCustomer(ClienteCCDTO customer) throws DataErrorException {
        return false;
    }

    @Override
    public String createCustomer(ClienteCCDTO customer) throws DataErrorException {
        return StringUtils.EMPTY;
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {
        try {
            LineasAdvancedFindBody lineasAdvancedFindBody = new LineasAdvancedFindBody();

            lineasAdvancedFindBody.setTercero(pTVAuthenticationService.login().getCod());
            lineasAdvancedFindBody.setTelefono(msisdn);

            Linea linea = lineasMovilesApi.advancedFind(lineasAdvancedFindBody, pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(),
                    pTVAuthenticationService.getToken());

            return StringUtils.isNotBlank(linea.getTelf());
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, List<ServicioPTVMovilPRDTO>> serviciosDisponibles = null;
        try {
            serviciosDisponibles = serviciosContratablesPTV.serviciosDisponibles();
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
    public Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        return Optional.empty();
    }

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        return Optional.empty();
    }

    @Override
    public Optional<LineInfo> statusLine(LineInfo filter) throws DataErrorException {
        return Optional.empty();
    }

    @Override
    public void updateLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            LineasAdvancedFindBody lineasAdvancedFindBody = new LineasAdvancedFindBody();

            lineasAdvancedFindBody.setTercero(pTVAuthenticationService.login().getCod());
            lineasAdvancedFindBody.setTelefono(abonado.getTxtTerminal());

            Linea linea = lineasMovilesApi.advancedFind(lineasAdvancedFindBody, pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(),
                    pTVAuthenticationService.getToken());

            if (StringUtils.isBlank(linea.getTelf()))
                throw new DataErrorException("Línea " + abonado.getTxtTerminal() + " no encontrada en PTV");

            updateTarifa(linea, abonado.getServicios());

            updateBonos(linea, abonado.getServicios());
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
    }

    private boolean servicioActivo(AbonadoServicioCCDTO servicio) {
        Date now = UtilsEnum.instance.limpiarFecha(Calendar.getInstance().getTime());
        Date fecDesde = UtilsEnum.instance.limpiarFecha(servicio.getFecDesde());
        Date fecHasta = servicio.getFecHasta() == null ? null : UtilsEnum.instance.limpiarFecha(servicio.getFecHasta());
        return fecDesde.compareTo(now) <= 0 && (fecHasta == null || fecHasta.compareTo(now) > 0);
    }

    private Optional<ServicioPTVMovilPRDTO> buscarServicioPTVMovilTarifa(List<AbonadoServicioCCDTO> listServiciosContratados)
            throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioPTVMovilPRDTO>> listServiciosContratablesPTV = serviciosContratablesPTV.serviciosDisponibles();
        List<ServicioPTVMovilPRDTO> listServiciosPTVMovilActivos = new ArrayList<>();

        for (AbonadoServicioCCDTO servicioContratadoLoop : listServiciosContratados) {

            if (servicioActivo(servicioContratadoLoop) && listServiciosContratablesPTV.containsKey(servicioContratadoLoop.getServicio().getId())) {

                for (ServicioPTVMovilPRDTO servicioPTVMovilLoop : listServiciosContratablesPTV.get(servicioContratadoLoop.getServicio().getId())) {

                    if (servicioPTVMovilLoop.getIndTipo().equals(PTVMovilServicioTipoEnum.TARIFA.ordinal())) {

                        listServiciosPTVMovilActivos.add(servicioPTVMovilLoop);
                    }
                }
            }
        }

        if (listServiciosPTVMovilActivos.isEmpty()) {
            return Optional.empty();
        } else if (listServiciosPTVMovilActivos.size() == 1) {
            return Optional.of(listServiciosPTVMovilActivos.get(0));
        } else {
            throw new DataErrorException("Existe más de un servicio activo del tipo: " + PTVMovilServicioTipoEnum.TARIFA.name());
        }
    }

    private void updateTarifa(Linea linea, List<AbonadoServicioCCDTO> listServiciosContratados)
            throws DataErrorException, ApiException, DataRuleException {

        Optional<ServicioPTVMovilPRDTO> servicioContratablePTV = buscarServicioPTVMovilTarifa(listServiciosContratados);

        if (servicioContratablePTV.isPresent()) {
            String idTarifa = servicioContratablePTV.get().getIdPTV().split("@")[0].trim();

            if (!linea.getTarifa().equalsIgnoreCase(idTarifa)) {

                // Establezco la nueva tarifa
                LineasUpdateTarifaBody lineasUpdateTarifaBody = new LineasUpdateTarifaBody();

                lineasUpdateTarifaBody.setCodTercero(pTVAuthenticationService.login().getCod());
                lineasUpdateTarifaBody.setPeticion(linea.getPet());
                lineasUpdateTarifaBody.setTarifa(idTarifa);

                LineasUpdateTarifaResponse lineasUpdateTarifaResponse = lineasMovilesApi.updateTarifa(lineasUpdateTarifaBody,
                        pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

                if (!lineasUpdateTarifaResponse.getId().equalsIgnoreCase("OK")) {
                    throw new DataErrorException(lineasUpdateTarifaResponse.getId() + ": " + lineasUpdateTarifaResponse.getDes());
                }

                // Establezco la nueva tarifa se active
                LineasForzarCambioTarifaBody lineasForzarCambioTarifaBody = new LineasForzarCambioTarifaBody();

                lineasForzarCambioTarifaBody.setPeticion(linea.getPet());

                lineasMovilesApi.forzarCambioTarifa(lineasForzarCambioTarifaBody, pTVAuthenticationService.getPwd(),
                        pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());
            }
        }
    }

    private List<ServicioPTVMovilPRDTO> buscarServicioPTVMovilBonos(List<AbonadoServicioCCDTO> listServiciosContratados)
            throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioPTVMovilPRDTO>> listServiciosContratablesPTV = serviciosContratablesPTV.serviciosDisponibles();
        List<ServicioPTVMovilPRDTO> listServiciosPTVMovilActivos = new ArrayList<>();

        for (AbonadoServicioCCDTO servicioContratadoLoop : listServiciosContratados) {

            if (servicioActivo(servicioContratadoLoop) && listServiciosContratablesPTV.containsKey(servicioContratadoLoop.getServicio().getId())) {

                for (ServicioPTVMovilPRDTO servicioPTVMovilLoop : listServiciosContratablesPTV.get(servicioContratadoLoop.getServicio().getId())) {

                    if (servicioPTVMovilLoop.getIndTipo().equals(PTVMovilServicioTipoEnum.BONO_VOZ.ordinal())
                            || servicioPTVMovilLoop.getIndTipo().equals(PTVMovilServicioTipoEnum.BONO_DATOS.ordinal())) {

                        listServiciosPTVMovilActivos.add(servicioPTVMovilLoop);
                    }
                }
            }
        }

        return listServiciosPTVMovilActivos;
    }

    private void updateBonos(Linea linea, List<AbonadoServicioCCDTO> listServiciosContratados)
            throws ApiException, DataErrorException, DataRuleException {

        // Busco los bonos disponibles para la línea
        LineasBonusForLineBody lineasBonusForLineBody = new LineasBonusForLineBody();

        lineasBonusForLineBody.setPeticion(linea.getPet());

        LineasBonusForLineResponse lineasBonusForLineResponse = lineasMovilesApi.bonusForLine(lineasBonusForLineBody,
                pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

        // Si la línea no tiene bonos disponibles no hacemos nada
        if (lineasBonusForLineResponse != null //
                && lineasBonusForLineResponse.getObjetoModelo() != null //
                && !lineasBonusForLineResponse.getObjetoModelo().isEmpty()) {

            List<ServicioPTVMovilPRDTO> listServicioPTVMovilBonos = buscarServicioPTVMovilBonos(listServiciosContratados);

            for (ServicioPTVMovilPRDTO servicioPTVMovil : listServicioPTVMovilBonos) {
                boolean activarBono = false;
                String idBono = servicioPTVMovil.getIdPTV().split("@")[0].trim();

                // Tengo que verificar si el bono a instalar está disponible para la línea
                for (LineasBonusForLineResponseObjetoModelo lineasBonusForLineResponseObjetoModeloLoop : lineasBonusForLineResponse
                        .getObjetoModelo()) {

                    if (lineasBonusForLineResponseObjetoModeloLoop.getDescripcion().equalsIgnoreCase(idBono)) {
                        activarBono = true;
                        break;
                    }
                }

                if (activarBono) {
                    // Buscamos los bonos asigandos a la línea
                    LineasGetBonosBody lineasGetBonosBody = new LineasGetBonosBody();

                    lineasGetBonosBody.setPeticion(linea.getPet());

                    LineasGetBonosResponse lineasGetBonosResponse = lineasMovilesApi.getBonos(lineasGetBonosBody, pTVAuthenticationService.getPwd(),
                            pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

                    // Sí la línea tiene algun bono asignado verifico ai el bono a asignar ya está asigando
                    if (lineasGetBonosResponse != null //
                            && lineasGetBonosResponse.getRegistro() != null //
                            && !lineasGetBonosResponse.getRegistro().isEmpty()) {

                        for (LineasGetBonosResponseRegistro lineasGetBonosResponseRegistroLoop : lineasGetBonosResponse.getRegistro()) {

                            if (lineasGetBonosResponseRegistroLoop.getObjeto().equalsIgnoreCase(idBono)) {
                                activarBono = false;
                                break;
                            }
                        }
                    }

                    if (activarBono) {
                        // Activamos los bonos
                        LineasActivateBonusBody lineasActivateBonusBody = new LineasActivateBonusBody();

                        lineasActivateBonusBody.setCodTercero(pTVAuthenticationService.login().getCod());
                        lineasActivateBonusBody.setPeticion(linea.getPet());
                        lineasActivateBonusBody.setBono(idBono);

                        LineasActivateBonusResponse lineasActivateBonusResponse = lineasMovilesApi.activateBonus(lineasActivateBonusBody,
                                pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

                        if (!lineasActivateBonusResponse.getId().equalsIgnoreCase("OK")) {
                            throw new DataErrorException(lineasActivateBonusResponse.getId() + ": " + lineasActivateBonusResponse.getDes());
                        }
                    }
                }
            }
        }
    }
}
