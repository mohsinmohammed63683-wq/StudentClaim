package com.studentclaim.matching;

import com.studentclaim.matching.MatchingDtos.MatchBucket;
import com.studentclaim.matching.MatchingDtos.MatchResult;
import com.studentclaim.matching.MatchingDtos.MatchesResponse;
import com.studentclaim.profile.ProfileDtos.ProfileResponse;
import com.studentclaim.profile.ProfileService;
import com.studentclaim.scholarships.ScholarshipCatalogService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class MatchingService {

    private static final Comparator<MatchResult> MATCH_ORDER = Comparator
            .comparingInt(MatchResult::rankScore).reversed()
            .thenComparing(
                    MatchResult::applicationCloseDate,
                    Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(MatchResult::name);

    private final ProfileService profileService;
    private final ScholarshipCatalogService catalogService;
    private final EligibilityRuleEngine ruleEngine;

    public MatchingService(
            ProfileService profileService,
            ScholarshipCatalogService catalogService,
            EligibilityRuleEngine ruleEngine) {
        this.profileService = profileService;
        this.catalogService = catalogService;
        this.ruleEngine = ruleEngine;
    }

    public MatchesResponse evaluateForUser(UUID userId) {
        ProfileResponse profile = profileService.getProfile(userId);
        List<MatchResult> eligible = new ArrayList<>();
        List<MatchResult> needsVerification = new ArrayList<>();
        List<MatchResult> notEligible = new ArrayList<>();

        for (var scholarship : catalogService.getAllScholarships()) {
            MatchResult result = ruleEngine.evaluate(profile, scholarship);
            if (result.status() == MatchBucket.ELIGIBLE) {
                eligible.add(result);
            } else if (result.status() == MatchBucket.NEEDS_VERIFICATION) {
                needsVerification.add(result);
            } else {
                notEligible.add(result);
            }
        }

        eligible.sort(MATCH_ORDER);
        needsVerification.sort(MATCH_ORDER);
        notEligible.sort(MATCH_ORDER);

        return new MatchesResponse(
                catalogService.getAcademicYear(),
                profile.complete(),
                profile.profileVersion(),
                Instant.now().toString(),
                eligible,
                needsVerification,
                notEligible);
    }
}
