package com.example.Cleanus.common.web;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

import static com.example.Cleanus.common.http.HttpHeadersEx.X_REQUEST_ID;

public class RequestIdFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        var httpReq = (HttpServletRequest) req;
        var httpRes = (HttpServletResponse) res;

        String rid = httpReq.getHeader(X_REQUEST_ID);
        if (rid == null || rid.isBlank()) {
            rid = UUID.randomUUID().toString().replace("-", "").toLowerCase();
        }
        MDC.put(X_REQUEST_ID, rid);
        httpRes.setHeader(X_REQUEST_ID, rid);

        try {
            chain.doFilter(req, res);
        } finally {
            MDC.remove(X_REQUEST_ID);
        }
    }
}