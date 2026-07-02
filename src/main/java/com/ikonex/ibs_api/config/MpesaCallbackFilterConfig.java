package com.ikonex.ibs_api.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MpesaCallbackFilterConfig {

    @Bean
    public FilterRegistrationBean<MpesaCallbackIpFilter> mpesaCallbackFilterRegistration(MpesaCallbackIpFilter filter) {
        FilterRegistrationBean<MpesaCallbackIpFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(filter);
        registration.addUrlPatterns("/api/payments/mpesa/callback");
        registration.setName("mpesaCallbackIpFilter");
        registration.setOrder(1); // Execute before other filters
        return registration;
    }
}
