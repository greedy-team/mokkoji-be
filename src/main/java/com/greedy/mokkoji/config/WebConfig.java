package com.greedy.mokkoji.config;

import com.greedy.mokkoji.api.auth.config.CookieProperties;
import com.greedy.mokkoji.api.auth.config.CsrfProperties;
import com.greedy.mokkoji.api.auth.controller.argumentResolver.UserAuthArgumentResolver;
import com.greedy.mokkoji.common.handler.CsrfOriginInterceptor;
import com.greedy.mokkoji.common.handler.JwtAuthInterceptor;
import com.greedy.mokkoji.common.handler.RequestLogInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;
import java.util.Set;

@Configuration
@EnableConfigurationProperties({CookieProperties.class, CsrfProperties.class})
public class WebConfig implements WebMvcConfigurer {

    private final Set<String> excludedPaths = Set.of(
            "/users/auth/kakao",
            "/users/auth/refresh",
            "/admin/auth/login",
            "/admin/auth/refresh",
            "/admin/auth/logout",
            "/clubs/**",
            "/recruitments/**",
            "/comments/**",
            "/universities/**",
            "/test/health-check/**",
            "/feedbacks/**"
    );

    private final Set<String> swaggerExcludedPaths = Set.of(
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/sw.js"
    );


    private final JwtAuthInterceptor jwtAuthInterceptor;
    private final CsrfOriginInterceptor csrfOriginInterceptor;
    private final UserAuthArgumentResolver userAuthArgumentResolver;
    private final RequestLogInterceptor requestLogInterceptor;

    @Value("${api.prefix}")
    private String prefixUrl;

    @Value("${cors.allowedOrigins}")
    private String[] allowedOrigins;

    public WebConfig(
            final JwtAuthInterceptor jwtAuthInterceptor,
            final CsrfOriginInterceptor csrfOriginInterceptor,
            final RequestLogInterceptor requestLogInterceptor,
            final UserAuthArgumentResolver userAuthArgumentResolver
    ) {
        this.jwtAuthInterceptor = jwtAuthInterceptor;
        this.csrfOriginInterceptor = csrfOriginInterceptor;
        this.userAuthArgumentResolver = userAuthArgumentResolver;
        this.requestLogInterceptor = requestLogInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        final List<String> excludedApiPaths = excludedPaths.stream()
                .map(path -> prefixUrl + path)
                .toList();

        registry.addInterceptor(csrfOriginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(List.copyOf(swaggerExcludedPaths));

        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(excludedApiPaths)
                .excludePathPatterns(List.copyOf(swaggerExcludedPaths));

        registry.addInterceptor(requestLogInterceptor);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(userAuthArgumentResolver);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods(
                        HttpMethod.OPTIONS.name(),
                        HttpMethod.GET.name(),
                        HttpMethod.POST.name(),
                        HttpMethod.PUT.name(),
                        HttpMethod.DELETE.name(),
                        HttpMethod.PATCH.name()
                )
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
