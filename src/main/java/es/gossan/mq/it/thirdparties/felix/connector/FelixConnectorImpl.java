package es.gossan.mq.it.thirdparties.felix.connector;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.alea.felix.rest.FacadeFelix;
import es.gossan.alea.felix.rest.FelixUtilsEnum;
import es.gossan.alea.felix.rest.IFacadeAlea;
import es.gossan.alea.felix.rest.dto.CustomerDTO;
import es.gossan.alea.felix.rest.dto.ProductPackageDTO;
import es.gossan.alea.felix.rest.dto.ProductPackageGroupDTO;
import es.gossan.alea.felix.rest.exception.RESTAleaException;
import es.gossan.alea.felix.rest.request.RequestCustomer;
import es.gossan.alea.felix.rest.request.RequestPackage;
import es.gossan.common.dto.app.cc.abonados.AbonadoArticuloCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.DireccionClienteCCDTO;
import es.gossan.common.dto.app.ge.direccion.DireccionCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.pr.FelixPRDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.it.data.cc.AbonadoArticuloCCService;
import es.gossan.mq.it.data.cc.DireccionClienteCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.model.FtthInfo;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

public class FelixConnectorImpl implements FtthAPIConnector {

    @Autowired
    private DireccionClienteCCService direccionClienteCCService;
    @Autowired
    private AbonadoArticuloCCService abonadoArticuloCCService;
    @Autowired
    private GSParamService gsParamService;

    private FelixConnection felixConnecion;
    private IFacadeAlea facadeAlea;

    public FelixConnectorImpl(FelixConnection felixConnecion) {
        this.felixConnecion = felixConnecion;

        facadeAlea = new FacadeFelix();
    }

    private FelixPRDTO configure(ClienteCCDTO cliente) throws DataErrorException, DataRuleException {
        DireccionCCDTO dirInstalacion = new DireccionCCDTO();
        dirInstalacion.setTipoDireccion(new TipoDireccionCCDTO(TipoDireccionEnum.INSTALACION.getValor(), TipoDireccionEnum.INSTALACION.name()));
        DireccionClienteCCDTO direccionCliente = new DireccionClienteCCDTO(cliente, dirInstalacion);
        List<DireccionClienteCCDTO> list = direccionClienteCCService.find(direccionCliente);
        if (list != null && !list.isEmpty()) {
            return felixConnecion.getConnection(list.get(0).getDireccion());
        } else {
            return felixConnecion.getConnection();
        }
    }

    private String getIdExterno(ClienteCCDTO cliente) throws DataErrorException, DataRuleException {
        FelixPRDTO conn = configure(cliente);

        if (felixConnecion.isShareConn(conn))
            return new StringBuilder(conn.getPerfil()).append(FelixUtilsEnum.TOKEN_ID_SEPARATOR).append(cliente.getId()).toString();
        return String.valueOf(cliente.getId());
    }

    @Override
    public Optional<String> getCustomerId(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public boolean existsCustomer(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public String createCustomer(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public Optional<FtthInfo> statusService(FtthInfo filter) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public Optional<String> createSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public boolean existsSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            return findProductPackageGroup(abonado) != null;
        } catch (RESTAleaException | DataRuleException e) {
            throw new DataErrorException(e);
        }
    }

    @Override
    public Optional<String> updateSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public void unsubscribeSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("Funcionaliad no implementada");
    }

