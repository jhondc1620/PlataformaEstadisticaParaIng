
package com.estadistica.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ModuloAccesoInterceptor moduloAccesoInterceptor;

    public WebConfig(
            ModuloAccesoInterceptor moduloAccesoInterceptor) {
        this.moduloAccesoInterceptor = moduloAccesoInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        registry.addInterceptor(moduloAccesoInterceptor)
                .addPathPatterns("/modulos/**");
    }
}
