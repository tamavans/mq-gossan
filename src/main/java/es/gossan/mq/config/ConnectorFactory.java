package es.gossan.mq.config;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.it.lleidanet.LleidaNetBuilder;
import es.gossan.it.zapi.DummyCredentialImpl;
import es.gossan.it.zapi.Version;
import es.gossan.it.zapi.ZapiBuilder;
import es.gossan.it.zapi.model.security.Credential;
import es.gossan.mq.app.controller.ControllerMessages;
import es.gossan.mq.core.Context;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.pr.ServicioPTVZapiPRService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.finetwork.actions.ServiciosContratablesFinetwork;
import es.gossan.mq.it.thirdparties.finetwork.connector.FinetworkConnectorImpl;
import es.gossan.mq.it.thirdparties.golix.connector.GolixAuthenticationConnector;
import es.gossan.mq.it.thirdparties.lleidanet.connector.SignatureLleidaNetConnector;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.masmovil.connector.AuthenticationService;
import es.gossan.mq.it.thirdparties.masmovil.connector.AuthenticationServiceImpl;
import es.gossan.mq.it.thirdparties.masmovil.connector.MasMovilConnectorImpl;
import es.gossan.mq.it.thirdparties.opencable.actions.ServiciosContratablesOpencable;
import es.gossan.mq.it.thirdparties.opencable.connector.OpencableConnectorImpl;
import es.gossan.mq.it.thirdparties.paymefy.connector.PaymefyConnector;
import es.gossan.mq.it.thirdparties.ptv.fijo.actions.ServiciosContratablesPTVFijo;
import es.gossan.mq.it.thirdparties.ptv.fijo.connector.PTVFijoAuthenticationService;
import es.gossan.mq.it.thirdparties.ptv.fijo.connector.PTVFijoAuthenticationServiceImpl;
import es.gossan.mq.it.thirdparties.ptv.fijo.connector.PTVFijoConnectorImpl;
import es.gossan.mq.it.thirdparties.ptv.ftth.actions.ServiciosContratablesPTVFtth;
import es.gossan.mq.it.thirdparties.ptv.ftth.connector.PTVFtthAuthenticationService;
import es.gossan.mq.it.thirdparties.ptv.ftth.connector.PTVFtthAuthenticationServiceImpl;
import es.gossan.mq.it.thirdparties.ptv.ftth.connector.PTVFtthConnectorImpl;
import es.gossan.mq.it.thirdparties.ptv.movil.actions.ServiciosContratablesPTV;
import es.gossan.mq.it.thirdparties.ptv.movil.connector.PTVAuthenticationService;
import es.gossan.mq.it.thirdparties.ptv.movil.connector.PTVAuthenticationServiceImpl;
import es.gossan.mq.it.thirdparties.ptv.movil.connector.PTVConnectorImpl;
import es.gossan.mq.it.thirdparties.ptv.zapi.connector.ZapiConnector;
import es.gossan.mq.it.thirdparties.salesforce.connector.SalesforceAuthenticationConnector;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;
import es.gossan.mq.it.thirdparties.service.SignatureAPIService;
import es.gossan.mq.it.thirdparties.service.TVAPIService;

@Configuration
public class ConnectorFactory {

    private static Logger LOGGER = LogManager.getLogger(ControllerMessages.class);
    private Map<ConnectionProfile, PhoneAPIConnector> masmovilConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, TVAPIService> tvAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, SignatureAPIService> signatureAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> finetworkAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> opencableAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PaymefyConnector> paymefyAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, SalesforceAuthenticationConnector> salesforceAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, GolixAuthenticationConnector> golixAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> pTVAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> pTVFijoAPIConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, FtthAPIConnector> pTVFtthAPIConnectorCache = new HashMap<>();

    @Bean(name = "masmovilConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public PhoneAPIConnector getMasMovilServiceConnector(ServiciosContratablesMasMovil serviciosContratablesMasMovil, GSParamService gsParamService) {
        PhoneAPIConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!masmovilConnectorCache.containsKey(profile)) {
            connector = createMasMovilConnector(serviciosContratablesMasMovil, gsParamService);
            masmovilConnectorCache.put(profile, connector);
        } else {
            connector = masmovilConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createMasMovilConnector(ServiciosContratablesMasMovil serviciosContratablesMasMovil, GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.MASMOVIL_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.MASMOVIL_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.MASMOVIL_PWD);
            Optional<ParamGSDTO> dom = gsParamService.find(FinalParamGSEnum.MASMOVIL_DOMAIN);

            AuthenticationService authenticationService = new AuthenticationServiceImpl(url.get().getValor(), usr.get().getValor(),
                    pwd.get().getValor(), dom.get().getValor());
            MasMovilConnectorImpl connector = new MasMovilConnectorImpl(url.get().getValor(), serviciosContratablesMasMovil, authenticationService);
            return connector;
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "zapiConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public TVAPIService getZapiConnector(ServicioPTVZapiPRService servicioPTVZapiPRService, GSParamService gsParamService) {
        TVAPIService connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!tvAPIConnectorCache.containsKey(profile)) {
            connector = createZapiConnector(servicioPTVZapiPRService, gsParamService);
            tvAPIConnectorCache.put(profile, connector);
        } else {
            connector = tvAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private TVAPIService createZapiConnector(ServicioPTVZapiPRService servicioPTVZapiPRService, GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.ZAPI_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.ZAPI_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.ZAPI_PWD);
            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.ZAPI_TOKEN);

