package es.gossan.mq.config;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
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
import es.gossan.mq.core.Context;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.pr.ServicioPTVZapiPRService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.finetwork.actions.ServiciosContratablesFinetwork;
import es.gossan.mq.it.thirdparties.finetwork.connector.FinetworkConnectorImpl;
import es.gossan.mq.it.thirdparties.golix.actions.ServiciosContratablesGolix;
import es.gossan.mq.it.thirdparties.golix.connector.GolixAuthenticationConnector;
import es.gossan.mq.it.thirdparties.golix.connector.GolixConnectorImpl;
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
import es.gossan.mq.it.thirdparties.ptv.rest.movil.connector.PTVRestMovilAuthenticationService;
import es.gossan.mq.it.thirdparties.ptv.rest.movil.connector.PTVRestMovilAuthenticationServiceImpl;
import es.gossan.mq.it.thirdparties.ptv.rest.movil.connector.PTVRestMovilConnectorImpl;
import es.gossan.mq.it.thirdparties.ptv.zapi.connector.ZapiConnector;
import es.gossan.mq.it.thirdparties.salesforce.connector.SalesforceAuthenticationConnector;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;
import es.gossan.mq.it.thirdparties.service.SignatureAPIService;
import es.gossan.mq.it.thirdparties.service.TVAPIService;

@Configuration
public class ConnectorFactory {

    private static Logger LOGGER = LogManager.getLogger(ConnectorFactory.class);

