package com.studentclaim.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.studentclaim.auth.AuthController;
import com.studentclaim.auth.AuthExceptionHandler;
import com.studentclaim.auth.AuthService;
import com.studentclaim.profile.ProfileController;
import com.studentclaim.profile.ProfileService;
import com.studentclaim.scholarships.ScholarshipCatalogService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest({AuthController.class, ProfileController.class, MatchingController.class})
@Import({
    AuthService.class,
    ProfileService.class,
    ScholarshipCatalogService.class,
    EligibilityRuleEngine.class,
    MatchingService.class,
    AuthExceptionHandler.class
})
class MatchingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void matchesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/matches"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"));
    }

    @Test
    void returnsThreeExplainableBucketsForStudentProfile() throws Exception {
        Cookie sessionCookie = registerAndGetCookie("meera.s@example.edu");

        mockMvc.perform(put("/api/v1/profile")
                        .cookie(sessionCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "degreeType": "BE",
                                  "branch": "ECE",
                                  "currentSemester": 4,
                                  "collegeType": "GOVERNMENT",
                                  "admissionQuota": "KCET",
                                  "karnatakaDomicile": true,
                                  "karnatakaStudyYears": 12,
                                  "district": "Mysuru",
                                  "residencyType": "URBAN",
                                  "residenceMode": "HOSTELLER",
                                  "socialCategory": "2A",
                                  "minorityCommunity": "NONE",
                                  "gender": "FEMALE",
                                  "pwd": false,
                                  "defenceWard": false,
                                  "hkRegion": false,
                                  "annualFamilyIncomeInr": 200000,
                                  "rationCardType": "BPL",
                                  "hasIncomeCertRd": true,
                                  "hasCasteCertRd": false,
                                  "consentAccepted": true
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/matches").cookie(sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileComplete").value(true))
                .andExpect(jsonPath("$.eligible[*].scholarshipCode").value(
                        org.hamcrest.Matchers.hasItems(
                                "SSP_KA_BC_FEE_CONCESSION",
                                "SSP_KA_VIDYASIRI",
                                "AICTE_PRAGATI_GIRLS",
                                "INFOSYS_STEM_STARS")))
                .andExpect(jsonPath("$.eligible[?(@.scholarshipCode=='INFOSYS_STEM_STARS')].officialUrl").value(
                        org.hamcrest.Matchers.contains("https://www.infosys.org/infosys-foundation.html")))
                .andExpect(jsonPath("$.eligible[?(@.scholarshipCode=='INFOSYS_STEM_STARS')].verificationStatus").value(
                        org.hamcrest.Matchers.contains("DRAFT")))
                .andExpect(jsonPath("$.needsVerification[*].scholarshipCode").value(
                        org.hamcrest.Matchers.hasItems(
                                "CSR_KA_ENGG_MERIT",
                                "TATA_TRUSTS_MEANS_GRANT",
                                "SITARAM_JINDAL_FOUNDATION_ENGG",
                                "OPJEMS_ENGG")))
                .andExpect(jsonPath("$.notEligible[*].scholarshipCode").value(
                        org.hamcrest.Matchers.hasItems(
                                "SSP_KA_SC_ST_PMS",
                                "ADITYA_BIRLA_SCHOLARSHIP_ENGG")));

        mockMvc.perform(post("/api/v1/matches/recompute").cookie(sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").isArray())
                .andExpect(jsonPath("$.needsVerification").isArray())
                .andExpect(jsonPath("$.notEligible").isArray());
    }

    private Cookie registerAndGetCookie(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Meera Shetty",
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
