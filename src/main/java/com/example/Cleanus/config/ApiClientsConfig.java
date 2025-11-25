package com.example.Cleanus.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.reactive.function.client.*;


import java.util.UUID;

import static com.example.Cleanus.common.http.HttpHeadersEx.X_REQUEST_ID;

/* 이 파일의 역할
 * 전역 WebClient 관리. (Mock API 용 / Node Server 용)
 * X-Reqeust-Id 관리. (누락 시, 추가)
 * 스케쥴러 활성화 지점. (@EnableScheduling)
 */

@Configuration
@EnableScheduling // 스케쥴러를 앞으로 사용하겠다는 사전 설정.
@RequiredArgsConstructor
public class ApiClientsConfig {

    // @Value : application.properties 로부터 값을 주입받아 온다.
    @Value("${cleanus.mock.base-url}") String mockBaseUrl;
    @Value("${cleanus.mock.api-key}") String mockApiKey;

    @Value("${cleanus.node.base-url}") String nodeBaseUrl;
    @Value("${cleanus.node.api-key}") String nodeApiKey;

    @Value("${cleanus.anchor.node.connect-timeout-ms:5000}") int nodeConnectTimeoutMs;
    @Value("${cleanus.anchor.node.read-timeout-sec:10}")     int nodeReadTimeoutSec;

    // WebClient 요청에 'X-Request-Id' 헤더가 누락되어 있다면, 강제 주입하는 필터.
    private ExchangeFilterFunction requestIdFilter() {
        return (origReq, next) -> {

            String incoming = origReq.headers().getFirst(X_REQUEST_ID);
            String rid = incoming;
            if (rid == null || rid.isBlank()) rid = MDC.get(X_REQUEST_ID);
            if (rid == null || rid.isBlank()) rid = UUID.randomUUID().toString().replace("-", "").toLowerCase();

            final String requestId = rid;

            ClientRequest mutated = ClientRequest.from(origReq)
                    .headers(h -> {
                        if (!h.containsKey(X_REQUEST_ID)) {
                            h.set(X_REQUEST_ID, requestId);
                        }
                    })
                    .build();

            return next.exchange(mutated);
        };
    }

    // Mock API 전용 WebClient Bean.
    @Bean (name = "mockApiClient")
    WebClient mockApiClient(WebClient.Builder b) {
        return b.baseUrl(mockBaseUrl)
                .defaultHeader("X-Api-Key", mockApiKey)
                .defaultHeader("Content-Type", "application/json")
                .filter(requestIdFilter())
                .build();
    }

    // Node Server 전용 WebClient Bean.
    @Bean(name = "nodeClient")
    WebClient nodeClient(WebClient.Builder b) {
        return b.baseUrl(nodeBaseUrl)
                .defaultHeader("X-Api-Key", nodeApiKey)
                .defaultHeader("Content-Type", "application/json")
                .filter(requestIdFilter())
                .build();
    }

}
