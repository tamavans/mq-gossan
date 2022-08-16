package es.gossan.mq.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

import javax.net.ssl.SSLContext;
import javax.sql.DataSource;

import org.apache.commons.io.IOUtils;
import org.apache.http.config.Registry;
import org.apache.http.config.RegistryBuilder;
import org.apache.http.conn.socket.ConnectionSocketFactory;
import org.apache.http.conn.socket.PlainConnectionSocketFactory;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.ssl.SSLContexts;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportResource;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpStatus.Series;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.mq.config.db.GossanProxyTransactionManager;
import es.gossan.mq.core.Context;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.connector.TokenBeGossanConnector;
import es.gossan.mq.it.connector.TokenGosServiceConnector;

@Configuration
@ImportResource(value = "config/mq-db-config.xml", reader = GossanXmlBeanDefinitionReader.class)
public class MQFileCConfig {

    @Autowired
    private Map<String, DataSource> datasourcesMap;

    @Autowired
    private Map<String, TokenBeGossanConnector> tokenBeGossanMap;

    @Autowired
    private Map<String, TokenGosServiceConnector> tokenGosServiceMap;

    public MQFileCConfig() {
    }

    @Bean(name = "jdbcTemplate")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    public JdbcTemplate getDataSource() {
        ConnectionProfile profile = Context.app.getProfile();
        switch (profile) {
            case DEFAULT:
            case PERFIL_UNO:
            case PERFIL_DOS:
            case PERFIL_TRES:
            case PERFIL_CUATRO:
            case PERFIL_CINCO:
            case PERFIL_SEIS:
            case PERFIL_SIETE:
            case PERFIL_OCHO:
            case PERFIL_NUEVE:
            case PERFIL_DIEZ:
            case PERFIL_ONCE:
            case PERFIL_DOCE:
            case PERFIL_TRECE:
            case PERFIL_CATORCE:
            case PERFIL_QUINCE:
                return new JdbcTemplate(datasourcesMap.get(Constantes.ContextObjectName.DATA_SOURCES + String.valueOf(profile.id())));
            default:
                return null;
        }
    }

    @Bean("transactionManager")
    public PlatformTransactionManager createTXManger() {
        return new GossanProxyTransactionManager(datasourcesMap);
    }

    @Bean(name = "tokenBeGossanService")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    public TokenBeGossanConnector getTokenManagerBeGossan() {
        ConnectionProfile profile = Context.app.getProfile();
        switch (profile) {
            case DEFAULT:
            case PERFIL_UNO:
            case PERFIL_DOS:
            case PERFIL_TRES:
            case PERFIL_CUATRO:
            case PERFIL_CINCO:
            case PERFIL_SEIS:
            case PERFIL_SIETE:
            case PERFIL_OCHO:
            case PERFIL_NUEVE:
            case PERFIL_DIEZ:
            case PERFIL_ONCE:
            case PERFIL_DOCE:
            case PERFIL_TRECE:
            case PERFIL_CATORCE:
            case PERFIL_QUINCE:
                return tokenBeGossanMap.get(Constantes.ContextObjectName.MQ_TOKEN_MANAGER_BE_GOSSAN + String.valueOf(profile.id()));
            default:
                return null;
        }
    }

    @Bean(name = "tokenGosServiceConnector")
    @Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
    public TokenGosServiceConnector getTokenGosServiceConnector() {
        ConnectionProfile profile = Context.app.getProfile();
        switch (profile) {
            case DEFAULT:
            case PERFIL_UNO:
            case PERFIL_DOS:
            case PERFIL_TRES:
            case PERFIL_CUATRO:
            case PERFIL_CINCO:
            case PERFIL_SEIS:
            case PERFIL_SIETE:
            case PERFIL_OCHO:
            case PERFIL_NUEVE:
            case PERFIL_DIEZ:
            case PERFIL_ONCE:
            case PERFIL_DOCE:
            case PERFIL_TRECE:
            case PERFIL_CATORCE:
            case PERFIL_QUINCE:
                return tokenGosServiceMap.get(Constantes.ContextObjectName.MQ_TOKEN_MANAGER_GOS_SERVICE + String.valueOf(profile.id()));
            default:
                return null;
        }
    }

    @Bean
    public RestTemplate restTemplate() {

        // accept all....
        SSLContext sslContext = null;
        try {
            sslContext = SSLContexts.custom().loadTrustMaterial(null, (cert, authType) -> true).build();
        } catch (Exception e) {
            e.printStackTrace();
        }
        SSLConnectionSocketFactory sslsf = new SSLConnectionSocketFactory(sslContext, NoopHostnameVerifier.INSTANCE);

        Registry<ConnectionSocketFactory> socketFactoryRegistry = RegistryBuilder.<ConnectionSocketFactory> create().register("https", sslsf)
                .register("http", new PlainConnectionSocketFactory()).build();

        PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager(socketFactoryRegistry);
        CloseableHttpClient httpClient = HttpClients.custom().setSSLSocketFactory(sslsf).setConnectionManager(connectionManager).build();

        HttpComponentsClientHttpRequestFactory requestFactory = new HttpComponentsClientHttpRequestFactory(httpClient);
        requestFactory.setConnectionRequestTimeout(600 * 1000); // 10 Minutos
        requestFactory.setConnectTimeout(600 * 1000); // 10 Minutos
        requestFactory.setReadTimeout(600 * 1000); // 10 Minutos

        BufferingClientHttpRequestFactory bufferingClientHttpRequestFactory = new BufferingClientHttpRequestFactory(requestFactory);

        RestTemplate restTemplate = new RestTemplate(bufferingClientHttpRequestFactory);

        restTemplate.setInterceptors(Collections.singletonList(new RequestResponseLoggingInterceptor()));

        restTemplate.setErrorHandler(new ResponseErrorHandler() {

            @Override
            public boolean hasError(ClientHttpResponse response) throws IOException {
                return response.getStatusCode().series() == Series.CLIENT_ERROR || response.getStatusCode().series() == Series.SERVER_ERROR;
            }

            @Override
            public void handleError(ClientHttpResponse response) throws IOException {
                if (response.getStatusCode() == org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY) {
                    throw new RuleIOException(IOUtils.toString(response.getBody(), StandardCharsets.UTF_8));
                }
                throw new IOException(String.valueOf(response.getRawStatusCode()));
            }
        });

        return restTemplate;
    }

    @Bean(name = "objectMapper")
    public ObjectMapper objectMapper() {
        ObjectMapper omapper = new ObjectMapper();
        omapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        omapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return omapper;
    }
}
