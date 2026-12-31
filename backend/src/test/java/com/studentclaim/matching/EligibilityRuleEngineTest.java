package com.studentclaim.matching;

import static org.assertj.core.api.Assertions.assertThat;

import com.studentclaim.matching.MatchingDtos.MatchBucket;
import com.studentclaim.matching.MatchingDtos.MatchResult;
import com.studentclaim.profile.ProfileDtos.ProfileResponse;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ApplicationStatus;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.DocumentRequirement;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.LogicOp;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleGroup;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleLeaf;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleOperator;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ScholarshipRecord;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.SourceType;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.VerificationStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EligibilityRuleEngineTest {

    private final EligibilityRuleEngine engine = new EligibilityRuleEngine();

    @Test
    void incomeBoundaryAndDocumentReadinessWork() {
        ScholarshipRecord scheme = sampleScheme(new RuleGroup("root", LogicOp.ALL, List.of(
                new RuleLeaf("dom", "karnatakaDomicile", RuleOperator.EQ, true, "Karnataka domicile", "Domicile"),
                new RuleLeaf("inc", "annualFamilyIncomeInr", RuleOperator.LTE, 250000, "Income <= 2.5L", "Income"))));

        ProfileResponse exactCap = profile(true, 250000, false, null, null);
        MatchResult passResult = engine.evaluate(exactCap, scheme);
        assertThat(passResult.status()).isEqualTo(MatchBucket.ELIGIBLE);
        assertThat(passResult.passedRules()).hasSize(2);
        assertThat(passResult.documentReadiness().get(0).ready()).isFalse();

        ProfileResponse overCap = profile(true, 250001, true, null, null);
        MatchResult failResult = engine.evaluate(overCap, scheme);
        assertThat(failResult.status()).isEqualTo(MatchBucket.NOT_ELIGIBLE);
        assertThat(failResult.failedRules()).extracting("id").containsExactly("inc");
    }

    @Test
    void missingFieldYieldsNeedsVerificationInsteadOfNotEligible() {
        ScholarshipRecord scheme = sampleScheme(new RuleGroup("root", LogicOp.ALL, List.of(
                new RuleLeaf("pwd", "pwd", RuleOperator.EQ, true, "PwD student", "Category"),
                new RuleLeaf("pwdPct", "pwdPercentage", RuleOperator.GTE, 40, "PwD >= 40%", "Category"))));

        ProfileResponse missingPct = profile(true, 200000, true, true, null);
        MatchResult result = engine.evaluate(missingPct, scheme);
        assertThat(result.status()).isEqualTo(MatchBucket.NEEDS_VERIFICATION);
        assertThat(result.missingFields()).extracting("field").containsExactly("pwdPercentage");
        assertThat(result.failedRules()).isEmpty();
    }

    @Test
    void anyGroupPassesWhenOneBranchMatchesEvenIfAnotherIsMissing() {
        ScholarshipRecord scheme = sampleScheme(new RuleGroup("root", LogicOp.ANY, List.of(
                new RuleLeaf("dom", "karnatakaDomicile", RuleOperator.EQ, true, "Karnataka domicile", "Domicile"),
                new RuleLeaf("marks", "twelfthOrDiplomaPercent", RuleOperator.GTE, 80.0, "12th >= 80%", "Income"))));

        ProfileResponse p = profile(true, 200000, true, false, null);
        MatchResult result = engine.evaluate(p, scheme);
        assertThat(result.status()).isEqualTo(MatchBucket.ELIGIBLE);
        assertThat(result.missingFields()).isEmpty();
    }

    private ScholarshipRecord sampleScheme(RuleGroup tree) {
        return new ScholarshipRecord(
                "TEST_SCHEME",
                "2026-27",
                "Test Scheme",
                "Test Provider",
                SourceType.STATE_SSP,
                "ANNUAL_STIPEND",
                "Test summary",
                10000,
                20000,
                ApplicationStatus.OPEN,
                VerificationStatus.DRAFT,
                LocalDate.of(2027, 3, 1),
                "https://example.org",
                "2026-12-30",
                "Sample note",
                tree,
                List.of(new DocumentRequirement("INCOME_CERT_RD", "Income Cert RD", true, "hasIncomeCertRd")),
                List.of());
    }

    private ProfileResponse profile(
            Boolean domicile,
            Integer income,
            Boolean hasIncomeRd,
            Boolean pwd,
            Integer pwdPct) {
        return new ProfileResponse(
                UUID.randomUUID(),
                "BE",
                "CSE",
                4,
                "GOVERNMENT",
                "KCET",
                domicile,
                10,
                "Mysuru",
                "URBAN",
                "HOSTELLER",
                "2A",
                "NONE",
                "FEMALE",
                pwd,
                pwdPct,
                false,
                false,
                income,
                "BPL",
                hasIncomeRd,
                true,
                null,
                null,
                null,
                true,
                true,
                4,
                1,
                "2026-12-30T00:00:00Z");
    }
}
