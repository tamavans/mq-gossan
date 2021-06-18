package es.gossan.mq.it.thirdparties.ptv.zapi.connector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.ServicioPTVZapiPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.zapi.ZapiDataException;
import es.gossan.it.zapi.ZapiService;
import es.gossan.it.zapi.model.AddPackage;
import es.gossan.it.zapi.model.CreateCustomer;
import es.gossan.it.zapi.model.CreateSubscriber;
import es.gossan.it.zapi.model.DeleteSubscriber;
import es.gossan.it.zapi.model.DeviceConfig;
import es.gossan.it.zapi.model.Packages;
import es.gossan.it.zapi.model.Packages.PackageDetail;
import es.gossan.it.zapi.model.ResponseContracts;
import es.gossan.it.zapi.model.ResponseContracts.Contracts;
import es.gossan.it.zapi.model.ResponseRegion;
import es.gossan.it.zapi.model.ResponseSubscriber;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioPTVZapiPRService;
import es.gossan.mq.it.thirdparties.service.TVAPIService;

public class ZapiConnector implements TVAPIService {

    private ZapiService service = null;

    private ServicioPTVZapiPRService servicioPTVZapiPRService;

    public ZapiConnector(ZapiService service, ServicioPTVZapiPRService servicioPTVZapiPRService) {
        this.service = service;
        this.servicioPTVZapiPRService = servicioPTVZapiPRService;
    }

    @Override
    public String createCustomer(ClienteCCDTO customer) throws DataErrorException {
        Optional<String> response = Optional.empty();

        try {
            Optional<ResponseContracts.Detalle> availablesContracts = service.contracts();

            if (availablesContracts.isPresent()) {
                Contracts contract = availablesContracts.get().getContrato().get(0);
                CreateCustomer zapiCustomer = GetZapiCustomer.FROM.customer(customer);
                zapiCustomer.setTercero(contract.getTercero());
                zapiCustomer.setContratoProvisional(contract.getCttprv());
                response = service.createCustomer(zapiCustomer);
            }
        } catch (ZapiDataException e) {
            throw new DataErrorException(e.getMessage(), e);
        }

        if (!response.isPresent())
            throw new DataErrorException("No data");

        return response.get();
    }

