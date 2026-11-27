package com.library.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.library")
@EnableJpaRepositories(basePackages = "com.library.dao")
@EntityScan(basePackages = "com.library.model")
public class LibraryWebApplication {
    public static void main(String[] args) {
        SpringApplication.run(LibraryWebApplication.class, args);
    }

    @Bean
    FilterRegistrationBean<WebAuthenticationFilter> webAuthenticationFilter() {
        FilterRegistrationBean<WebAuthenticationFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new WebAuthenticationFilter());
        registration.addUrlPatterns("/api/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
