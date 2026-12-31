package com.studentclaim.matching;

import com.studentclaim.matching.MatchingDtos.DocumentReadiness;
import com.studentclaim.matching.MatchingDtos.EvaluatedRule;
import com.studentclaim.matching.MatchingDtos.MatchBucket;
import com.studentclaim.matching.MatchingDtos.MatchResult;
import com.studentclaim.matching.MatchingDtos.RuleEval;
import com.studentclaim.profile.ProfileDtos.ProfileResponse;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.DocumentRequirement;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.LogicOp;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleGroup;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleLeaf;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleNode;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleOperator;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ScholarshipRecord;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pure deterministic three-valued rule engine (PASS / FAIL / UNKNOWN).
 */
@Component
public class EligibilityRuleEngine {

    public MatchResult evaluate(ProfileResponse profile, ScholarshipRecord scholarship) {
        EvalTrace trace = evaluateNode(profile, scholarship.ruleTree());
        MatchBucket bucket = switch (trace.result()) {
            case PASS -> MatchBucket.ELIGIBLE;
            case UNKNOWN -> MatchBucket.NEEDS_VERIFICATION;
            case FAIL -> MatchBucket.NOT_ELIGIBLE;
        };

        List<DocumentReadiness> docReadiness = scholarship.documents().stream()
                .map(doc -> toDocumentReadiness(profile, doc))
                .toList();

        return new MatchResult(
                scholarship.code(),
                scholarship.name(),
                scholarship.providerName(),
                scholarship.sourceType(),
                scholarship.benefitType(),
                scholarship.benefitSummary(),
                scholarship.estimatedAmountMinInr(),
                scholarship.estimatedAmountMaxInr(),
                scholarship.applicationStatus(),
                scholarship.verificationStatus(),
                scholarship.applicationCloseDate() != null ? scholarship.applicationCloseDate().toString() : null,
                scholarship.officialPortalUrl(),
                scholarship.lastVerifiedAt(),
                scholarship.sampleNote(),
                bucket,
                computeRankScore(scholarship),
                List.copyOf(trace.passed()),
                List.copyOf(trace.failed()),
                List.copyOf(trace.missing()),
                docReadiness,
                scholarship.exclusions());
    }

    private EvalTrace evaluateNode(ProfileResponse profile, RuleNode node) {
        return switch (node) {
            case RuleLeaf leaf -> evaluateLeaf(profile, leaf);
            case RuleGroup group -> evaluateGroup(profile, group);
        };
    }

    private EvalTrace evaluateGroup(ProfileResponse profile, RuleGroup group) {
        List<EvaluatedRule> passed = new ArrayList<>();
        List<EvaluatedRule> failed = new ArrayList<>();
        List<EvaluatedRule> missing = new ArrayList<>();

        List<EvalTrace> children = group.rules().stream()
                .map(child -> evaluateNode(profile, child))
                .toList();

        RuleEval combined = switch (group.op()) {
            case ALL -> {
                boolean hasFail = children.stream().anyMatch(c -> c.result() == RuleEval.FAIL);
                boolean hasUnknown = children.stream().anyMatch(c -> c.result() == RuleEval.UNKNOWN);
                yield hasFail ? RuleEval.FAIL : hasUnknown ? RuleEval.UNKNOWN : RuleEval.PASS;
            }
            case ANY -> {
                boolean hasPass = children.stream().anyMatch(c -> c.result() == RuleEval.PASS);
                boolean hasUnknown = children.stream().anyMatch(c -> c.result() == RuleEval.UNKNOWN);
                yield hasPass ? RuleEval.PASS : hasUnknown ? RuleEval.UNKNOWN : RuleEval.FAIL;
            }
            case NOT -> {
                if (children.isEmpty()) {
                    yield RuleEval.PASS;
                }
                RuleEval inner = children.get(0).result();
                yield switch (inner) {
                    case PASS -> RuleEval.FAIL;
                    case FAIL -> RuleEval.PASS;
                    case UNKNOWN -> RuleEval.UNKNOWN;
                };
            }
        };

        for (EvalTrace child : children) {
            if (group.op() == LogicOp.NOT) {
                if (combined == RuleEval.PASS) {
                    passed.addAll(child.failed());
                } else if (combined == RuleEval.FAIL) {
                    failed.addAll(child.passed());
                } else {
                    missing.addAll(child.missing());
                }
            } else {
                passed.addAll(child.passed());
                if (combined == RuleEval.FAIL) {
                    failed.addAll(child.failed());
                }
                if (combined == RuleEval.UNKNOWN) {
                    missing.addAll(child.missing());
                }
            }
        }

        return new EvalTrace(combined, passed, failed, missing);
    }

