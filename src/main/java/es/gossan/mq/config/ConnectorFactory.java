package es.gossan.mq.config;

import java.util.EnumMap;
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
import es.gossan.mq.core.CachePool;
import es.gossan.mq.core.CallbackDead;
import es.gossan.mq.core.Context;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.pr.FelixPRService;
import es.gossan.mq.it.data.pr.ServicioPTVZapiPRService;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.felix.connector.FelixConnection;
import es.gossan.mq.it.thirdparties.felix.connector.FelixConnectionImp;
import es.gossan.mq.it.thirdparties.felix.connector.FelixConnectorImpl;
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
import es.gossan.mq.it.thirdparties.masmovil.external.client.connector.MasmovilExternalClientAuthenticationConnector;
import es.gossan.mq.it.thirdparties.opencable.actions.ServiciosContratablesOpencable;
import es.gossan.mq.it.thirdparties.opencable.connector.OpencableConnectorImpl;
import es.gossan.mq.it.thirdparties.paymefy.connector.PaymefyConnector;
import es.gossan.mq.it.thirdparties.paymefy.connector.PaymefyConnectorImpl;
import es.gossan.mq.it.thirdparties.paymefy.connector.PaymefyLegazyConnectorImpl;
import es.gossan.mq.it.thirdparties.ptv.fijo.actions.ServiciosContratablesPTVFijo;
import es.gossan.mq.it.thirdparties.ptv.fijo.connector.PTVFijoAuthenticationService;
import es.gossan.mq.it.thirdparties.ptv.fijo.connector.PTVFijoAuthenticationServiceImpl;
import es.gossan.mq.it.thirdparties.ptv.fijo.connector.PTVFijoConnectorImpl;
import es.gossan.mq.it.thirdparties.ptv.ftth.actions.ServiciosContratablesPTVFtth;
import es.gossan.mq.it.thirdparties.ptv.ftth.connector.PTVFtthAuthenticationService;
import es.gossan.mq.it.thirdparties.ptv.ftth.connector.PTVFtthAuthenticationServiceImpl;
import es.gossan.mq.it.thirdparties.ptv.ftth.connector.PTVFtthConnectorImpl;
import es.gossan.mq.it.thirdparties.ptv.movil.actions.ServiciosContratablesPTV;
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

    private static final String FALTA_PARAMETRO = "Falta parámetro ";

    private static final int MAX_TIME_ALIVE = 1000 * 60 * 30; // 30 minutos

    private static final String BEAN_FELIX_CONNECTOR_NAME = "felixConnector";
    private static final String BEAN_MASMOVIL_CONNECTOR_NAME = "masmovilConnector";
    private static final String BEAN_MASMOVIL_EXTERNAL_CLIENT_AUTHENTICATION_CONNECTOR_NAME = "masmovilExternalClientAuthenticationConnector";
    private static final String BEAN_ZAPI_CONNECTOR_NAME = "zapiConnector";

    private static final Logger LOGGER = LogManager.getLogger(ConnectorFactory.class);

    private Map<ConnectionProfile, SignatureAPIService> lleidaNetConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, PhoneAPIConnector> finetworkConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, PhoneAPIConnector> opencableConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, PaymefyConnector> paymefyConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, SalesforceAuthenticationConnector> salesforceAuthenticationConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, GolixAuthenticationConnector> golixAuthenticationConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, PhoneAPIConnector> pTVFijoConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, FtthAPIConnector> pTVFtthConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, FtthAPIConnector> golixConnectorCache = new EnumMap<>(ConnectionProfile.class);
    private Map<ConnectionProfile, PhoneAPIConnector> pTVRestMovilConnectorCache = new EnumMap<>(ConnectionProfile.class);

    @Bean(name = BEAN_MASMOVIL_CONNECTOR_NAME)
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public PhoneAPIConnector getMasMovilServiceConnector(ServiciosContratablesMasMovil serviciosContratablesMasMovil, GSParamService gsParamService) {
        ConnectionProfile profile = Context.app.getProfile();

        PhoneAPIConnector connector = (PhoneAPIConnector) CachePool.service.getResource(this.getClass().getName(),
                BEAN_MASMOVIL_CONNECTOR_NAME + profile.name());

        if (connector == null) {
            connector = createMasMovilConnector(serviciosContratablesMasMovil, gsParamService);

            if (connector != null)
                CachePool.service.addResource(this.getClass().getName(), BEAN_MASMOVIL_CONNECTOR_NAME + profile.name(), connector, MAX_TIME_ALIVE);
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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.MASMOVIL_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_PWD);

            Optional<ParamGSDTO> dom = gsParamService.find(FinalParamGSEnum.MASMOVIL_DOMAIN);
            if (!dom.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_DOMAIN);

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
        ConnectionProfile profile = Context.app.getProfile();

        TVAPIService connector = (TVAPIService) CachePool.service.getResource(this.getClass().getName(), BEAN_ZAPI_CONNECTOR_NAME + profile.name());

        if (connector == null) {
            connector = createZapiConnector(servicioPTVZapiPRService, gsParamService);

            if (connector != null)
                CachePool.service.addResource(this.getClass().getName(), BEAN_ZAPI_CONNECTOR_NAME + profile.name(), connector, MAX_TIME_ALIVE);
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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.ZAPI_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.ZAPI_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.ZAPI_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.ZAPI_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.ZAPI_TOKEN);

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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.LLEIDA_NET_USER);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.LLEIDA_NET_PASSWORD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.LLEIDA_NET_PASSWORD);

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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.FINETWORK_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.FINETWORK_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.FINETWORK_PWD);

            Optional<ParamGSDTO> shopid = gsParamService.find(FinalParamGSEnum.FINETWORK_SHOPID);
            if (!shopid.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.FINETWORK_SHOPID);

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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.OPENCABLE_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.OPENCABLE_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.OPENCABLE_PWD);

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

            if (connector != null) {
                paymefyConnectorCache.put(profile, connector);
            }
        } else {
            connector = paymefyConnectorCache.get(profile);
        }

        return connector;
    }

    /**
     * @deprecated Cuando Parlem deje de usar la versión legacy de Paymefy se puede eliminar
     */
    @Deprecated
    private PaymefyConnector createPaymefyConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PAYMEFY_V1_URL);
            if (url.isPresent()) {
                return createPaymefyV1Connector(gsParamService);
            } else {
                return createPaymefyLegazyConnector(gsParamService);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    /**
     * @deprecated Cuando Parlem deje de usar la versión legacy se tendrá que renombrar como createPaymefyConnector
     */
    @Deprecated
    private PaymefyConnector createPaymefyV1Connector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PAYMEFY_V1_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> apiKey = gsParamService.find(FinalParamGSEnum.PAYMEFY_V1_API_KEY);
            if (!apiKey.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PAYMEFY_V1_API_KEY);

            return new PaymefyConnectorImpl(url.get().getValor(), apiKey.get().getValor());
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    /**
     * @deprecated Cuando Parlem deje de usar la versión legacy de Paymefy se puede eliminar
     */
    @Deprecated
    private PaymefyConnector createPaymefyLegazyConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.PAYMEFY_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.PAYMEFY_USR);
            if (!usr.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PAYMEFY_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PAYMEFY_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PAYMEFY_PWD);

            Optional<ParamGSDTO> paramCustomerId = gsParamService.find(FinalParamGSEnum.PAYMEFY_CUSTOMER_ID);
            if (!paramCustomerId.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PAYMEFY_CUSTOMER_ID);

            es.gossan.mq.it.thirdparties.paymefy.connector.AuthenticationService authenticationService = new es.gossan.mq.it.thirdparties.paymefy.connector.AuthenticationServiceImpl(
                    url.get().getValor(), usr.get().getValor(), pwd.get().getValor());

            return new PaymefyLegazyConnectorImpl(url.get().getValor(), Long.parseLong(paramCustomerId.get().getValor()), authenticationService);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = "salesforceAuthenticationConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public SalesforceAuthenticationConnector getSalesforceAuthenticationServiceConnector(GSParamService gsParamService) {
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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.SALESFORCE_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.SALESFORCE_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.SALESFORCE_PWD);

            Optional<ParamGSDTO> clientId = gsParamService.find(FinalParamGSEnum.SALESFORCE_CLIENT_ID);
            if (!clientId.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.SALESFORCE_CLIENT_ID);

            Optional<ParamGSDTO> clientSecret = gsParamService.find(FinalParamGSEnum.SALESFORCE_CLIENT_SECRET);
            if (!clientSecret.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.SALESFORCE_CLIENT_SECRET);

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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.GOLIX_USERNAME);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.GOLIX_PASSWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.GOLIX_PASSWD);

            Optional<ParamGSDTO> perfil = gsParamService.find(FinalParamGSEnum.GOLIX_PERFIL);
            if (!perfil.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.GOLIX_PERFIL);

            return new es.gossan.mq.it.thirdparties.golix.connector.GolixAuthenticationConnectorImpl(url.get().getValor(), usr.get().getValor(),
                    pwd.get().getValor(), perfil.get().getValor());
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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_FIJO_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_FIJO_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_FIJO_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_FIJO_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_FIJO_TOKEN);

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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_FTTH_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_FTTH_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_FTTH_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_FTTH_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_FTTH_TOKEN);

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
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_REST_MOVIL_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_REST_MOVIL_PWD);

            Optional<ParamGSDTO> token = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_TOKEN);
            if (!token.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_REST_MOVIL_TOKEN);

            Optional<ParamGSDTO> contratoProvisional = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_CONTRATO_PROVISIONAL);
            if (!contratoProvisional.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_REST_MOVIL_CONTRATO_PROVISIONAL);

            Optional<ParamGSDTO> contratoOficial = gsParamService.find(FinalParamGSEnum.PTV_REST_MOVIL_CONTRATO_OFICIAL);
            if (!contratoOficial.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.PTV_REST_MOVIL_CONTRATO_OFICIAL);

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

    @Bean(name = BEAN_FELIX_CONNECTOR_NAME)
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public FtthAPIConnector getFelixxServiceConnector(//
            GSParamService gsParamService, //
            FelixPRService felixPRService) {

        ConnectionProfile profile = Context.app.getProfile();

        FtthAPIConnector connector = (FtthAPIConnector) CachePool.service.getResource(this.getClass().getName(),
                BEAN_FELIX_CONNECTOR_NAME + profile.name());

        if (connector == null) {
            connector = createFelixConnector(gsParamService, felixPRService);

            if (connector != null)
                CachePool.service.addResource(this.getClass().getName(), BEAN_FELIX_CONNECTOR_NAME + profile.name(), connector, MAX_TIME_ALIVE);
        }

        return connector;
    }

    private FtthAPIConnector createFelixConnector(GSParamService gsParamService, FelixPRService felixPRService) {
        try {
            Optional<ParamGSDTO> paramUrl = gsParamService.find(FinalParamGSEnum.ALEA_FELIX_URL);
            if (!paramUrl.isPresent() || StringUtils.isBlank(paramUrl.get().getValor()))
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.ALEA_FELIX_URL);

            Optional<ParamGSDTO> paramToken = gsParamService.find(FinalParamGSEnum.ALEA_FELIX_TOKEN);
            if (!paramToken.isPresent() || StringUtils.isBlank(paramToken.get().getValor()))
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.ALEA_FELIX_TOKEN);

            Optional<ParamGSDTO> paramShare = gsParamService.find(FinalParamGSEnum.ALEA_FELIX_SHARE);

            Optional<ParamGSDTO> paramPerfil = gsParamService.find(FinalParamGSEnum.ALEA_FELIX_PERFIL);

            FelixConnection felixConnection = new FelixConnectionImp(felixPRService, //
                    paramUrl.get().getValor(), //
                    paramToken.get().getValor(), //
                    paramShare.isPresent() && !StringUtils.isBlank(paramShare.get().getValor()) ? 1 : 0, //
                    (paramPerfil.isPresent() && !StringUtils.isBlank(paramPerfil.get().getValor())) ? StringUtils.trim(paramPerfil.get().getValor())
                            : "");

            return new FelixConnectorImpl(felixConnection);
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }

    @Bean(name = BEAN_MASMOVIL_EXTERNAL_CLIENT_AUTHENTICATION_CONNECTOR_NAME)
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    @Autowired
    public MasmovilExternalClientAuthenticationConnector getMasmovilExternalClientAuthenticationServiceConnector(GSParamService gsParamService) {
        ConnectionProfile profile = Context.app.getProfile();

        MasmovilExternalClientAuthenticationConnector connector = (MasmovilExternalClientAuthenticationConnector) CachePool.service
                .getResource(this.getClass().getName(), BEAN_MASMOVIL_EXTERNAL_CLIENT_AUTHENTICATION_CONNECTOR_NAME + profile.name());

        if (connector == null) {
            connector = createMasmovilExternalClientAuthenticationConnector(gsParamService);

            if (connector != null)
                CachePool.service.addResource(this.getClass().getName(), BEAN_MASMOVIL_EXTERNAL_CLIENT_AUTHENTICATION_CONNECTOR_NAME + profile.name(),
                        connector, MAX_TIME_ALIVE, new CallbackDead() {
                            @Override
                            public Void call() {
                                try {
                                    MasmovilExternalClientAuthenticationConnector connector = (MasmovilExternalClientAuthenticationConnector) value;
                                    if (connector != null)
                                        connector.logout();
                                } catch (Exception e) {
                                    LOGGER.error(e);
                                }
                                return null;
                            }
                        });
        }

        return connector;
    }

    private MasmovilExternalClientAuthenticationConnector createMasmovilExternalClientAuthenticationConnector(GSParamService gsParamService) {
        try {
            Optional<ParamGSDTO> url = gsParamService.find(FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_URL);
            if (!url.isPresent())
                return null;

            Optional<ParamGSDTO> usr = gsParamService.find(FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_USR);
            if (!usr.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_USR);

            Optional<ParamGSDTO> pwd = gsParamService.find(FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_PWD);
            if (!pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_PWD);

            Optional<ParamGSDTO> brandId = gsParamService.find(FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_BRAND_ID);
            if (!brandId.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_BRAND_ID);

            Optional<ParamGSDTO> certificatePkcs12Pathname = gsParamService
                    .find(FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_CERTIFICATE_PKCS12_PATHNAME);
            if (!certificatePkcs12Pathname.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_CERTIFICATE_PKCS12_PATHNAME);

            Optional<ParamGSDTO> certificatePkcs12Pwd = gsParamService.find(FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_CERTIFICATE_PKCS12_PWD);
            if (!certificatePkcs12Pwd.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_CERTIFICATE_PKCS12_PWD);

            Optional<ParamGSDTO> certificateCaPathname = gsParamService.find(FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_CERTIFICATE_CA_PATHNAME);
            if (!certificateCaPathname.isPresent())
                throw new DataErrorException(FALTA_PARAMETRO + FinalParamGSEnum.MASMOVIL_EXTERNAL_CLIENT_CERTIFICATE_CA_PATHNAME);

            es.gossan.it.masmovil.externalclient.client.Configuration.setDefaultHttpClient(
                    es.gossan.it.masmovil.externalclient.client.Configuration.buildHttpsClient(certificatePkcs12Pathname.get().getValor(),
                            certificatePkcs12Pwd.get().getValor(), certificateCaPathname.get().getValor()));

            return new es.gossan.mq.it.thirdparties.masmovil.external.client.connector.AuthenticationServiceImpl(url.get().getValor(),
                    usr.get().getValor(), pwd.get().getValor(), brandId.get().getValor());
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
        return null;
    }
}
