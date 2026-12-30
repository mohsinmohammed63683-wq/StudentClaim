package com.studentclaim.matching;

import com.studentclaim.auth.AuthController;
import com.studentclaim.auth.AuthDtos.UserResponse;
import com.studentclaim.auth.AuthException;
import com.studentclaim.auth.AuthService;
import com.studentclaim.matching.MatchingDtos.MatchesResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/matches")
public class MatchingController {

    private final AuthService authService;
    private final MatchingService matchingService;

    public MatchingController(AuthService authService, MatchingService matchingService) {
        this.authService = authService;
        this.matchingService = matchingService;
    }

    @GetMapping
    public ResponseEntity<MatchesResponse> getMatches(HttpServletRequest request) {
        UserResponse user = requireUser(request);
        return ResponseEntity.ok(matchingService.evaluateForUser(user.id()));
    }

    @PostMapping("/recompute")
    public ResponseEntity<MatchesResponse> recomputeMatches(HttpServletRequest request) {
        UserResponse user = requireUser(request);
        return ResponseEntity.ok(matchingService.evaluateForUser(user.id()));
    }

    private UserResponse requireUser(HttpServletRequest request) {
        String token = AuthController.extractSessionToken(request);
        return authService.findUserBySessionToken(token)
                .orElseThrow(() -> new AuthException(
                        HttpStatus.UNAUTHORIZED,
                        "UNAUTHENTICATED",
                        "Please sign in to continue."));
    }
}
