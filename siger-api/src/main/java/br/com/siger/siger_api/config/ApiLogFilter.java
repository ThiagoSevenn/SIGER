package br.com.siger.siger_api.config;

import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.service.LogService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Component
public class ApiLogFilter extends OncePerRequestFilter {

    @Autowired
    private LogService logService;

    private static final List<String> SKIP_PATHS = List.of(
        "/swagger-ui", "/v3/api-docs", "/webjars", "/log"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        ContentCachingRequestWrapper cachedRequest = new ContentCachingRequestWrapper(request);

        filterChain.doFilter(cachedRequest, response);

        String method = request.getMethod();
        String path   = request.getRequestURI();

        if ("OPTIONS".equalsIgnoreCase(method) ||
                SKIP_PATHS.stream().anyMatch(path::startsWith)) {
            return;
        }

        int status = response.getStatus();
        String operation = method + " " + path + " [" + status + "]";

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String userName = "anonymous";

        if (auth != null && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken)) {
            userName = ((User) auth.getPrincipal()).getEmail();
        } else {
            String body = new String(cachedRequest.getContentAsByteArray(), StandardCharsets.UTF_8);
            if (!body.isBlank()) {
                try {
                    Map<?, ?> bodyMap = new ObjectMapper().readValue(body, Map.class);
                    Object email = bodyMap.get("email");
                    if (email != null) userName = email.toString();
                } catch (Exception ignored) {
                    // body não é JSON ou não tem campo email — mantém "anonymous"
                }
            }
        }

        logService.register(operation, userName);
    }
}
