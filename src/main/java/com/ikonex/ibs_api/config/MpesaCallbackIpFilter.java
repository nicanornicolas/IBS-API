package com.ikonex.ibs_api.config;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class MpesaCallbackIpFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(MpesaCallbackIpFilter.class);

    private static final Set<String> CALLBACK_PATHS = Set.of(
            "/api/payments/mpesa/callback",
            "/api/v1/payments/mpesa/callback",
            "/api/v1/hotspot/payment/callback",
            "/api/v1/pppoe/payments/callback"
    );

    @Value("${mpesa.callback.allowed-ips:}")
    private String allowedIpsConfig;

    private List<String> allowedIps;

    @Override
    public void init(jakarta.servlet.FilterConfig filterConfig) throws ServletException {
        allowedIps = Arrays.stream(allowedIpsConfig.split(","))
                .map(String::trim)
                .filter(ip -> !ip.isEmpty())
                .collect(Collectors.toList());
        log.info("M-Pesa callback allowed IPs loaded: {}", allowedIps);
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        if (CALLBACK_PATHS.contains(request.getRequestURI())) {
            String remoteIp = getClientIpAddress(request);

            if (allowedIps.isEmpty()) {
                log.warn("No allowed IPs configured for M-Pesa callback. Allowing request from IP: {}", remoteIp);
            } else if (!isIpAllowed(remoteIp)) {
                log.error("Unauthorized IP {} attempted to access M-Pesa callback endpoint: {}",
                        remoteIp, request.getRequestURI());
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized IP address");
                return;
            }
        }

        filterChain.doFilter(servletRequest, servletResponse);
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    private boolean isIpAllowed(String remoteIp) {
        return allowedIps.contains(remoteIp);
    }

    @Override
    public void destroy() {
        // No cleanup required
    }
}
