package es.gossan.mq.config;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;

public class RequestResponseLoggingInterceptor implements ClientHttpRequestInterceptor {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        String id = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date());
        logRequest(request, body, id);
        ClientHttpResponse response = execution.execute(request, body);
        logResponse(response, id);
        return response;
    }

    private void logRequest(HttpRequest request, byte[] body, String id) {
        if (log.isInfoEnabled()) {
            log.info("=========================== request begin ============================================");
            log.info("ID          : {}", id);
            log.info("URI         : {}", request.getURI());
            log.info("Method      : {}", request.getMethod());
            log.info("Headers     : {}", request.getHeaders());
            log.info("Request body: {}", new String(body, StandardCharsets.UTF_8));
            log.info("=========================== request end ==============================================");
        }
    }

    private void logResponse(ClientHttpResponse response, String id) throws IOException {
        if (log.isInfoEnabled()) {
            log.info("============================ response begin ==========================================");
            log.info("ID           : {}", id);
            log.info("Status code  : {}", response.getStatusCode());
            log.info("Status text  : {}", response.getStatusText());
            log.info("Headers      : {}", response.getHeaders());
            log.info("Response body: {}", StreamUtils.copyToString(response.getBody(), Charset.defaultCharset()));
            log.info("============================ response end ============================================");
        }
    }
}