            ZapiConnector connector = new ZapiConnector(new ZapiBuilder().urlService(url.get().getValor()).version(Version.v1)
                    .zapiCredential(new DummyCredentialImpl(new Credential(usr.get().getValor(), pwd.get().getValor(), token.get().getValor())))
                    .build(), servicioPTVZapiPRService);
            return connector;
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "lleidaNetConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public SignatureAPIService getLleidaNetConnector(GSParamService gsParamService) {
        SignatureAPIService connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!signatureAPIConnectorCache.containsKey(profile)) {
            connector = createLleidaNetConnector(gsParamService);
            signatureAPIConnectorCache.put(profile, connector);
        } else {
            connector = signatureAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private SignatureAPIService createLleidaNetConnector(GSParamService gsParamService) {
        SignatureLleidaNetConnector connector = null;
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_USER);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_PASSWORD);
            connector = new SignatureLleidaNetConnector(
                    new LleidaNetBuilder().urlService(url.get().getValor()).username(usr.get().getValor()).password(pwd.get().getValor()).build());
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return connector;
    }

    @Bean(name = "finetworkConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public PhoneAPIConnector getFinetworkServiceConnector(ServiciosContratablesFinetwork serviciosContratablesFinetwork, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {
        PhoneAPIConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!finetworkAPIConnectorCache.containsKey(profile)) {
            connector = createFinetworkConnector(serviciosContratablesFinetwork, gsParamService, gestionDocumentalCCService);
            finetworkAPIConnectorCache.put(profile, connector);
        } else {
            connector = finetworkAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createFinetworkConnector(ServiciosContratablesFinetwork serviciosContratablesFinetwork, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.FINETWORK_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.FINETWORK_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.FINETWORK_PWD);
            Optional<ParamGSDTO> shopid = gsParamService.find(FinalParamGSEnum.FINETWORK_SHOPID);

            es.gossan.mq.it.thirdparties.finetwork.connector.AuthenticationService authenticationService = new es.gossan.mq.it.thirdparties.finetwork.connector.AuthenticationServiceImpl(
                    url.get().getValor(), usr.get().getValor(), pwd.get().getValor());
            return new FinetworkConnectorImpl(Integer.parseInt(shopid.get().getValor()), url.get().getValor(), serviciosContratablesFinetwork,
                    authenticationService, gestionDocumentalCCService);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "opencableConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public PhoneAPIConnector getOpencableServiceConnector(ServiciosContratablesOpencable serviciosContratablesOpencable,
            GSParamService gsParamService) {
        PhoneAPIConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!opencableAPIConnectorCache.containsKey(profile)) {
            connector = createOpencableConnector(serviciosContratablesOpencable, gsParamService);
            opencableAPIConnectorCache.put(profile, connector);
        } else {
            connector = opencableAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createOpencableConnector(ServiciosContratablesOpencable serviciosContratablesOpencable, GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.OPENCABLE_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.OPENCABLE_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.OPENCABLE_PWD);

            es.gossan.mq.it.thirdparties.opencable.connector.AuthenticationService authenticationService = new es.gossan.mq.it.thirdparties.opencable.connector.AuthenticationServiceImpl(
                    url.get().getValor(), usr.get().getValor(), pwd.get().getValor());
            return new OpencableConnectorImpl(url.get().getValor(), serviciosContratablesOpencable, authenticationService);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "paymefyConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public PaymefyConnector getPaymefyServiceConnector(GSParamService gsParamService) {
        PaymefyConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!paymefyAPIConnectorCache.containsKey(profile)) {
            connector = createPaymefyConnector(gsParamService);
            paymefyAPIConnectorCache.put(profile, connector);
        } else {
            connector = paymefyAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private PaymefyConnector createPaymefyConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PAYMEFY_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PAYMEFY_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PAYMEFY_PWD);

            es.gossan.mq.it.thirdparties.paymefy.connector.AuthenticationService authenticationService = new es.gossan.mq.it.thirdparties.paymefy.connector.AuthenticationServiceImpl(
                    url.get().getValor(), usr.get().getValor(), pwd.get().getValor());
            return new PaymefyConnector(url.get().getValor(), authenticationService);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "salesforceAuthenticationConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public SalesforceAuthenticationConnector getSalesforceServiceConnector(GSParamService gsParamService) {
        SalesforceAuthenticationConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!salesforceAPIConnectorCache.containsKey(profile)) {
            connector = createSalesforceAuthenticationConnector(gsParamService);
            salesforceAPIConnectorCache.put(profile, connector);
        } else {
            connector = salesforceAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private SalesforceAuthenticationConnector createSalesforceAuthenticationConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.SALESFORCE_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.SALESFORCE_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.SALESFORCE_PWD);
            Optional<ParamGSDTO> clientId = gsParamService.find(FinalParamGSEnum.SALESFORCE_CLIENT_ID);
            Optional<ParamGSDTO> clientSecret = gsParamService.find(FinalParamGSEnum.SALESFORCE_CLIENT_SECRET);

            return new es.gossan.mq.it.thirdparties.salesforce.connector.AuthenticationServiceImpl(url.get().getValor(), usr.get().getValor(),
                    pwd.get().getValor(), clientId.get().getValor(), clientSecret.get().getValor());
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "golixAuthenticationConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public GolixAuthenticationConnector getGolixServiceConnector(GSParamService gsParamService) {
        GolixAuthenticationConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!golixAPIConnectorCache.containsKey(profile)) {
            connector = createGolixConnector(gsParamService);
            golixAPIConnectorCache.put(profile, connector);
        } else {
            connector = golixAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private GolixAuthenticationConnector createGolixConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.GOLIX_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.GOLIX_USERNAME);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.GOLIX_PASSWD);

            return new es.gossan.mq.it.thirdparties.golix.connector.GolixAuthenticationConnectorImpl(url.get().getValor(), usr.get().getValor(),
                    pwd.get().getValor());
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "pTVConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public PhoneAPIConnector getPTVServiceConnector(//
            ServiciosContratablesPTV serviciosContratablesPTV, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        PhoneAPIConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!pTVAPIConnectorCache.containsKey(profile)) {
            connector = createPTVConnector(serviciosContratablesPTV, gsParamService, gestionDocumentalCCService);
            pTVAPIConnectorCache.put(profile, connector);
        } else {
            connector = pTVAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createPTVConnector(//
            ServiciosContratablesPTV serviciosContratablesPTV, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PTV_URL);
            Optional<ParamGSDTO> httpUsr = gsParamService.find(FinalParamGSEnum.PTV_HTTP_USR);
            Optional<ParamGSDTO> httpPwd = gsParamService.find(FinalParamGSEnum.PTV_HTTP_PWD);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PTV_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_PWD);
            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_TOKEN);

            PTVAuthenticationService pTVAuthenticationService = new PTVAuthenticationServiceImpl(//
                    url.get().getValor(), //
                    httpUsr.get().getValor(), //
                    httpPwd.get().getValor(), //
                    usr.get().getValor(), //
                    pwd.get().getValor(), //
                    token.get().getValor());

            return new PTVConnectorImpl(url.get().getValor(), httpUsr.get().getValor(), httpPwd.get().getValor(), serviciosContratablesPTV,
                    pTVAuthenticationService, gestionDocumentalCCService);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "pTVFijoConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public PhoneAPIConnector getPTVFijoServiceConnector(//
            ServiciosContratablesPTVFijo serviciosContratables, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        PhoneAPIConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!pTVFijoAPIConnectorCache.containsKey(profile)) {
            connector = createPTVFijoConnector(serviciosContratables, gsParamService, gestionDocumentalCCService);
            pTVFijoAPIConnectorCache.put(profile, connector);
        } else {
            connector = pTVFijoAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createPTVFijoConnector(//
            ServiciosContratablesPTVFijo serviciosContratables, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PTV_FIJO_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PTV_FIJO_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_FIJO_PWD);
            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_FIJO_TOKEN);

            PTVFijoAuthenticationService pTVFijoAuthenticationService = new PTVFijoAuthenticationServiceImpl(//
                    url.get().getValor(), //
                    usr.get().getValor(), //
                    pwd.get().getValor(), //
                    token.get().getValor());

            return new PTVFijoConnectorImpl(url.get().getValor(), serviciosContratables, pTVFijoAuthenticationService, gestionDocumentalCCService);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "pTVFtthConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public FtthAPIConnector getPTVFtthServiceConnector(//
            ServiciosContratablesPTVFtth serviciosContratables, //
            GSParamService gsParamService) {

        FtthAPIConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!pTVFtthAPIConnectorCache.containsKey(profile)) {
            connector = createPTVFtthConnector(serviciosContratables, gsParamService);
            pTVFtthAPIConnectorCache.put(profile, connector);
        } else {
            connector = pTVFtthAPIConnectorCache.get(profile);
        }

        return connector;
    }

    private FtthAPIConnector createPTVFtthConnector(//
            ServiciosContratablesPTVFtth serviciosContratables, //
            GSParamService gsParamService) {

        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PTV_FTTH_URL);
            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PTV_FTTH_USR);
            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_FTTH_PWD);
            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_FTTH_TOKEN);

            PTVFtthAuthenticationService pTVFtthAuthenticationService = new PTVFtthAuthenticationServiceImpl(//
                    url.get().getValor(), //
                    usr.get().getValor(), //
                    pwd.get().getValor(), //
                    token.get().getValor());

            return new PTVFtthConnectorImpl(url.get().getValor(), serviciosContratables, pTVFtthAuthenticationService);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }
}