    @Override
    public void activateSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            activateDeactivateSuscription(abonado, Boolean.TRUE);
        } catch (RESTAleaException | DataRuleException e) {
            throw new DataErrorException(e);
        }
    }

    @Override
    public void deactivateSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            activateDeactivateSuscription(abonado, Boolean.FALSE);
        } catch (RESTAleaException | DataRuleException e) {
            throw new DataErrorException(e);
        }
    }

    private ProductPackageGroupDTO obtenerPaquete(ClienteCCDTO cliente, String id) throws DataErrorException, DataRuleException {
        try {
            FelixPRDTO conn = configure(cliente);
            RequestPackage request = new RequestPackage(conn.getToken(), conn.getUrl());
            request.setProductPacakgeGroup(new ProductPackageGroupDTO());
            request.getProductPacakgeGroup().setId(id);
            return facadeAlea.obtenerPackagesGroup(request);
        } catch (RESTAleaException e) {
            throw new DataErrorException(e);
        }
    }

    private void activateDeactivateSuscription(AbonadosCCDTO abonado, boolean active)
            throws DataErrorException, DataRuleException, RESTAleaException {

        if (abonado.getCliente() == null || abonado.getCliente().getId() == null) {
            throw new DataErrorException("Falta datos de cliente");
        }

        FelixPRDTO conn = configure(abonado.getCliente());

        ProductPackageGroupDTO productPackageGroup = findProductPackageGroup(abonado);

        if (productPackageGroup == null)
            throw new DataErrorException("Product Package Groupe no encontrado para el abonado " + abonado.getTxtTerminal());

        RequestPackage requestPackage = new RequestPackage(conn.getToken(), conn.getUrl());
        requestPackage.setProductPacakgeGroup(new ProductPackageGroupDTO());
        requestPackage.getProductPacakgeGroup().setId(productPackageGroup.getId());
        requestPackage.setPpGroupUpdate(FelixUtilsEnum.instance.toPPGUpdate(facadeAlea.obtenerPackagesGroup(requestPackage)));
        requestPackage.getPpGroupUpdate().setActive(active);
        facadeAlea.actualizarProductPackageGroup(requestPackage);
    }

    private ProductPackageGroupDTO findProductPackageGroup(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException, RESTAleaException {

        if (abonado.getCliente() == null || abonado.getCliente().getId() == null) {
            throw new DataErrorException("Falta datos de cliente");
        }

        Optional<ParamGSDTO> param = gsParamService.find(FinalParamGSEnum.ALEA_ONT);

        if (!param.isPresent() || StringUtils.isBlank(param.get().getValor())) {
            throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.ALEA_ONT.getKey());
        }

        AbonadoArticuloCCDTO abonadoArticuloFiltroONT = new AbonadoArticuloCCDTO();
        abonadoArticuloFiltroONT.setAbonado(abonado);
        abonadoArticuloFiltroONT.setArticulosAFiltrar(new ArrayList<>());

        for (String s : UtilsEnum.instance.tokenizer(param.get().getValor())) {
            abonadoArticuloFiltroONT.getArticulosAFiltrar().add(Long.parseLong(s));
        }

        List<AbonadoArticuloCCDTO> listAbonadoArticulo = abonadoArticuloCCService.obtenerArticulosInstalados(abonadoArticuloFiltroONT);

        if (listAbonadoArticulo == null)
            return null;

        FelixPRDTO conn = configure(abonado.getCliente());

        RequestCustomer requestCustomer = new RequestCustomer(conn.getToken(), conn.getUrl());
        requestCustomer.setCliente(new CustomerDTO());
        requestCustomer.getCliente().setExternal_id(getIdExterno(abonado.getCliente()));
        CustomerDTO customer = facadeAlea.obtenerClienteExternalID(requestCustomer);

        if (customer == null || customer.getProduct_package_groups() == null)
            return null;

        ProductPackageGroupDTO productPackageGroup = null;

        for (AbonadoArticuloCCDTO abonadoArticulo : listAbonadoArticulo) {

            for (String ppg : customer.getProduct_package_groups()) {

                productPackageGroup = obtenerPaquete(abonado.getCliente(), ppg);

                if (productPackageGroup != null) {

                    for (ProductPackageDTO productPackage : productPackageGroup.getProduct_packages()) {

                        if (StringUtils.equalsIgnoreCase(productPackage.getSerial_number(), abonadoArticulo.getRefArticulo())) {

                            return productPackageGroup;
                        }
                    }
                }
            }
        }

        return null;
    }

}
