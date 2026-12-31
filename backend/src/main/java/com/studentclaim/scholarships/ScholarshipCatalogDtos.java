package com.studentclaim.scholarships;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.List;

public final class ScholarshipCatalogDtos {

    private ScholarshipCatalogDtos() {}

    public enum SourceType {
        STATE_SSP,
        QUOTA_RELIEF,
        CENTRAL_NSP_AICTE,
        PRIVATE_CSR
    }

    public enum ApplicationStatus {
        OPEN,
        CLOSING_SOON,
        UPCOMING,
        CLOSED
    }

    public enum VerificationStatus {
        VERIFIED,
        DRAFT,
        UNVERIFIED
    }

    public enum RuleOperator {
        EQ,
        NEQ,
        IN,
        NOT_IN,
        LTE,
        GTE
    }

    public enum LogicOp {
        ALL,
        ANY,
        NOT
    }

    public sealed interface RuleNode permits RuleGroup, RuleLeaf {}

    public record RuleGroup(String id, LogicOp op, List<RuleNode> rules) implements RuleNode {}

    public record RuleLeaf(
            String id,
            String field,
            RuleOperator operator,
            Object value,
            String label,
            String wizardSection) implements RuleNode {}

    public record DocumentRequirement(
            String documentCode,
            String label,
            boolean mandatory,
            String readinessField) {}

    public record ExclusionWarning(String conflictingCode, String reason) {}

    public record ScholarshipRecord(
            String code,
            String academicYear,
            String name,
            String providerName,
            SourceType sourceType,
            String benefitType,
            String benefitSummary,
            Integer estimatedAmountMinInr,
            Integer estimatedAmountMaxInr,
            ApplicationStatus applicationStatus,
            VerificationStatus verificationStatus,
            LocalDate applicationCloseDate,
            String officialPortalUrl,
            String lastVerifiedAt,
            String sampleNote,
            RuleNode ruleTree,
            List<DocumentRequirement> documents,
            List<ExclusionWarning> exclusions) {

        @JsonProperty("officialUrl")
        public String officialUrl() {
            return officialPortalUrl;
        }
    }

    public record ScholarshipSummary(
            String code,
            String academicYear,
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
            String sampleNote) {

        @JsonProperty("officialUrl")
        public String officialUrl() {
            return officialPortalUrl;
        }
    }
}