    private Map<ConnectionProfile, PhoneAPIConnector> masmovilConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, TVAPIService> zapiConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, SignatureAPIService> lleidaNetConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> finetworkConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> opencableConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PaymefyConnector> paymefyConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, SalesforceAuthenticationConnector> salesforceAuthenticationConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, GolixAuthenticationConnector> golixAuthenticationConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> pTVConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> pTVFijoConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, FtthAPIConnector> pTVFtthConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, FtthAPIConnector> golixConnectorCache = new HashMap<>();
    private Map<ConnectionProfile, PhoneAPIConnector> pTVRestMovilConnectorCache = new HashMap<>();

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
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.MASMOVIL_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.MASMOVIL_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.MASMOVIL_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.MASMOVIL_PWD);

            Optional<ParamGSDTO> dom = gsParamService.find(FinalParamGSEnum.MASMOVIL_DOMAIN);
            if (!dom.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.MASMOVIL_DOMAIN);

            AuthenticationService authenticationService = new AuthenticationServiceImpl(url.get().getValor(), usr.get().getValor(),
                    pwd.get().getValor(), dom.get().getValor());

            return new MasMovilConnectorImpl(url.get().getValor(), serviciosContratablesMasMovil, authenticationService);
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
        if (!zapiConnectorCache.containsKey(profile)) {
            connector = createZapiConnector(servicioPTVZapiPRService, gsParamService);
            zapiConnectorCache.put(profile, connector);
        } else {
            connector = zapiConnectorCache.get(profile);
        }

        return connector;
    }

    private TVAPIService createZapiConnector(ServicioPTVZapiPRService servicioPTVZapiPRService, GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.ZAPI_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.ZAPI_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.ZAPI_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.ZAPI_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.ZAPI_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.ZAPI_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.ZAPI_TOKEN);

            return new ZapiConnector(new ZapiBuilder().urlService(url.get().getValor()).version(Version.v1)
                    .zapiCredential(new DummyCredentialImpl(new Credential(usr.get().getValor(), pwd.get().getValor(), token.get().getValor())))
                    .build(), servicioPTVZapiPRService);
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
        if (!lleidaNetConnectorCache.containsKey(profile)) {
            connector = createLleidaNetConnector(gsParamService);
            lleidaNetConnectorCache.put(profile, connector);
        } else {
            connector = lleidaNetConnectorCache.get(profile);
        }

        return connector;
    }

    private SignatureAPIService createLleidaNetConnector(GSParamService gsParamService) {
        SignatureLleidaNetConnector connector = null;
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_USER);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.LLEIDA_NET_USER);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_PASSWORD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.LLEIDA_NET_PASSWORD);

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
        if (!finetworkConnectorCache.containsKey(profile)) {
            connector = createFinetworkConnector(serviciosContratablesFinetwork, gsParamService, gestionDocumentalCCService);
            finetworkConnectorCache.put(profile, connector);
        } else {
            connector = finetworkConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createFinetworkConnector(ServiciosContratablesFinetwork serviciosContratablesFinetwork, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.FINETWORK_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.FINETWORK_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.FINETWORK_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.FINETWORK_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.FINETWORK_PWD);

            Optional<ParamGSDTO> shopid = gsParamService.find(FinalParamGSEnum.FINETWORK_SHOPID);
            if (!shopid.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.FINETWORK_SHOPID);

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
        if (!opencableConnectorCache.containsKey(profile)) {
            connector = createOpencableConnector(serviciosContratablesOpencable, gsParamService);
            opencableConnectorCache.put(profile, connector);
        } else {
            connector = opencableConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createOpencableConnector(ServiciosContratablesOpencable serviciosContratablesOpencable, GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.OPENCABLE_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.OPENCABLE_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.OPENCABLE_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.OPENCABLE_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.OPENCABLE_PWD);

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
        if (!paymefyConnectorCache.containsKey(profile)) {
            connector = createPaymefyConnector(gsParamService);
            paymefyConnectorCache.put(profile, connector);
        } else {
            connector = paymefyConnectorCache.get(profile);
        }

        return connector;
    }

    private PaymefyConnector createPaymefyConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PAYMEFY_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PAYMEFY_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PAYMEFY_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PAYMEFY_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PAYMEFY_PWD);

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
        if (!salesforceAuthenticationConnectorCache.containsKey(profile)) {
            connector = createSalesforceAuthenticationConnector(gsParamService);
            salesforceAuthenticationConnectorCache.put(profile, connector);
        } else {
            connector = salesforceAuthenticationConnectorCache.get(profile);
        }

        return connector;
    }

    private SalesforceAuthenticationConnector createSalesforceAuthenticationConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.SALESFORCE_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.SALESFORCE_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.SALESFORCE_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.SALESFORCE_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.SALESFORCE_PWD);

            Optional<ParamGSDTO> clientId = gsParamService.find(FinalParamGSEnum.SALESFORCE_CLIENT_ID);
            if (!clientId.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.SALESFORCE_CLIENT_ID);

            Optional<ParamGSDTO> clientSecret = gsParamService.find(FinalParamGSEnum.SALESFORCE_CLIENT_SECRET);
            if (!clientSecret.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.SALESFORCE_CLIENT_SECRET);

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
    public GolixAuthenticationConnector getGolixAuthenticationServiceConnector(GSParamService gsParamService) {
        GolixAuthenticationConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!golixAuthenticationConnectorCache.containsKey(profile)) {
            connector = createGolixAuthenticationConnector(gsParamService);
            golixAuthenticationConnectorCache.put(profile, connector);
        } else {
            connector = golixAuthenticationConnectorCache.get(profile);
        }

        return connector;
    }

    private GolixAuthenticationConnector createGolixAuthenticationConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.GOLIX_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.GOLIX_USERNAME);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.GOLIX_USERNAME);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.GOLIX_PASSWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.GOLIX_PASSWD);

            Optional<ParamGSDTO> perfil = gsParamService.find(FinalParamGSEnum.GOLIX_PERFIL);
            if (!perfil.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.GOLIX_PERFIL);

            return new es.gossan.mq.it.thirdparties.golix.connector.GolixAuthenticationConnectorImpl(url.get().getValor(), usr.get().getValor(),
                    pwd.get().getValor(), perfil.get().getValor());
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
        if (!pTVConnectorCache.containsKey(profile)) {
            connector = createPTVConnector(serviciosContratablesPTV, gsParamService, gestionDocumentalCCService);
            pTVConnectorCache.put(profile, connector);
        } else {
            connector = pTVConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createPTVConnector(//
            ServiciosContratablesPTV serviciosContratablesPTV, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PTV_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> httpUsr = gsParamService.find(FinalParamGSEnum.PTV_HTTP_USR);
            if (!httpUsr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_HTTP_USR);

            Optional<ParamGSDTO> httpPwd = gsParamService.find(FinalParamGSEnum.PTV_HTTP_PWD);
            if (!httpPwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_HTTP_PWD);

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PTV_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_TOKEN);

            Optional<ParamGSDTO> contrato = gsParamService.find(FinalParamGSEnum.PTV_CONTRATO);

            PTVAuthenticationService pTVAuthenticationService = new PTVAuthenticationServiceImpl(//
                    url.get().getValor(), //
                    httpUsr.get().getValor(), //
                    httpPwd.get().getValor(), //
                    usr.get().getValor(), //
                    pwd.get().getValor(), //
                    token.get().getValor(), //
                    contrato.isPresent() ? contrato.get().getValor() : StringUtils.EMPTY);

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
        if (!pTVFijoConnectorCache.containsKey(profile)) {
            connector = createPTVFijoConnector(serviciosContratables, gsParamService, gestionDocumentalCCService);
            pTVFijoConnectorCache.put(profile, connector);
        } else {
            connector = pTVFijoConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createPTVFijoConnector(//
            ServiciosContratablesPTVFijo serviciosContratables, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PTV_FIJO_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PTV_FIJO_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_FIJO_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_FIJO_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_FIJO_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_FIJO_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_FIJO_TOKEN);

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
        if (!pTVFtthConnectorCache.containsKey(profile)) {
            connector = createPTVFtthConnector(serviciosContratables, gsParamService);
            pTVFtthConnectorCache.put(profile, connector);
        } else {
            connector = pTVFtthConnectorCache.get(profile);
        }

        return connector;
    }

    private FtthAPIConnector createPTVFtthConnector(//
            ServiciosContratablesPTVFtth serviciosContratables, //
            GSParamService gsParamService) {

        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PTV_FTTH_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PTV_FTTH_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_FTTH_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_FTTH_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_FTTH_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_FTTH_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_FTTH_TOKEN);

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

    @Bean(name = "golixConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public FtthAPIConnector getGolixServiceConnector(//
            ServiciosContratablesGolix serviciosContratables, //
            GSParamService gsParamService) {

        FtthAPIConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!golixConnectorCache.containsKey(profile)) {
            connector = createGolixConnector(serviciosContratables, gsParamService);
            golixConnectorCache.put(profile, connector);
        } else {
            connector = golixConnectorCache.get(profile);
        }

        return connector;
    }

    private FtthAPIConnector createGolixConnector(//
            ServiciosContratablesGolix serviciosContratables, //
            GSParamService gsParamService) {

        try {
            GolixAuthenticationConnector golixAuthenticationConnector = getGolixAuthenticationServiceConnector(gsParamService);

            if (golixAuthenticationConnector == null)
                return null;

            return new GolixConnectorImpl(golixAuthenticationConnector.getUrl(), serviciosContratables, golixAuthenticationConnector);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "pTVRestMovilConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public PhoneAPIConnector getPTVRestMovilServiceConnector(//
            ServiciosContratablesPTV serviciosContratablesPTV, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        PhoneAPIConnector connector = null;

        ConnectionProfile profile = Context.app.getProfile();
        if (!pTVRestMovilConnectorCache.containsKey(profile)) {
            connector = createPTVRestMovilConnector(serviciosContratablesPTV, gsParamService, gestionDocumentalCCService);
            pTVRestMovilConnectorCache.put(profile, connector);
        } else {
            connector = pTVRestMovilConnectorCache.get(profile);
        }

        return connector;
    }

    private PhoneAPIConnector createPTVRestMovilConnector(//
            ServiciosContratablesPTV serviciosContratablesPTV, //
            GSParamService gsParamService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_USR);
            if (!usr.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_REST_MOVIL_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_REST_MOVIL_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_REST_MOVIL_TOKEN);

            Optional<ParamGSDTO> contratoProvisional = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_CONTRATO_PROVISIONAL);
            if (!contratoProvisional.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_REST_MOVIL_CONTRATO_PROVISIONAL);

            Optional<ParamGSDTO> contratoOficial = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_CONTRATO_OFICIAL);
            if (!contratoOficial.isPresent())
                throw new DataErrorException("Falta parámetro " + FinalParamGSEnum.PTV_REST_MOVIL_CONTRATO_OFICIAL);

            PTVRestMovilAuthenticationService pTVRestMovilAuthenticationService = new PTVRestMovilAuthenticationServiceImpl(//
                    url.get().getValor(), //
                    usr.get().getValor(), //
                    pwd.get().getValor(), //
                    token.get().getValor(), //
                    contratoProvisional.get().getValor(), //
                    contratoOficial.get().getValor());

            return new PTVRestMovilConnectorImpl(url.get().getValor(), serviciosContratablesPTV, pTVRestMovilAuthenticationService,
                    gestionDocumentalCCService);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }
}
