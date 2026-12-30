package com.studentclaim.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.studentclaim.auth.AuthController;
import com.studentclaim.auth.AuthExceptionHandler;
import com.studentclaim.auth.AuthService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest({AuthController.class, ProfileController.class})
@Import({AuthService.class, ProfileService.class, AuthExceptionHandler.class})
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void profileRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"));
    }

    @Test
    void draftMergeAndFullSubmitWorkAndUpdateOnboardingFlag() throws Exception {
        Cookie sessionCookie = registerAndGetCookie("kiran.b@example.edu");

        mockMvc.perform(get("/api/v1/profile").cookie(sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.complete").value(false))
                .andExpect(jsonPath("$.profileVersion").value(0));

        mockMvc.perform(patch("/api/v1/profile/draft")
                        .cookie(sessionCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "degreeType": "BE",
                                  "branch": "CSE",
                                  "currentSemester": 4,
                                  "collegeType": "GOVERNMENT",
                                  "admissionQuota": "KCET",
                                  "wizardStepCompleted": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branch").value("CSE"))
                .andExpect(jsonPath("$.complete").value(false))
                .andExpect(jsonPath("$.profileVersion").value(1));

        mockMvc.perform(patch("/api/v1/profile/draft")
                        .cookie(sessionCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "karnatakaDomicile": true,
                                  "district": "Bengaluru Urban",
                                  "residencyType": "URBAN",
                                  "residenceMode": "DAY_SCHOLAR",
                                  "wizardStepCompleted": 2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branch").value("CSE"))
                .andExpect(jsonPath("$.district").value("Bengaluru Urban"))
                .andExpect(jsonPath("$.wizardStepCompleted").value(2))
                .andExpect(jsonPath("$.profileVersion").value(2));

        mockMvc.perform(put("/api/v1/profile")
                        .cookie(sessionCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "degreeType": "BE"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put("/api/v1/profile")
                        .cookie(sessionCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "degreeType": "BE",
                                  "branch": "CSE",
                                  "currentSemester": 4,
                                  "collegeType": "GOVERNMENT",
                                  "admissionQuota": "KCET",
                                  "karnatakaDomicile": true,
                                  "karnatakaStudyYears": 10,
                                  "district": "Bengaluru Urban",
                                  "residencyType": "URBAN",
                                  "residenceMode": "DAY_SCHOLAR",
                                  "socialCategory": "2A",
                                  "minorityCommunity": "NONE",
                                  "gender": "MALE",
                                  "pwd": false,
                                  "defenceWard": false,
                                  "hkRegion": false,
                                  "annualFamilyIncomeInr": 200000,
                                  "rationCardType": "BPL",
                                  "hasIncomeCertRd": true,
                                  "hasCasteCertRd": true,
                                  "twelfthOrDiplomaPercent": 88.5,
                                  "currentCgpa": 8.4,
                                  "activeBacklogs": 0,
                                  "consentAccepted": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.complete").value(true))
                .andExpect(jsonPath("$.wizardStepCompleted").value(4))
                .andExpect(jsonPath("$.profileVersion").value(3));

        mockMvc.perform(get("/api/v1/auth/me").cookie(sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onboardingComplete").value(true));
    }

    private Cookie registerAndGetCookie(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Kiran Bhat",
                                  "email": "%s",
                                  "password": "StrongPassword123"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();

        for (String header : result.getResponse().getHeaders(HttpHeaders.SET_COOKIE)) {
            String prefix = AuthService.SESSION_COOKIE_NAME + "=";
            if (header.startsWith(prefix)) {
                String value = header.substring(prefix.length()).split(";", 2)[0];
                assertThat(value).isNotBlank();
                return new Cookie(AuthService.SESSION_COOKIE_NAME, value);
            }
        }
        throw new AssertionError("Missing session cookie in register response");
    }
}