    private EvalTrace evaluateLeaf(ProfileResponse profile, RuleLeaf leaf) {
        Object actual = readProfileField(profile, leaf.field());
        if (actual == null) {
            EvaluatedRule missing = new EvaluatedRule(
                    leaf.id(),
                    leaf.field(),
                    leaf.label(),
                    leaf.wizardSection(),
                    "Missing profile value — update " + leaf.wizardSection() + " in Onboarding.");
            return new EvalTrace(RuleEval.UNKNOWN, List.of(), List.of(), List.of(missing));
        }

        boolean matched = compare(actual, leaf.operator(), leaf.value());
        if (matched) {
            EvaluatedRule rule = new EvaluatedRule(
                    leaf.id(),
                    leaf.field(),
                    leaf.label(),
                    leaf.wizardSection(),
                    "Matched (" + formatValue(actual) + ")");
            return new EvalTrace(RuleEval.PASS, List.of(rule), List.of(), List.of());
        }

        EvaluatedRule rule = new EvaluatedRule(
                leaf.id(),
                leaf.field(),
                leaf.label(),
                leaf.wizardSection(),
                "Your profile has " + formatValue(actual));
        return new EvalTrace(RuleEval.FAIL, List.of(), List.of(rule), List.of());
    }

    private static boolean compare(Object actual, RuleOperator op, Object expected) {
        return switch (op) {
            case EQ -> equalsNormalized(actual, expected);
            case NEQ -> !equalsNormalized(actual, expected);
            case IN -> expected instanceof Collection<?> col
                    && col.stream().anyMatch(item -> equalsNormalized(actual, item));
            case NOT_IN -> expected instanceof Collection<?> col
                    && col.stream().noneMatch(item -> equalsNormalized(actual, item));
            case LTE -> compareNumbers(actual, expected) <= 0;
            case GTE -> compareNumbers(actual, expected) >= 0;
        };
    }

    private static boolean equalsNormalized(Object actual, Object expected) {
        if (actual instanceof Number a && expected instanceof Number b) {
            return Double.compare(a.doubleValue(), b.doubleValue()) == 0;
        }
        return actual.equals(expected);
    }

    private static int compareNumbers(Object actual, Object expected) {
        if (actual instanceof Number a && expected instanceof Number b) {
            return Double.compare(a.doubleValue(), b.doubleValue());
        }
        throw new IllegalArgumentException("Numeric comparison requires numeric operands.");
    }

    private static Object readProfileField(ProfileResponse p, String field) {
        return switch (field) {
            case "degreeType" -> p.degreeType();
            case "branch" -> p.branch();
            case "currentSemester" -> p.currentSemester();
            case "collegeType" -> p.collegeType();
            case "admissionQuota" -> p.admissionQuota();
            case "karnatakaDomicile" -> p.karnatakaDomicile();
            case "karnatakaStudyYears" -> p.karnatakaStudyYears();
            case "district" -> p.district();
            case "residencyType" -> p.residencyType();
            case "residenceMode" -> p.residenceMode();
            case "socialCategory" -> p.socialCategory();
            case "minorityCommunity" -> p.minorityCommunity();
            case "gender" -> p.gender();
            case "pwd" -> p.pwd();
            case "pwdPercentage" -> p.pwdPercentage();
            case "defenceWard" -> p.defenceWard();
            case "hkRegion" -> p.hkRegion();
            case "annualFamilyIncomeInr" -> p.annualFamilyIncomeInr();
            case "rationCardType" -> p.rationCardType();
            case "hasIncomeCertRd" -> p.hasIncomeCertRd();
            case "hasCasteCertRd" -> p.hasCasteCertRd();
            case "twelfthOrDiplomaPercent" -> p.twelfthOrDiplomaPercent();
            case "currentCgpa" -> p.currentCgpa();
            case "activeBacklogs" -> p.activeBacklogs();
            default -> null;
        };
    }

    private static DocumentReadiness toDocumentReadiness(ProfileResponse profile, DocumentRequirement doc) {
        Boolean ready = null;
        if (doc.readinessField() != null) {
            Object value = readProfileField(profile, doc.readinessField());
            if (value instanceof Boolean b) {
                ready = b;
            }
        }
        return new DocumentReadiness(doc.documentCode(), doc.label(), doc.mandatory(), ready);
    }

    private static int computeRankScore(ScholarshipRecord s) {
        int statusWeight = switch (s.applicationStatus()) {
            case CLOSING_SOON -> 400;
            case OPEN -> 300;
            case UPCOMING -> 200;
            case CLOSED -> 100;
        };
        int min = s.estimatedAmountMinInr() != null ? s.estimatedAmountMinInr() : 0;
        int max = s.estimatedAmountMaxInr() != null ? s.estimatedAmountMaxInr() : min;
        int midpointThousands = ((min + max) / 2) / 1000;
        return statusWeight + Math.min(midpointThousands, 99);
    }

    private static String formatValue(Object value) {
        if (value instanceof Boolean b) {
            return b ? "Yes" : "No";
        }
        return String.valueOf(value);
    }

    private record EvalTrace(
            RuleEval result,
            List<EvaluatedRule> passed,
            List<EvaluatedRule> failed,
            List<EvaluatedRule> missing) {}
}
