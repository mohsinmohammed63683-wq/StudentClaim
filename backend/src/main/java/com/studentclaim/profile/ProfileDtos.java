package com.studentclaim.profile;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class ProfileDtos {

    private ProfileDtos() {}

    /**
     * Partial draft payload for PATCH /api/v1/profile/draft.
     * All fields are optional so students can save one wizard section at a time.
     */
    public record ProfileDraftRequest(
            @Pattern(regexp = "BE|BTECH", message = "Degree type must be BE or BTECH.")
            String degreeType,
            @Size(max = 80, message = "Branch name is too long.")
            String branch,
            @Min(value = 1, message = "Semester must be between 1 and 8.")
            @Max(value = 8, message = "Semester must be between 1 and 8.")
            Integer currentSemester,
            @Pattern(regexp = "GOVERNMENT|AIDED|PRIVATE_UNAIDED|AUTONOMOUS", message = "Invalid college type.")
            String collegeType,
            @Pattern(regexp = "KCET|COMEDK|MANAGEMENT|LATERAL_ENTRY|SNQ", message = "Invalid admission quota.")
            String admissionQuota,
            Boolean karnatakaDomicile,
            @Min(value = 0, message = "Study years cannot be negative.")
            @Max(value = 20, message = "Study years cannot exceed 20.")
            Integer karnatakaStudyYears,
            @Size(max = 80, message = "District name is too long.")
            String district,
            @Pattern(regexp = "URBAN|RURAL", message = "Residency type must be URBAN or RURAL.")
            String residencyType,
            @Pattern(regexp = "HOSTELLER|DAY_SCHOLAR|PG", message = "Invalid residence mode.")
            String residenceMode,
            @Pattern(regexp = "GM|SC|ST|CAT_1|2A|2B|3A|3B", message = "Invalid social category.")
            String socialCategory,
            @Pattern(
                    regexp = "NONE|MUSLIM|CHRISTIAN|SIKH|BUDDHIST|JAIN|PARSI",
                    message = "Invalid minority community.")
            String minorityCommunity,
            @Pattern(
                    regexp = "FEMALE|MALE|OTHER|PREFER_NOT_TO_SAY",
                    message = "Invalid gender option.")
            String gender,
            Boolean pwd,
            @Min(value = 0, message = "PwD percentage must be between 0 and 100.")
            @Max(value = 100, message = "PwD percentage must be between 0 and 100.")
            Integer pwdPercentage,
            Boolean defenceWard,
            Boolean hkRegion,
            @Min(value = 0, message = "Annual family income cannot be negative.")
            @Max(value = 100_000_000, message = "Annual family income is out of range.")
            Integer annualFamilyIncomeInr,
            @Pattern(regexp = "BPL|ANTYODAYA|APL|NONE", message = "Invalid ration card type.")
            String rationCardType,
            Boolean hasIncomeCertRd,
            Boolean hasCasteCertRd,
            @DecimalMin(value = "0.0", message = "Percentage cannot be negative.")
            @DecimalMax(value = "100.0", message = "Percentage cannot exceed 100.")
            Double twelfthOrDiplomaPercent,
            @DecimalMin(value = "0.0", message = "CGPA cannot be negative.")
            @DecimalMax(value = "10.0", message = "CGPA cannot exceed 10.")
            Double currentCgpa,
            @Min(value = 0, message = "Active backlogs cannot be negative.")
            @Max(value = 50, message = "Active backlogs value is out of range.")
            Integer activeBacklogs,
            Boolean consentAccepted,
            @Min(value = 0, message = "Wizard step must be between 0 and 4.")
            @Max(value = 4, message = "Wizard step must be between 0 and 4.")
            Integer wizardStepCompleted) {}

    /**
     * Complete onboarding payload for PUT /api/v1/profile.
     */
    public record ProfileSubmitRequest(
            @NotBlank(message = "Degree type is required.")
            @Pattern(regexp = "BE|BTECH", message = "Degree type must be BE or BTECH.")
            String degreeType,
            @NotBlank(message = "Branch is required.")
            @Size(max = 80, message = "Branch name is too long.")
            String branch,
            @NotNull(message = "Current semester is required.")
            @Min(value = 1, message = "Semester must be between 1 and 8.")
            @Max(value = 8, message = "Semester must be between 1 and 8.")
            Integer currentSemester,
            @NotBlank(message = "College type is required.")
            @Pattern(regexp = "GOVERNMENT|AIDED|PRIVATE_UNAIDED|AUTONOMOUS", message = "Invalid college type.")
            String collegeType,
            @NotBlank(message = "Admission quota is required.")
            @Pattern(regexp = "KCET|COMEDK|MANAGEMENT|LATERAL_ENTRY|SNQ", message = "Invalid admission quota.")
            String admissionQuota,
            @NotNull(message = "Karnataka domicile status is required.")
            Boolean karnatakaDomicile,
            @Min(value = 0, message = "Study years cannot be negative.")
            @Max(value = 20, message = "Study years cannot exceed 20.")
            Integer karnatakaStudyYears,
            @NotBlank(message = "District is required.")
            @Size(max = 80, message = "District name is too long.")
            String district,
            @NotBlank(message = "Residency type is required.")
            @Pattern(regexp = "URBAN|RURAL", message = "Residency type must be URBAN or RURAL.")
            String residencyType,
            @NotBlank(message = "Residence mode is required.")
            @Pattern(regexp = "HOSTELLER|DAY_SCHOLAR|PG", message = "Invalid residence mode.")
            String residenceMode,
            @NotBlank(message = "Social category is required.")
            @Pattern(regexp = "GM|SC|ST|CAT_1|2A|2B|3A|3B", message = "Invalid social category.")
            String socialCategory,
            @Pattern(
                    regexp = "NONE|MUSLIM|CHRISTIAN|SIKH|BUDDHIST|JAIN|PARSI",
                    message = "Invalid minority community.")
            String minorityCommunity,
            @NotBlank(message = "Gender is required.")
            @Pattern(
                    regexp = "FEMALE|MALE|OTHER|PREFER_NOT_TO_SAY",
                    message = "Invalid gender option.")
            String gender,
            @NotNull(message = "PwD status is required.")
            Boolean pwd,
            @Min(value = 0, message = "PwD percentage must be between 0 and 100.")
            @Max(value = 100, message = "PwD percentage must be between 0 and 100.")
            Integer pwdPercentage,
            @NotNull(message = "Defence/ex-servicemen status is required.")
            Boolean defenceWard,
            @NotNull(message = "Kalyana-Karnataka (Art. 371J) status is required.")
            Boolean hkRegion,
            @NotNull(message = "Annual family income is required.")
            @Min(value = 0, message = "Annual family income cannot be negative.")
            @Max(value = 100_000_000, message = "Annual family income is out of range.")
            Integer annualFamilyIncomeInr,
            @NotBlank(message = "Ration card type is required.")
            @Pattern(regexp = "BPL|ANTYODAYA|APL|NONE", message = "Invalid ration card type.")
            String rationCardType,
            @NotNull(message = "Income certificate readiness is required.")
            Boolean hasIncomeCertRd,
            @NotNull(message = "Caste certificate readiness is required.")
            Boolean hasCasteCertRd,
            @DecimalMin(value = "0.0", message = "Percentage cannot be negative.")
            @DecimalMax(value = "100.0", message = "Percentage cannot exceed 100.")
            Double twelfthOrDiplomaPercent,
            @DecimalMin(value = "0.0", message = "CGPA cannot be negative.")
            @DecimalMax(value = "10.0", message = "CGPA cannot exceed 10.")
            Double currentCgpa,
            @Min(value = 0, message = "Active backlogs cannot be negative.")
            @Max(value = 50, message = "Active backlogs value is out of range.")
            Integer activeBacklogs,
            @NotNull(message = "Please accept the privacy notice to save your profile.")
            @AssertTrue(message = "Please accept the privacy notice to save your profile.")
            Boolean consentAccepted) {}

    public record ProfileResponse(
            UUID userId,
            String degreeType,
            String branch,
            Integer currentSemester,
            String collegeType,
            String admissionQuota,
            Boolean karnatakaDomicile,
            Integer karnatakaStudyYears,
            String district,
            String residencyType,
            String residenceMode,
            String socialCategory,
            String minorityCommunity,
            String gender,
            Boolean pwd,
            Integer pwdPercentage,
            Boolean defenceWard,
            Boolean hkRegion,
            Integer annualFamilyIncomeInr,
            String rationCardType,
            Boolean hasIncomeCertRd,
            Boolean hasCasteCertRd,
            Double twelfthOrDiplomaPercent,
            Double currentCgpa,
            Integer activeBacklogs,
            Boolean consentAccepted,
            boolean complete,
            int wizardStepCompleted,
            int profileVersion,
            String updatedAt) {}
}