    @Override
    public List<AbonadoAtributoCCDTO> createSubscriber(ClienteCCDTO customer, AbonadosCCDTO subscriber) throws DataErrorException {

        List<AbonadoAtributoCCDTO> subscriberValues = Collections.emptyList();
        try {
            Optional<ResponseContracts.Detalle> availablesContracts = service.contracts();

            if (availablesContracts.isPresent()) {

                Contracts contract = availablesContracts.get().getContrato().get(0);
                Optional<ResponseRegion.Detalle> responseRegion = service.region(contract.getContrato());

                if (responseRegion.isPresent()) {

                    CreateSubscriber zapiSubscriber = new CreateSubscriber();
                    zapiSubscriber.setContrato(contract.getContrato());
                    zapiSubscriber.setCuarto(customer.getAttribute(Constantes.Atributos.TV.ZAPI_CUSTOMER_ID)
                            .orElseThrow(() -> new DataErrorException("No Zapi ID")).getValue());
                    zapiSubscriber.setTarjetaAnyoCaducidad("0");
                    zapiSubscriber.setTarjetaCvv("0");
                    zapiSubscriber.setTarjetaMesCaducidad("0");
                    zapiSubscriber.setTarjetaNumero("0");

                    if (responseRegion.get().getRegiones() != null && !responseRegion.get().getRegiones().isEmpty())
                        zapiSubscriber.setRegion(responseRegion.get().getRegiones().get(0).getReferencia());

                    Optional<ResponseSubscriber.Detalle> response = service.createSubscriber(zapiSubscriber);
                    if (response.isPresent()) {
                        subscriberValues = new ArrayList<>(3);
                        subscriberValues.add(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_USER),
                                response.get().getSuscriber().getUsuario()));
                        subscriberValues.add(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_PASSWD),
                                response.get().getSuscriber().getPassword()));
                        subscriberValues.add(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE),
                                response.get().getSuscriber().getPeticion()));

                        for (PackageDetail pack : getPackages(contract.getContrato(), subscriber)) {
                            service.addPackage(new AddPackage(contract.getContrato(), response.get().getSuscriber().getPeticion(), pack.getCodigo(),
                                    pack.getTipo()));
                        }

                        Optional<String> setTopBox = subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SET_TOP_BOX);
                        if (setTopBox.isPresent()) {
                            DeviceConfig deviceConfig = new DeviceConfig();
                            deviceConfig.setContract(contract.getContrato());
                            deviceConfig.setDeviceId(setTopBox.get());
                            deviceConfig.setSubscriberCode(response.get().getSuscriber().getPeticion());
                            service.createDevice(deviceConfig);
                        }

                    }
                }
            }
        } catch (ZapiDataException zde) {
            throw new DataErrorException(zde);
        }

        return subscriberValues;
    }

    private List<PackageDetail> getPackages(String contract, AbonadosCCDTO subscriber) throws DataErrorException {

        try {
            Optional<Packages.Detalle> contractablePackages = service.packages(contract);
            if (contractablePackages.isPresent() && contractablePackages.get().getPaquetes() != null) {

                List<ServicioPTVZapiPRDTO> listService = servicioPTVZapiPRService.findAll();

                if (listService != null && !listService.isEmpty()) {
                    Set<Long> subscriberServices = subscriber.getServicios().stream().map(serv -> serv.getServicio().getId())
                            .collect(Collectors.toSet());

                    Set<String> services = listService.stream().filter(p -> subscriberServices.contains(p.getCodServicio()))
                            .map(ServicioPTVZapiPRDTO::getZapiTemplate).distinct().collect(Collectors.toSet());

                    return contractablePackages.get().getPaquetes().stream().filter(pack -> services.contains(pack.getCodigo()))
                            .collect(Collectors.toList());

                }
            }
        } catch (ZapiDataException | DataRuleException ex) {
            throw new DataErrorException(ex);
        }

        return Collections.emptyList();
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> contractableServices) throws DataErrorException {
        if (contractableServices != null && !contractableServices.isEmpty()) {
            try {
                List<ServicioPTVZapiPRDTO> listPTVService = servicioPTVZapiPRService.findAll();
                if (listPTVService != null && !listPTVService.isEmpty()) {
                    Set<Long> idsContractablesServices = contractableServices.stream().map(abserv -> abserv.getServicio().getId())
                            .collect(Collectors.toSet());
                    return listPTVService.parallelStream().filter(ptvService -> idsContractablesServices.contains(ptvService.getCodServicio()))
                            .count() > 0;
                }
            } catch (DataRuleException e) {
                throw new DataErrorException(e.getMessage(), e);
            }
        }
        return false;
    }

    @Override
    public void unsuscribeServices(AbonadosCCDTO subscriber) throws DataErrorException {

        try {
            Optional<ResponseContracts.Detalle> availablesContracts = service.contracts();

            if (availablesContracts.isPresent()) {

                Contracts contract = availablesContracts.get().getContrato().get(0);

                final String subscriberCode = subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE)
                        .orElseThrow(() -> new DataErrorException("No Zapi user"));
                Optional<String> setTopBox = subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SET_TOP_BOX);

                if (setTopBox.isPresent()) {
                    DeviceConfig deviceConfig = new DeviceConfig();
                    deviceConfig.setContract(contract.getContrato());
                    deviceConfig.setDeviceId(setTopBox.get());
                    deviceConfig.setSubscriberCode(subscriberCode);
                    service.deleteDevice(deviceConfig);
                }

                DeleteSubscriber deleteSubscriber = new DeleteSubscriber();
                deleteSubscriber.setContratct(contract.getContrato());
                deleteSubscriber.setSubscriberCode(subscriberCode);
                service.deleteSubscriber(deleteSubscriber);
            }
        } catch (ZapiDataException ex) {
            throw new DataErrorException(ex);
        }
    }
}
