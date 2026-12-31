package com.studentclaim.scholarships;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.studentclaim.matching.EligibilityRuleEngine;
import com.studentclaim.matching.MatchingDtos.MatchBucket;
import com.studentclaim.matching.MatchingDtos.MatchResult;
import com.studentclaim.profile.ProfileDtos.ProfileDraftRequest;
import com.studentclaim.profile.ProfileDtos.ProfileResponse;
import com.studentclaim.profile.ProfileDtos.ProfileSubmitRequest;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ScholarshipRecord;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.SourceType;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.VerificationStatus;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ScholarshipController.class)
@Import(ScholarshipCatalogService.class)
class ScholarshipCatalogTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ScholarshipCatalogService catalogService;

    @Test
    void privateScholarshipsUseDedicatedOfficialUrlsNotSspOrNsp() {
        List<ScholarshipRecord> privateSchemes = catalogService.getAllScholarships().stream()
                .filter(s -> s.sourceType() == SourceType.PRIVATE_CSR)
                .toList();

        assertThat(privateSchemes).hasSizeGreaterThanOrEqualTo(10);
        for (ScholarshipRecord scheme : privateSchemes) {
            assertThat(scheme.officialUrl())
                    .as("officialUrl for %s", scheme.code())
                    .isNotBlank()
                    .startsWith("https://")
                    .doesNotContain("ssp.postmatric.karnataka.gov.in")
                    .doesNotContain("scholarships.gov.in");
            assertThat(scheme.verificationStatus()).isNotNull();
            assertThat(scheme.documents()).isNotEmpty();
        }
    }

    @Test
    void publicCatalogAndDetailEndpointsExposeOfficialUrlAndVerificationStatus() throws Exception {
        mockMvc.perform(get("/api/v1/scholarships"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code=='TATA_TRUSTS_MEANS_GRANT')].officialUrl").value(
                        org.hamcrest.Matchers.contains(
                                "https://www.tatatrusts.org/explore-our-work/enabling-human-potential/individual-grants/education-grants")))
                .andExpect(jsonPath("$[?(@.code=='TATA_TRUSTS_MEANS_GRANT')].verificationStatus").value(
                        org.hamcrest.Matchers.contains(VerificationStatus.DRAFT.name())))
                .andExpect(jsonPath("$[?(@.code=='ADITYA_BIRLA_SCHOLARSHIP_ENGG')].officialUrl").value(
                        org.hamcrest.Matchers.contains("https://www.adityabirlascholars.net/")))
                .andExpect(jsonPath("$[?(@.code=='OPJEMS_ENGG')].officialUrl").value(
                        org.hamcrest.Matchers.contains("https://www.opjems.com")));

        mockMvc.perform(get("/api/v1/scholarships/SITARAM_JINDAL_FOUNDATION_ENGG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.officialUrl").value("https://app.sitaramjindalfoundation.org"))
                .andExpect(jsonPath("$.verificationStatus").value("DRAFT"))
                .andExpect(jsonPath("$.documents").isArray())
                .andExpect(jsonPath("$.ruleTree").exists());

        mockMvc.perform(get("/api/v1/scholarships/DOES_NOT_EXIST"))
                .andExpect(status().isNotFound());
    }

    @Test
    void profileModelsNeverStoreSensitiveGovernmentOrBankIds() {
        List<Class<?>> profileDtos = List.of(
                ProfileDraftRequest.class,
                ProfileSubmitRequest.class,
                ProfileResponse.class);

        for (Class<?> dto : profileDtos) {
            List<String> fieldNames = Arrays.stream(dto.getRecordComponents())
                    .map(RecordComponent::getName)
                    .map(name -> name.toLowerCase(Locale.ROOT))
                    .toList();
            assertThat(fieldNames)
                    .as("No sensitive IDs in %s", dto.getSimpleName())
                    .noneMatch(name -> name.contains("aadhaar")
                            || name.contains("aadhar")
                            || name.contains("pan")
                            || name.contains("bank")
                            || name.contains("ifsc")
                            || name.contains("rdnumber"));
        }
    }

    @Test
    void sitaramJindalNestedAnyRuleDoesNotEmitMisleadingFailureWhenMarksMissing() {
        EligibilityRuleEngine engine = new EligibilityRuleEngine();
        ScholarshipRecord jindal = catalogService.findByCode("SITARAM_JINDAL_FOUNDATION_ENGG").orElseThrow();

        ProfileResponse femaleMissingMarks = new ProfileResponse(
                UUID.randomUUID(),
                "BE",
                "CSE",
                4,
                "PRIVATE_UNAIDED",
                "KCET",
                true,
                12,
                "Bengaluru Urban",
                "URBAN",
                "DAY_SCHOLAR",
                "GM",
                "NONE",
                "FEMALE",
                false,
                null,
                false,
                false,
                250000,
                "APL",
                true,
                false,
                null,
                null,
                0,
                true,
                true,
                4,
                1,
                "2026-12-31T00:00:00Z");

        MatchResult result = engine.evaluate(femaleMissingMarks, jindal);
        assertThat(result.status()).isEqualTo(MatchBucket.NEEDS_VERIFICATION);
        assertThat(result.failedRules()).isEmpty();
        assertThat(result.missingFields()).extracting("field").contains("twelfthOrDiplomaPercent");
    }
}
