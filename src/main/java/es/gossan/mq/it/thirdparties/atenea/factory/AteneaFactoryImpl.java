package es.gossan.mq.it.thirdparties.atenea.factory;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.it.atenea.AteneaServiceFactory;
import es.gossan.it.atenea.AteneaServiceFactoryImpl;
import es.gossan.it.atenea.model.security.AutenticationData;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.atenea.connector.AteneaConnector;
import es.gossan.mq.it.thirdparties.atenea.connector.AteneaConnectorImpl;

@Component("ateneaFactory")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)

public class AteneaFactoryImpl implements AteneaFactory {

    private static final Logger LOGGER = Logger.getLogger(AteneaFactoryImpl.class);

    @Autowired
    private GSParamService paramService;

    public AteneaConnector getConnector(Optional<Long> domain) throws DataErrorException {

        AteneaServiceFactory ateneaServiceFactory = getAteneaService(domain);
        if (ateneaServiceFactory != null)
            return new AteneaConnectorImpl(ateneaServiceFactory.createDismissLineService(), ateneaServiceFactory.createCustomerService());

        return null;
    }

    private AteneaServiceFactory getAteneaService(Optional<Long> domain) throws DataErrorException {
        AteneaServiceFactory service = null;

        if (domain.isPresent()) {
            service = createAteneaService(domain.get().toString());
        }

        if (service == null) {
            service = createAteneaService("");
        }
        return service;
    }

    private AteneaServiceFactory createAteneaService(String suffix) throws DataErrorException {
        Optional<ParamGSDTO> urlService = paramService.find(FinalParamGSEnum.ATENEA_SRV_URL.getKey() + suffix);
        if (urlService.isPresent() && !StringUtils.isBlank(urlService.get().getValor())) {

            AutenticationData authData = new AutenticationData();
            authData.setUrl(paramService.find(FinalParamGSEnum.ATENEA_AUTH_URL.getKey() + suffix).get().getValor());
            authData.setUsername(paramService.find(FinalParamGSEnum.ATENEA_AUTH_USR.getKey() + suffix).get().getValor());
            authData.setPassword(paramService.find(FinalParamGSEnum.ATENEA_AUTH_PWD.getKey() + suffix).get().getValor());
            authData.setClientId(paramService.find(FinalParamGSEnum.ATENEA_AUTH_CLI.getKey() + suffix).get().getValor());
            authData.setClientSecret(paramService.find(FinalParamGSEnum.ATENEA_AUTH_CLI_SECRET.getKey() + suffix).get().getValor());
            authData.setScope(paramService.find(FinalParamGSEnum.ATENEA_AUTH_SCOPE.getKey() + suffix).get().getValor());

            return new AteneaServiceFactoryImpl(urlService.get().getValor(), authData, Optional.of(new es.gossan.it.connection.ConnectionLogger() {

                private final String profile = authData.getUsername();

                @Override
                public void log(String message) {
                    LOGGER.info(String.format("[%s]: %s", profile, message));
                }
            }), Optional.empty());
        }
        return null;
    }
}
