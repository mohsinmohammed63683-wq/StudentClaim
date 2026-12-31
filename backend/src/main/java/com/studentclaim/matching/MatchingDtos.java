package com.studentclaim.matching;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ApplicationStatus;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ExclusionWarning;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.SourceType;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.VerificationStatus;
import java.util.List;

public final class MatchingDtos {

    private MatchingDtos() {}

    public enum MatchBucket {
        ELIGIBLE,
        NEEDS_VERIFICATION,
        NOT_ELIGIBLE
    }

    public enum RuleEval {
        PASS,
        FAIL,
        UNKNOWN
    }

    public record EvaluatedRule(
            String id,
            String field,
            String label,
            String wizardSection,
            String detail) {}

    public record DocumentReadiness(
            String documentCode,
            String label,
            boolean mandatory,
            Boolean ready) {}

    public record MatchResult(
            String scholarshipCode,
            String name,
            String providerName,
            SourceType sourceType,
            String benefitType,
            String benefitSummary,
            Integer estimatedAmountMinInr,
            Integer estimatedAmountMaxInr,
            ApplicationStatus applicationStatus,
            VerificationStatus verificationStatus,
            String applicationCloseDate,
            String officialPortalUrl,
            String lastVerifiedAt,
            String sampleNote,
            MatchBucket status,
            int rankScore,
            List<EvaluatedRule> passedRules,
            List<EvaluatedRule> failedRules,
            List<EvaluatedRule> missingFields,
            List<DocumentReadiness> documentReadiness,
            List<ExclusionWarning> exclusionWarnings) {

        @JsonProperty("officialUrl")
        public String officialUrl() {
            return officialPortalUrl;
        }
    }

    public record MatchesResponse(
            String academicYear,
            boolean profileComplete,
            int profileVersion,
            String evaluatedAt,
            List<MatchResult> eligible,
            List<MatchResult> needsVerification,
            List<MatchResult> notEligible) {}
}
