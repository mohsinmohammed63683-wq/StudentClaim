package com.studentclaim.profile;

import com.studentclaim.auth.AuthService;
import com.studentclaim.profile.ProfileDtos.ProfileDraftRequest;
import com.studentclaim.profile.ProfileDtos.ProfileResponse;
import com.studentclaim.profile.ProfileDtos.ProfileSubmitRequest;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Lightweight in-memory store for student onboarding profiles.
 * Replace with PostgreSQL repository once database persistence is enabled.
 */
@Service
public class ProfileService {

    private final ConcurrentHashMap<UUID, ProfileResponse> profilesByUserId = new ConcurrentHashMap<>();
    private final AuthService authService;

    public ProfileService(AuthService authService) {
        this.authService = authService;
    }

    public ProfileResponse getProfile(UUID userId) {
        return profilesByUserId.getOrDefault(userId, emptyProfile(userId));
    }

    public ProfileResponse saveDraft(UUID userId, ProfileDraftRequest draft) {
        return profilesByUserId.compute(userId, (id, existing) -> {
            ProfileResponse base = existing != null ? existing : emptyProfile(userId);
            int nextStep = draft.wizardStepCompleted() != null
                    ? Math.max(base.wizardStepCompleted(), draft.wizardStepCompleted())
                    : base.wizardStepCompleted();
            Boolean nextPwd = draft.pwd() != null ? draft.pwd() : base.pwd();
            Integer nextPwdPct = Boolean.FALSE.equals(nextPwd)
                    ? null
                    : pick(draft.pwdPercentage(), base.pwdPercentage());

            return new ProfileResponse(
                    userId,
                    pick(draft.degreeType(), base.degreeType()),
                    pickTrimmed(draft.branch(), base.branch()),
                    pick(draft.currentSemester(), base.currentSemester()),
                    pick(draft.collegeType(), base.collegeType()),
                    pick(draft.admissionQuota(), base.admissionQuota()),
                    pick(draft.karnatakaDomicile(), base.karnatakaDomicile()),
                    pick(draft.karnatakaStudyYears(), base.karnatakaStudyYears()),
                    pickTrimmed(draft.district(), base.district()),
                    pick(draft.residencyType(), base.residencyType()),
                    pick(draft.residenceMode(), base.residenceMode()),
                    pick(draft.socialCategory(), base.socialCategory()),
                    pick(draft.minorityCommunity(), base.minorityCommunity()),
                    pick(draft.gender(), base.gender()),
                    nextPwd,
                    nextPwdPct,
                    pick(draft.defenceWard(), base.defenceWard()),
                    pick(draft.hkRegion(), base.hkRegion()),
                    pick(draft.annualFamilyIncomeInr(), base.annualFamilyIncomeInr()),
                    pick(draft.rationCardType(), base.rationCardType()),
                    pick(draft.hasIncomeCertRd(), base.hasIncomeCertRd()),
                    pick(draft.hasCasteCertRd(), base.hasCasteCertRd()),
                    pick(draft.twelfthOrDiplomaPercent(), base.twelfthOrDiplomaPercent()),
                    pick(draft.currentCgpa(), base.currentCgpa()),
                    pick(draft.activeBacklogs(), base.activeBacklogs()),
                    pick(draft.consentAccepted(), base.consentAccepted()),
                    base.complete(),
                    nextStep,
                    base.profileVersion() + 1,
                    Instant.now().toString());
        });
    }

    public ProfileResponse submitProfile(UUID userId, ProfileSubmitRequest request) {
        ProfileResponse saved = profilesByUserId.compute(userId, (id, existing) -> {
            int nextVersion = existing != null ? existing.profileVersion() + 1 : 1;
            String minority = request.minorityCommunity() != null ? request.minorityCommunity() : "NONE";
            Integer pwdPct = Boolean.TRUE.equals(request.pwd()) ? request.pwdPercentage() : null;

            return new ProfileResponse(
                    userId,
                    request.degreeType(),
                    request.branch().trim(),
                    request.currentSemester(),
                    request.collegeType(),
                    request.admissionQuota(),
                    request.karnatakaDomicile(),
                    request.karnatakaStudyYears(),
                    request.district().trim(),
                    request.residencyType(),
                    request.residenceMode(),
                    request.socialCategory(),
                    minority,
                    request.gender(),
                    request.pwd(),
                    pwdPct,
                    request.defenceWard(),
                    request.hkRegion(),
                    request.annualFamilyIncomeInr(),
                    request.rationCardType(),
                    request.hasIncomeCertRd(),
                    request.hasCasteCertRd(),
                    request.twelfthOrDiplomaPercent(),
                    request.currentCgpa(),
                    request.activeBacklogs(),
                    request.consentAccepted(),
                    true,
                    4,
                    nextVersion,
                    Instant.now().toString());
        });
        authService.markOnboardingComplete(userId);
        return saved;
    }

    private static ProfileResponse emptyProfile(UUID userId) {
        return new ProfileResponse(
                userId,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                "NONE",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                false,
                0,
                0,
                null);
    }

    private static <T> T pick(T incoming, T existing) {
        return incoming != null ? incoming : existing;
    }

    private static String pickTrimmed(String incoming, String existing) {
        if (incoming == null) {
            return existing;
        }
        String trimmed = incoming.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
