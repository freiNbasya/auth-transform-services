package com.example.authapi.process;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import com.example.authapi.config.DataApiProperties;

@Component
public class DataApiClient {

    private static final Logger log = LoggerFactory.getLogger(DataApiClient.class);
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    private final RestClient restClient;
    private final String internalToken;

    public DataApiClient(DataApiProperties properties) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) properties.connectTimeout().toMillis());
        requestFactory.setReadTimeout((int) properties.readTimeout().toMillis());
        this.restClient = RestClient.builder()
                .baseUrl(properties.url())
                .requestFactory(requestFactory)
                .build();
        this.internalToken = properties.internalToken();
    }

    public String transform(String text) {
        TransformResponse response;
        try {
            response = restClient
                    .post()
                    .uri("/api/transform")
                    .header(INTERNAL_TOKEN_HEADER, internalToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new TransformRequest(text))
                    .retrieve()
                    .body(TransformResponse.class);
        } catch (RestClientException e) {
            // The message never contains the shared secret, only the URI and status.
            log.error("Call to data-api failed: {}", e.getMessage());
            throw new DataApiUnavailableException("data-api did not return a successful response", e);
        }
        if (response == null || response.result() == null) {
            throw new DataApiUnavailableException("data-api returned an empty payload", null);
        }
        return response.result();
    }

    private record TransformRequest(String text) {
    }

    private record TransformResponse(String result) {
    }
}
