package com.intelliquiz.api.realtime.internal.presentation.controllers;

import com.intelliquiz.api.quiz.QuizFacade;
import com.intelliquiz.api.quiz.dto.QuizInfoDto;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Shared authorization helper for host/proctor realtime endpoints.
 * Accepts either an authenticated ADMIN/SUPER_ADMIN JWT in the SecurityContext
 * or a valid X-Proctor-Pin header / proctorPin query parameter matching the quiz's proctorPin.
 */
@Component
public class RealtimeAuthHelper {

    public static final String PROCTOR_PIN_HEADER = "X-Proctor-Pin";

    private final QuizFacade quizFacade;

    public RealtimeAuthHelper(QuizFacade quizFacade) {
        this.quizFacade = quizFacade;
    }

    /**
     * Verifies that the caller is either an authenticated ADMIN/SUPER_ADMIN
     * or has supplied a valid proctor PIN for the given quiz.
     *
     * @throws ResponseStatusException 401 if unauthenticated and no PIN provided,
     *                                 403 if PIN does not match,
     *                                 404 if quiz does not exist
     */
    public void requireHostOrProctor(Long quizId, String headerPin, String queryPin) {
        if (hasAdminOrSuperAdminJwt()) {
            return;
        }

        String suppliedPin = (headerPin != null && !headerPin.isBlank())
                ? headerPin.trim()
                : (queryPin != null && !queryPin.isBlank() ? queryPin.trim() : null);

        if (suppliedPin == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Host or proctor authorization required (valid JWT or X-Proctor-Pin)"
            );
        }

        QuizInfoDto quiz = quizFacade.findQuizInfo(quizId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found"));

        String expectedPin = quiz.proctorPin();
        if (expectedPin == null || !expectedPin.equalsIgnoreCase(suppliedPin)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid proctor PIN");
        }
    }

    public boolean hasAdminOrSuperAdminJwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .anyMatch(role -> "ROLE_ADMIN".equals(role) || "ROLE_SUPER_ADMIN".equals(role));
    }
}
