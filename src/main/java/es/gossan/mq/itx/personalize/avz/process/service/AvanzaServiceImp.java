package es.gossan.mq.itx.personalize.avz.process.service;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Optional;

import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.annotation.RequestScope;

import es.gossan.common.dto.app.bi.facturacion.TipoDocumentoEnum;
import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.co.cobros.CarteraCODTO;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.golix.client.ApiClient;
import es.gossan.it.golix.client.ApiException;
import es.gossan.it.golix.client.api.ControllerRestFelixApi;
import es.gossan.it.golix.client.model.CustomerDTO;
import es.gossan.it.golix.client.model.ProductPackageDTO;
import es.gossan.it.golix.client.model.ProductPackageGroupDTO;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.BusinessInternalException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.co.CarteraCOService;
import es.gossan.mq.it.data.co.IntroCarteraCOService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.golix.connector.GolixAuthenticationConnector;

@Component("avanzaService")
@RequestScope
@Transactional(rollbackFor = BusinessInternalException.class, propagation = Propagation.REQUIRED)
public class AvanzaServiceImp implements AvanzaService {

    private static final Logger lOGGER = Logger.getLogger(AvanzaServiceImp.class);

    @Autowired
    private IntroCarteraCOService introCarteraCOService;
    @Autowired
    private CarteraCOService carteraCOService;
    @Autowired
    @Lazy
    private GolixAuthenticationConnector golixAuthenticationConnector;
    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;

    private boolean debug = true;

    private ControllerRestFelixApi controllerRestFelixApi;

    public AvanzaServiceImp() {
        controllerRestFelixApi = new ControllerRestFelixApi(new ApiClient());
        controllerRestFelixApi.getApiClient().setDebugging(debug);
        controllerRestFelixApi.getApiClient().setConnectTimeout(60_000 * 15);
        controllerRestFelixApi.getApiClient().setReadTimeout(60_000 * 15);
        controllerRestFelixApi.getApiClient().setVerifyingSsl(false);
    }

    @Transactional(propagation = Propagation.NEVER)
    @Override
    public void controlImpagosGolix(int diasAntiguedad, int diasLimite) throws RuleBusinessException, BusinessException {
        try {
            Calendar fechaDiasAntiguedad = GregorianCalendar.getInstance();
            fechaDiasAntiguedad.add(Calendar.DAY_OF_MONTH, -1 * diasAntiguedad);

            Calendar fechaLimite = GregorianCalendar.getInstance();
            fechaLimite.add(Calendar.DAY_OF_MONTH, -1 * diasLimite);

            if (diasLimite < diasAntiguedad) {
                throw new RuleBusinessException("Los dias limite tiene que ser superior o igual a los días limite");
            }

            List<CarteraCODTO> listCartera = carteraCOService.findAll();
            if (listCartera != null) {
                for (CarteraCODTO iCartera : listCartera) {
                    try {
                        IntroCarteraCODTO introCartera = new IntroCarteraCODTO();
                        introCartera.setId(iCartera.getId());
                        introCartera = introCarteraCOService.findById(introCartera);

                        if (introCartera != null && //
                                introCartera.getFecIntro().compareTo(fechaLimite.getTime()) >= 0 && //
                                introCartera.getTipDocum() != TipoDocumentoEnum.ABONO.getId() && //
                                introCartera.getFecIntro().compareTo(fechaDiasAntiguedad.getTime()) <= 0) {

                            golixCortarPorImpago(introCartera.getCodCliente());
                        }
                    } catch (Exception ex) {
                        lOGGER.error(ex.getMessage(), ex);
                    }
                }
            }
        } catch (DataRuleException | DataErrorException ex) {
            throw new BusinessException(ex.getMessage(), ex);
        }
    }

    private void golixCortarPorImpago(long codCliente) throws BusinessException {
        try {
            AbonadosCCDTO abonado = new AbonadosCCDTO();
            abonado.setCliente(new ClienteCCDTO(codCliente));

            List<AbonadosCCDTO> listAbonados = abonadosCCService.find(abonado);

            for (AbonadosCCDTO iAbonado : listAbonados) {

                configureAttributes(iAbonado);

                Optional<String> optionalAttributeValue = iAbonado.getAttribute(Constantes.Atributos.Golix.CLIENTE_ID);

                if (optionalAttributeValue.isPresent()) {

                    controllerRestFelixApi.getApiClient().setBasePath(golixAuthenticationConnector.getUrl());
                    controllerRestFelixApi.getApiClient().setApiKey(golixAuthenticationConnector.login());

                    CustomerDTO customer = controllerRestFelixApi.felixGetCustomerUsingGET(Integer.valueOf(optionalAttributeValue.get()));

                    for (String iProductPackageGruops : customer.getProductPackageGroups()) {

                        ProductPackageGroupDTO productPackageGroup = controllerRestFelixApi
                                .obtenerPaqueteUsingGET(iProductPackageGruops.substring(iProductPackageGruops.lastIndexOf("/") + 1));

                        boolean update = false;

                        for (ProductPackageDTO iProductPackage : productPackageGroup.getProductPackages()) {
                            if (!((boolean) iProductPackage.getAdditionalInfo().get("ontpccustom"))) {
                                iProductPackage.getAdditionalInfo().replace("ontpccustom", true);
                                update = true;
                            }
                        }

                        if (update)
                            controllerRestFelixApi.felixUpdateProductPackageGroupUsingPUTWithHttpInfo(
                                    iProductPackageGruops.substring(iProductPackageGruops.lastIndexOf("/") + 1), productPackageGroup);
                    }
                }
            }
        } catch (DataRuleException | DataErrorException | ApiException ex) {
            throw new BusinessException(ex.getMessage(), ex);
        }
    }

    private void configureAttributes(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        List<AbonadoAtributoCCDTO> atributos = abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(abonado.getId())));
        abonado.setAtributos(atributos);
    }
}
