package com.shopsphere.order.client;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Automatically forwards correlation ID, internal service key, and Authorization header
 * on every outbound OpenFeign call from Order Service to Product/Payment Services.
 */
@Component
public class FeignAuthInterceptor implements RequestInterceptor {

    private final String internalServiceKey;

    public FeignAuthInterceptor(@Value("${internal.service-key}") String internalServiceKey) {
        this.internalServiceKey = internalServiceKey;
    }

    @Override
    public void apply(RequestTemplate template) {
        template.header("X-Internal-Service-Key", internalServiceKey);

        String cid = MDC.get("correlationId");
        if (cid != null && !cid.isBlank()) {
            template.header("X-Correlation-Id", cid);
        }

        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null && !auth.isBlank()) {
                template.header(HttpHeaders.AUTHORIZATION, auth);
            }
        }
    }
}
