package com.example.Cleanus.provider;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@RequiredArgsConstructor
public class MockApiAccountClient {

    private final @Qualifier("mockApiClient") WebClient mockApiClient; // ApiClientsConfig의 mockApiClient Bean 주입

    public RegisterAccountRes registerAccount(RegisterAccountReq req) {
        return mockApiClient.post()
                .uri("/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(req)
                .retrieve()
                .bodyToMono(RegisterAccountRes.class)
                .block();
    }

    public record RegisterAccountReq(
            String bankCode,       // 현재 서비스에서는 bankName을 그대로 넣고 있지만, 스펙상 bankCode(3자리) 권장
            String accountNumber,
            String holderName
    ) {}

    public record RegisterAccountRes(
            String fintechUseNum,
            String bankCode,
            String accountLast4,
            String accountNumberHash,
            String status,
            String registeredAt
    ) {}
}