package com.penuel.finance.common;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;

/**
 * Supplies the value for parameters annotated with {@link CurrentUserId}.
 *
 * TEMPORARY - NOT SECURE: the user id is read from the X-User-Id request header, so any client
 * can claim to be any user. This exists only so the API can be built and tested locally before
 * login is added. When Spring Security is added, change resolveArgument to return the id of the
 * authenticated user instead; controllers using @CurrentUserId will not need to change.
 * Do not deploy the app publicly while this header-based version is in place.
 */
public class CurrentUserIdResolver implements HandlerMethodArgumentResolver {

    public static final String HEADER = "X-User-Id";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUserId.class)
                && Long.class.equals(parameter.getParameterType());
    }

    @Override
    public Long resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String value = webRequest.getHeader(HEADER);
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing " + HEADER + " header");
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid " + HEADER + " header");
        }
    }
}
