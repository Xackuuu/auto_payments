package com.auto_payments.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

@Component
public class RequestIdFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestId = UUID.randomUUID().toString();
        httpResponse.setHeader("X-Request-Id", requestId);

        long start = System.nanoTime();
        try {
            chain.doFilter(httpRequest, response);
        } finally {
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            if (!httpResponse.containsHeader("X-Response-Time")) {
                httpResponse.setHeader("X-Response-Time", String.valueOf(durationMs));
            }
        }
    }
}
