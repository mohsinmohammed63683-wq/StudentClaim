package com.studentclaim.profile;

import com.studentclaim.auth.AuthController;
import com.studentclaim.auth.AuthDtos.UserResponse;
import com.studentclaim.auth.AuthException;
import com.studentclaim.auth.AuthService;
import com.studentclaim.profile.ProfileDtos.ProfileDraftRequest;
import com.studentclaim.profile.ProfileDtos.ProfileResponse;
import com.studentclaim.profile.ProfileDtos.ProfileSubmitRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private final AuthService authService;
    private final ProfileService profileService;

    public ProfileController(AuthService authService, ProfileService profileService) {
        this.authService = authService;
        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile(HttpServletRequest request) {
        UserResponse user = requireUser(request);
        return ResponseEntity.ok(profileService.getProfile(user.id()));
    }

    @PatchMapping("/draft")
    public ResponseEntity<ProfileResponse> saveDraft(
            HttpServletRequest request,
            @Valid @RequestBody ProfileDraftRequest draft) {
        UserResponse user = requireUser(request);
        return ResponseEntity.ok(profileService.saveDraft(user.id(), draft));
    }

    @PutMapping
    public ResponseEntity<ProfileResponse> submitProfile(
            HttpServletRequest request,
            @Valid @RequestBody ProfileSubmitRequest submission) {
        UserResponse user = requireUser(request);
        return ResponseEntity.ok(profileService.submitProfile(user.id(), submission));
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
