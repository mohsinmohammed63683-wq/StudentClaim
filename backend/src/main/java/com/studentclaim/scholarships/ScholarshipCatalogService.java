package com.studentclaim.scholarships;

import com.studentclaim.scholarships.ScholarshipCatalogDtos.ApplicationStatus;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.DocumentRequirement;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ExclusionWarning;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.LogicOp;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleGroup;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleLeaf;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.RuleOperator;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ScholarshipRecord;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.ScholarshipSummary;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.SourceType;
import com.studentclaim.scholarships.ScholarshipCatalogDtos.VerificationStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Karnataka B.E./B.Tech scholarship catalog with deterministic eligibility rules.
 * Programs whose final academic-year caps or deadlines are not yet confirmed carry explicit
 * DRAFT or UNVERIFIED status badges. Always confirm live terms on each scholarship's official URL.
 */
@Service
public class ScholarshipCatalogService {

    private static final String SAMPLE_DISCLAIMER =
            "DRAFT — Sample eligibility rule; verify final caps, amounts, and deadlines on the official portal.";

    private final String academicYear;
    private final List<ScholarshipRecord> catalog;

    public ScholarshipCatalogService(
            @Value("${studentclaim.academic-year:2026-27}") String academicYear) {
        this.academicYear = academicYear;
        this.catalog = buildCatalog(academicYear);
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public List<ScholarshipRecord> getAllScholarships() {
        return catalog;
    }

    public Optional<ScholarshipRecord> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return catalog.stream()
                .filter(s -> s.code().equalsIgnoreCase(code.trim()))
                .findFirst();
    }

    public List<ScholarshipSummary> getSummaries() {
        return catalog.stream()
                .map(s -> new ScholarshipSummary(
                        s.code(),
                        s.academicYear(),
                        s.name(),
                        s.providerName(),
                        s.sourceType(),
                        s.benefitType(),
                        s.benefitSummary(),
                        s.estimatedAmountMinInr(),
                        s.estimatedAmountMaxInr(),
                        s.applicationStatus(),
                        s.verificationStatus(),
                        s.applicationCloseDate() != null ? s.applicationCloseDate().toString() : null,
                        s.officialPortalUrl(),
                        s.lastVerifiedAt(),
                        s.sampleNote()))
                .toList();
    }

    private static List<ScholarshipRecord> buildCatalog(String year) {
        return List.of(
                // --- State SSP / Quota / Central Schemes ---
                new ScholarshipRecord(
                        "SSP_KA_SC_ST_PMS",
                        year,
                        "Post-Matric Scholarship for SC / ST Students",
                        "Social / Tribal Welfare Dept., Karnataka (SSP)",
                        SourceType.STATE_SSP,
                        "TUITION_AND_MAINTENANCE",
                        "Tuition fee reimbursement & maintenance allowance (varies by category/course)",
                        15000,
                        85000,
                        ApplicationStatus.OPEN,
                        VerificationStatus.DRAFT,
                        LocalDate.of(2027, 2, 28),
                        "https://ssp.postmatric.karnataka.gov.in",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("domicile", "karnatakaDomicile", RuleOperator.EQ, true,
                                        "Karnataka domicile student", "Domicile & Residency"),
                                new RuleLeaf("category", "socialCategory", RuleOperator.IN, List.of("SC", "ST"),
                                        "Social category is SC or ST", "Category & Status"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 250000,
                                        "Annual family income within illustrative cap (Rs. 2.5L)", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD readiness)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("CASTE_CERT_RD", "Valid Caste Certificate (RD readiness)", true, "hasCasteCertRd"),
                                new DocumentRequirement("NPCI_AADHAAR", "Aadhaar-seeded (NPCI) bank account (needed only on SSP portal — never entered here)", true, null),
                                new DocumentRequirement("COLLEGE_FEE_RECEIPT", "Current-year college fee receipt", true, null)),
                        List.of(new ExclusionWarning(
                                "AICTE_PRAGATI_GIRLS",
                                "Do not claim duplicate tuition-fee reimbursement across state SSP and central schemes."))),

                new ScholarshipRecord(
                        "SSP_KA_BC_FEE_CONCESSION",
                        year,
                        "Backward Classes Post-Matric Fee Concession",
                        "Backward Classes Welfare Dept., Karnataka (SSP)",
                        SourceType.STATE_SSP,
                        "FEE_REIMBURSEMENT",
                        "Partial/full tuition & exam fee concession (varies by category and quota)",
                        10000,
                        50000,
                        ApplicationStatus.OPEN,
                        VerificationStatus.DRAFT,
                        LocalDate.of(2027, 3, 15),
                        "https://ssp.postmatric.karnataka.gov.in",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("domicile", "karnatakaDomicile", RuleOperator.EQ, true,
                                        "Karnataka domicile student", "Domicile & Residency"),
                                new RuleLeaf("category", "socialCategory", RuleOperator.IN,
                                        List.of("CAT_1", "2A", "2B", "3A", "3B"),
                                        "Social category is Cat-1, 2A, 2B, 3A, or 3B", "Category & Status"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 250000,
                                        "Annual family income within illustrative cap (Rs. 2.5L)", "Income & Performance"),
                                new RuleLeaf("quota", "admissionQuota", RuleOperator.IN,
                                        List.of("KCET", "LATERAL_ENTRY", "SNQ"),
                                        "Admitted via KCET, Lateral Entry, or SNQ quota", "Academic"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD readiness)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("CASTE_CERT_RD", "Valid Caste Certificate (RD readiness)", true, "hasCasteCertRd"),
                                new DocumentRequirement("STUDY_CERT", "Study / Bonafide Certificate", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "SSP_KA_VIDYASIRI",
                        year,
                        "Vidyasiri Food & Accommodation Allowance",
                        "Backward Classes Welfare Dept., Karnataka (SSP)",
                        SourceType.STATE_SSP,
                        "HOSTEL_STIPEND",
                        "Monthly food & accommodation stipend for non-hostel-allotted students",
                        12000,
                        15000,
                        ApplicationStatus.OPEN,
                        VerificationStatus.DRAFT,
                        LocalDate.of(2027, 3, 15),
                        "https://ssp.postmatric.karnataka.gov.in",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("domicile", "karnatakaDomicile", RuleOperator.EQ, true,
                                        "Karnataka domicile student", "Domicile & Residency"),
                                new RuleLeaf("category", "socialCategory", RuleOperator.IN,
                                        List.of("CAT_1", "2A", "2B", "3A", "3B"),
                                        "Social category is Cat-1, 2A, 2B, 3A, or 3B", "Category & Status"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 250000,
                                        "Annual family income within illustrative cap (Rs. 2.5L)", "Income & Performance"),
                                new RuleLeaf("residence", "residenceMode", RuleOperator.IN,
                                        List.of("HOSTELLER", "PG"),
                                        "Living away from home (Hosteller or PG)", "Domicile & Residency"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD readiness)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("CASTE_CERT_RD", "Valid Caste Certificate (RD readiness)", true, "hasCasteCertRd"),
                                new DocumentRequirement("HOSTEL_PROOF", "Hostel / PG residence proof", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "SSP_KA_MINORITY_PMS",
                        year,
                        "Minority Welfare Post-Matric Scholarship",
                        "Directorate of Minorities, Karnataka (SSP)",
                        SourceType.STATE_SSP,
                        "TUITION_AND_MAINTENANCE",
                        "Fee reimbursement & maintenance support for notified minority communities",
                        10000,
                        35000,
                        ApplicationStatus.CLOSING_SOON,
                        VerificationStatus.DRAFT,
                        LocalDate.of(2027, 1, 31),
                        "https://ssp.postmatric.karnataka.gov.in",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("domicile", "karnatakaDomicile", RuleOperator.EQ, true,
                                        "Karnataka domicile student", "Domicile & Residency"),
                                new RuleLeaf("minority", "minorityCommunity", RuleOperator.IN,
                                        List.of("MUSLIM", "CHRISTIAN", "SIKH", "BUDDHIST", "JAIN", "PARSI"),
                                        "Belongs to a notified minority community", "Category & Status"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 250000,
                                        "Annual family income within illustrative cap (Rs. 2.5L)", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD readiness)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("MINORITY_DECL", "Self-declaration / minority proof", true, null)),
                        List.of(new ExclusionWarning(
                                "SSP_KA_BC_FEE_CONCESSION",
                                "Confirm with SSP portal whether minority and BC fee-concession schemes are mutually exclusive."))),

                new ScholarshipRecord(
                        "KEA_SNQ_QUOTA_RELIEF",
                        year,
                        "Supernumerary Quota (SNQ) Tuition Fee Waiver",
                        "KEA / DTE Karnataka (Admission Quota)",
                        SourceType.QUOTA_RELIEF,
                        "QUOTA_FEE_WAIVER",
                        "Institutional tuition-fee waiver applied during KCET seat allotment (not a cash payout)",
                        40000,
                        100000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://cetonline.karnataka.gov.in",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("domicile", "karnatakaDomicile", RuleOperator.EQ, true,
                                        "Karnataka domicile student", "Domicile & Residency"),
                                new RuleLeaf("quota", "admissionQuota", RuleOperator.EQ, "SNQ",
                                        "Admitted under SNQ quota", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 800000,
                                        "Annual family income within illustrative SNQ cap (Rs. 8L)", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD readiness)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("KEA_ALLOTMENT", "KEA SNQ allotment order", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "AICTE_PRAGATI_GIRLS",
                        year,
                        "AICTE Pragati Scholarship for Girl Students",
                        "AICTE / National Scholarship Portal (NSP)",
                        SourceType.CENTRAL_NSP_AICTE,
                        "ANNUAL_STIPEND",
                        "Annual grant for eligible female students in AICTE-approved technical degree programs",
                        50000,
                        50000,
                        ApplicationStatus.OPEN,
                        VerificationStatus.DRAFT,
                        LocalDate.of(2027, 2, 15),
                        "https://scholarships.gov.in",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("gender", "gender", RuleOperator.EQ, "FEMALE",
                                        "Female student", "Category & Status"),
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 800000,
                                        "Annual family income within illustrative cap (Rs. 8L)", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD readiness)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("BONAFIDE_CERT", "Institute Bonafide Certificate", true, null),
                                new DocumentRequirement("TWELFTH_MARKSHEET", "12th / Diploma Marks Card", true, null)),
                        List.of(new ExclusionWarning(
                                "SSP_KA_SC_ST_PMS",
                                "Check NSP/SSP guidelines before applying to both central and state tuition schemes."))),

                new ScholarshipRecord(
                        "AICTE_SAKSHAM_PWD",
                        year,
                        "AICTE Saksham Scholarship (PwD Students)",
                        "AICTE / National Scholarship Portal (NSP)",
                        SourceType.CENTRAL_NSP_AICTE,
                        "ANNUAL_STIPEND",
                        "Annual assistance for specially-abled students (40%+ disability) in degree courses",
                        50000,
                        50000,
                        ApplicationStatus.OPEN,
                        VerificationStatus.DRAFT,
                        LocalDate.of(2027, 2, 15),
                        "https://www.aicte-india.org/schemes/students-development-schemes",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("pwd", "pwd", RuleOperator.EQ, true,
                                        "Person with Disability (PwD)", "Category & Status"),
                                new RuleLeaf("pwdPct", "pwdPercentage", RuleOperator.GTE, 40,
                                        "Disability percentage is 40% or higher", "Category & Status"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 800000,
                                        "Annual family income within illustrative cap (Rs. 8L)", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("UDID_CERT", "Disability / UDID Certificate (40%+)", true, null),
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD readiness)", true, "hasIncomeCertRd")),
                        List.of()),

                new ScholarshipRecord(
                        "KA_DEFENCE_WARD_SUPPORT",
                        year,
                        "Defence & Ex-Servicemen Ward Scholarship",
                        "Dept. of Technical Education / Sainik Welfare (Sample)",
                        SourceType.STATE_SSP,
                        "ANNUAL_SUPPORT",
                        "Financial assistance for children of defence / ex-servicemen personnel",
                        10000,
                        25000,
                        ApplicationStatus.OPEN,
                        VerificationStatus.UNVERIFIED,
                        LocalDate.of(2027, 3, 31),
                        "https://ssp.postmatric.karnataka.gov.in",
                        "2026-12-30",
                        "UNVERIFIED — Confirm scheme availability, exact caps, and deadlines on the SSP Karnataka portal.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("domicile", "karnatakaDomicile", RuleOperator.EQ, true,
                                        "Karnataka domicile student", "Domicile & Residency"),
                                new RuleLeaf("defence", "defenceWard", RuleOperator.EQ, true,
                                        "Ward of Defence / Ex-Servicemen personnel", "Category & Status"))),
                        List.of(
                                new DocumentRequirement("SERVICE_CERT", "Defence / Ex-Servicemen ID or certificate", true, null),
                                new DocumentRequirement("BONAFIDE_CERT", "College Bonafide Certificate", true, null)),
                        List.of()),

                // --- Private / Corporate / Foundation Engineering Scholarships ---
                new ScholarshipRecord(
                        "TATA_TRUSTS_MEANS_GRANT",
                        year,
                        "Tata Trusts Means Grant (Individual Education Grants)",
                        "Tata Trusts (Sir Ratan / Navajbai Ratan Tata Trust)",
                        SourceType.PRIVATE_CSR,
                        "FEE_REIMBURSEMENT",
                        "Need-based partial fee reimbursement for recognized Indian college/UG students (no fixed numeric ceiling published)",
                        null,
                        null,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://www.tatatrusts.org/explore-our-work/enabling-human-potential/individual-grants/education-grants",
                        "2026-12-31",
                        "DRAFT — Official portal verified; no fixed award cap or uniform closing date is published. Confirm active intake window on Tata Trusts.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in a recognized B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("noBacklogs", "activeBacklogs", RuleOperator.EQ, 0,
                                        "Passed previous exam without ATKT / active backlogs", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("PREV_MARKSHEET", "Previous academic year marksheet", true, null),
                                new DocumentRequirement("PAID_FEE_RECEIPT", "Current-year paid college fee receipts (reimbursement basis)", true, null),
                                new DocumentRequirement("INCOME_PROOF", "Family income proof (Form 16 / employer letter / Tehsildar cert)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("COLLEGE_VERIFY_LETTER", "Principal-signed college verification letter on letterhead", true, null),
                                new DocumentRequirement("PARENT_CANCELLED_CHEQUE", "Parent cancelled cheque (submitted only on Tata Trusts portal)", true, null)),
                        List.of(new ExclusionWarning(
                                "SSP_KA_SC_ST_PMS",
                                "Tata Trusts Means Grant excludes students whose fees are already covered by a government scheme or another trust."))),

                new ScholarshipRecord(
                        "TATA_CAPITAL_PANKH",
                        year,
                        "Tata Capital Pankh Scholarship Program",
                        "Tata Capital (via Buddy4Study)",
                        SourceType.PRIVATE_CSR,
                        "FEE_REIMBURSEMENT",
                        "Partial academic fee reimbursement for undergraduate/engineering students (up to Rs. 18,000/yr in recent cycles)",
                        null,
                        18000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://www.buddy4study.com/page/tata-capital-pankh-scholarship-program",
                        "2026-12-31",
                        "DRAFT — Official Buddy4Study application page verified; confirm 2026-27 engineering cap and deadline before applying.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in an undergraduate B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 400000,
                                        "Annual family income Rs. 4.0L or less", "Income & Performance"),
                                new RuleLeaf("marks", "twelfthOrDiplomaPercent", RuleOperator.GTE, 60.0,
                                        "Minimum 60% in preceding qualifying exam", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid family income proof", true, "hasIncomeCertRd"),
                                new DocumentRequirement("PREV_MARKSHEET", "Previous academic year marksheet (60%+)", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "Current-year admission / tuition fee receipt", true, null),
                                new DocumentRequirement("BONAFIDE_CERT", "College ID / Bonafide Certificate", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "ADITYA_BIRLA_SCHOLARSHIP_ENGG",
                        year,
                        "Aditya Birla Group Scholarship Programme (Engineering)",
                        "Aditya Birla Group",
                        SourceType.PRIVATE_CSR,
                        "MERIT_GRANT",
                        "Merit scholarship of Rs. 1,50,000/yr for top 20 entrance-rankers at participating IITs and BITS Pilani campuses (Dean-routed)",
                        150000,
                        150000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://www.adityabirlascholars.net/",
                        "2026-12-31",
                        "DRAFT — Official portal verified. Restricted to top-20 JEE Adv/BITSAT rankers at IITs & BITS Pilani via institute Dean nomination; verify cycle deadline.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in B.E. or B.Tech program (IIT / BITS Pilani eligible)", "Academic"),
                                new RuleLeaf("firstYear", "currentSemester", RuleOperator.IN, List.of(1, 2),
                                        "1st-year admitted student (Sem 1 or 2)", "Academic"))),
                        List.of(
                                new DocumentRequirement("DEAN_NOMINATION", "Application routed via institute Dean", true, null),
                                new DocumentRequirement("ENTRANCE_RANK", "JEE Advanced / BITSAT top-20 rank proof", true, null),
                                new DocumentRequirement("LEADERSHIP_DOSSIER", "Extracurricular & leadership achievements summary", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "OPJEMS_ENGG",
                        year,
                        "O.P. Jindal Engineering & Management Scholarship (OPJEMS)",
                        "O.P. Jindal Group",
                        SourceType.PRIVATE_CSR,
                        "MERIT_GRANT",
                        "Merit award of Rs. 80,000/yr for nominated Civil, Electrical, Mechanical, or Metallurgical students at participating premier institutes",
                        80000,
                        80000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://www.opjems.com",
                        "2026-12-31",
                        "DRAFT — Official portal verified. Stream/institute-restricted (Civil/Electrical/Mechanical/Metallurgical at listed institutes); verify participating list and deadline.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("noBacklogs", "activeBacklogs", RuleOperator.EQ, 0,
                                        "Strong academic standing with no active backlogs", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INSTITUTE_NOMINATION", "Topper nomination from participating institute", true, null),
                                new DocumentRequirement("ACADEMIC_TRANSCRIPT", "Previous year GPA / entrance exam scorecard", true, null),
                                new DocumentRequirement("BONAFIDE_CERT", "College Bonafide Certificate", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "SITARAM_JINDAL_FOUNDATION_ENGG",
                        year,
                        "Sitaram Jindal Foundation Scholarship (Engineering)",
                        "Sitaram Jindal Foundation (Bengaluru)",
                        SourceType.PRIVATE_CSR,
                        "ANNUAL_STIPEND",
                        "Rs. 2,000/mo (boys) or Rs. 2,300/mo (girls) plus optional Rs. 1,200/mo hostel aid; salaried cap Rs. 4L (non-salaried Rs. 2.5L)",
                        24000,
                        42000,
                        ApplicationStatus.OPEN,
                        VerificationStatus.DRAFT,
                        null,
                        "https://app.sitaramjindalfoundation.org",
                        "2026-12-31",
                        "DRAFT — Official Bengaluru portal verified. Non-salaried income cap is Rs. 2.5L (salaried Rs. 4L); final-year students generally ineligible; max age 30.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("nonFinalYear", "currentSemester", RuleOperator.IN, List.of(1, 2, 3, 4, 5, 6),
                                        "Not in final year (Sem 1–6 eligible)", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 400000,
                                        "Annual family income within Rs. 4.0L (salaried) / Rs. 2.5L (others)", "Income & Performance"),
                                new RuleGroup("marksByGender", LogicOp.ANY, List.of(
                                        new RuleGroup("girlsMarks", LogicOp.ALL, List.of(
                                                new RuleLeaf("isFemale", "gender", RuleOperator.EQ, "FEMALE",
                                                        "Female candidate threshold", "Category & Status"),
                                                new RuleLeaf("girlsScore", "twelfthOrDiplomaPercent", RuleOperator.GTE, 60.0,
                                                        "Minimum 60% marks for female applicants", "Income & Performance"))),
                                        new RuleGroup("othersMarks", LogicOp.ALL, List.of(
                                                new RuleLeaf("notFemale", "gender", RuleOperator.NEQ, "FEMALE",
                                                        "Male / general candidate threshold", "Category & Status"),
                                                new RuleLeaf("boysScore", "twelfthOrDiplomaPercent", RuleOperator.GTE, 65.0,
                                                        "Minimum 65% marks for male applicants", "Income & Performance"))))))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Income Certificate / salary certificate", true, "hasIncomeCertRd"),
                                new DocumentRequirement("PREV_MARKSHEET", "Last qualifying exam marks card", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "Fee receipt & non-exorbitant fee declaration", true, null),
                                new DocumentRequirement("HOSTEL_CERT", "Hostel Warden certificate (for hostel allowance)", false, null),
                                new DocumentRequirement("PRINCIPAL_VERIFY", "Institutional / Principal verification declaration", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "FFE_ENGG_SCHOLARSHIP",
                        year,
                        "Foundation For Excellence (FFE) Engineering Scholarship",
                        "Foundation For Excellence (FFE)",
                        SourceType.PRIVATE_CSR,
                        "ANNUAL_STIPEND",
                        "Rs. 50,000/yr renewable scholarship for merit-admitted 1st-year B.E./B.Tech students (lateral entry ineligible)",
                        50000,
                        50000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://ffe.org/scholarships/",
                        "2026-12-31",
                        "DRAFT — Official FFE portal verified. Confirm annual KCET/COMEDK/JEE rank cutoffs, partner-track caps (Rs. 4L–6L), and closing date.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Regular B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("firstYear", "currentSemester", RuleOperator.IN, List.of(1, 2),
                                        "1st-year engineering student (Sem 1 or 2)", "Academic"),
                                new RuleLeaf("quota", "admissionQuota", RuleOperator.IN, List.of("KCET", "SNQ", "COMEDK"),
                                        "Admitted via merit entrance / state counselling (non-lateral)", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 400000,
                                        "Gross annual family income Rs. 4.0L or less", "Income & Performance"),
                                new RuleLeaf("marks", "twelfthOrDiplomaPercent", RuleOperator.GTE, 70.0,
                                        "Class 12 / PU score 70% or higher (illustrative cutoff)", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Family income proof (Income Cert / ITR / salary slip)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("TWELFTH_MARKSHEET", "Class 12 / PU marksheet", true, null),
                                new DocumentRequirement("ENTRANCE_RANK", "Entrance exam rank card & seat allotment letter", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "College admission & tuition fee receipt", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "RELIANCE_FOUNDATION_UG",
                        year,
                        "Reliance Foundation Undergraduate Scholarship",
                        "Reliance Foundation",
                        SourceType.PRIVATE_CSR,
                        "MERIT_GRANT",
                        "Up to Rs. 2,00,000 total across degree duration (approx. Rs. 50,000/yr annualized); requires aptitude test",
                        50000,
                        50000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://scholarships.reliancefoundation.org",
                        "2026-12-31",
                        "DRAFT — Official portal verified. Total grant cap is Rs. 2L over full degree (preference < Rs. 2.5L income); verify cycle deadline.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Full-time regular B.E. or B.Tech degree", "Academic"),
                                new RuleLeaf("firstYear", "currentSemester", RuleOperator.IN, List.of(1, 2),
                                        "1st-year undergraduate student (Sem 1 or 2)", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 1500000,
                                        "Household income below Rs. 15L (preference < Rs. 2.5L)", "Income & Performance"),
                                new RuleLeaf("marks", "twelfthOrDiplomaPercent", RuleOperator.GTE, 60.0,
                                        "Passed Class 12 with minimum 60% marks", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("TWELFTH_MARKSHEET", "Class 12 marksheet (60%+)", true, null),
                                new DocumentRequirement("INCOME_CERT_RD", "Household income proof", true, "hasIncomeCertRd"),
                                new DocumentRequirement("BONAFIDE_CERT", "College enrollment / Bonafide Certificate", true, null),
                                new DocumentRequirement("APTITUDE_TEST", "Mandatory Reliance Foundation Aptitude Test", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "KOTAK_KANYA_SCHOLARSHIP",
                        year,
                        "Kotak Kanya Scholarship",
                        "Kotak Education Foundation",
                        SourceType.PRIVATE_CSR,
                        "ANNUAL_STIPEND",
                        "Rs. 1,50,000/yr renewable scholarship for meritorious girl students entering professional degrees at accredited institutes",
                        150000,
                        150000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://www.kotakeducationfoundation.org/",
                        "2026-12-31",
                        "DRAFT — Official KEF portal verified. Requires NIRF/NAAC-accredited institute admission; verify active partner link and cycle closing date.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("gender", "gender", RuleOperator.EQ, "FEMALE",
                                        "Female student", "Category & Status"),
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in B.E. or B.Tech professional degree", "Academic"),
                                new RuleLeaf("firstYear", "currentSemester", RuleOperator.IN, List.of(1, 2),
                                        "1st-year student (Sem 1 or 2)", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 600000,
                                        "Annual family income less than Rs. 6.0L", "Income & Performance"),
                                new RuleLeaf("marks", "twelfthOrDiplomaPercent", RuleOperator.GTE, 75.0,
                                        "Minimum 75% marks / equivalent CGPA in Class 12", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Annual family income proof", true, "hasIncomeCertRd"),
                                new DocumentRequirement("TWELFTH_MARKSHEET", "Class 12 marksheet (75%+)", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "College admission offer & fee receipt (NIRF/NAAC institute)", true, null),
                                new DocumentRequirement("BONAFIDE_CERT", "College Bonafide Certificate", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "INFOSYS_STEM_STARS",
                        year,
                        "Infosys Foundation STEM Stars Scholarship",
                        "Infosys Foundation",
                        SourceType.PRIVATE_CSR,
                        "ANNUAL_STIPEND",
                        "Up to Rs. 1,00,000/yr covering tuition, hostel/mess, and study materials for female STEM students (renewable)",
                        null,
                        100000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://www.infosys.org/infosys-foundation.html",
                        "2026-12-31",
                        "DRAFT — Official Infosys Foundation portal verified. Partner application link, eligible NIRF institute list, and closing date confirmed each cycle.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("gender", "gender", RuleOperator.EQ, "FEMALE",
                                        "Female student", "Category & Status"),
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in B.E. or B.Tech STEM program", "Academic"),
                                new RuleLeaf("yearWindow", "currentSemester", RuleOperator.IN, List.of(1, 2, 3, 4),
                                        "1st or 2nd year undergraduate student (Sem 1–4)", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 800000,
                                        "Annual family income Rs. 8.0L or less", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Government-issued Income Certificate", true, "hasIncomeCertRd"),
                                new DocumentRequirement("TWELFTH_MARKSHEET", "Class 12 marksheet & admission proof", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "Current-year tuition / hostel fee receipt", true, null),
                                new DocumentRequirement("BONAFIDE_CERT", "Institute Bonafide Certificate", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "SIEMENS_SCHOLARSHIP_PROGRAM",
                        year,
                        "Siemens Scholarship Program (Government Engineering)",
                        "Siemens India",
                        SourceType.PRIVATE_CSR,
                        "TUITION_AND_MAINTENANCE",
                        "Full tuition reimbursement plus books, stationery, and hostel allowances for 1st-year govt college engineering students (non-IIT)",
                        50000,
                        120000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://www.ssp-india.co.in/",
                        "2026-12-31",
                        "DRAFT — Official portal verified. Eligible branches (Mech/Prod/Elec/ECE/IT/CS), age <= 20, 60% SSC & PCM; verify allowance cap and deadline.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("collegeType", "collegeType", RuleOperator.EQ, "GOVERNMENT",
                                        "Studying at a Government engineering college (non-IIT)", "Academic"),
                                new RuleLeaf("firstYear", "currentSemester", RuleOperator.IN, List.of(1, 2),
                                        "1st-year engineering student (Sem 1 or 2)", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 200000,
                                        "Annual family income Rs. 2.0L or less", "Income & Performance"),
                                new RuleLeaf("marks", "twelfthOrDiplomaPercent", RuleOperator.GTE, 50.0,
                                        "Min 50% HSC aggregate (60%+ PCM required — verify on portal)", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Annual family income proof", true, "hasIncomeCertRd"),
                                new DocumentRequirement("TENTH_TWELFTH_MARKS", "Class 10 (60%+) & Class 12 PCM (60%+) marksheets", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "Government college admission & fee receipt", true, null),
                                new DocumentRequirement("BONAFIDE_CERT", "College Bonafide Certificate", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "HDFC_PARIVARTAN_ECSS",
                        year,
                        "HDFC Bank Parivartan's ECSS Programme (Engineering)",
                        "HDFC Bank (Parivartan CSR)",
                        SourceType.PRIVATE_CSR,
                        "ANNUAL_STIPEND",
                        "Up to Rs. 50,000/yr for UG engineering students facing personal/family financial crisis (preference for recent crisis)",
                        null,
                        50000,
                        ApplicationStatus.UPCOMING,
                        VerificationStatus.DRAFT,
                        null,
                        "https://www.parivartanecss.com",
                        "2026-12-31",
                        "DRAFT — Official Parivartan ECSS portal verified (processed via Buddy4Study); confirm 2026-27 cycle deadline and crisis-proof criteria.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in undergraduate B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 250000,
                                        "Annual family income Rs. 2.5L or less", "Income & Performance"),
                                new RuleLeaf("marks", "twelfthOrDiplomaPercent", RuleOperator.GTE, 55.0,
                                        "Minimum 55% marks in preceding qualifying exam", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate / salary proof", true, "hasIncomeCertRd"),
                                new DocumentRequirement("PREV_MARKSHEET", "Previous year marksheet (55%+)", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "Current-year admission / fee receipt", true, null),
                                new DocumentRequirement("CRISIS_PROOF", "Proof of family/personal crisis (if applicable)", false, null)),
                        List.of()),

                new ScholarshipRecord(
                        "CSR_KA_ENGG_MERIT",
                        year,
                        "Karnataka Engineering Merit-cum-Means (Vidyasaarathi CSR Directory)",
                        "Protean / Vidyasaarathi Corporate CSR Portal",
                        SourceType.PRIVATE_CSR,
                        "MERIT_GRANT",
                        "Browse corporate-backed B.E./B.Tech merit-cum-means grants listed on the official Vidyasaarathi single-window portal",
                        25000,
                        75000,
                        ApplicationStatus.OPEN,
                        VerificationStatus.UNVERIFIED,
                        null,
                        "https://www.vidyasaarathi.co.in",
                        "2026-12-31",
                        "UNVERIFIED — Illustrative CSR benchmark rule; individual corporate schemes on Vidyasaarathi set their own caps and deadlines.",
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("degree", "degreeType", RuleOperator.IN, List.of("BE", "BTECH"),
                                        "Enrolled in B.E. or B.Tech program", "Academic"),
                                new RuleLeaf("income", "annualFamilyIncomeInr", RuleOperator.LTE, 600000,
                                        "Annual family income within illustrative cap (Rs. 6L)", "Income & Performance"),
                                new RuleLeaf("marks", "twelfthOrDiplomaPercent", RuleOperator.GTE, 75.0,
                                        "12th / Diploma score is 75% or higher", "Income & Performance"),
                                new RuleLeaf("backlogs", "activeBacklogs", RuleOperator.EQ, 0,
                                        "No active backlogs", "Income & Performance"))),
                        List.of(
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD readiness)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("MARKSHEETS", "Latest semester & 12th/Diploma marks cards", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "Tuition fee receipt", true, null)),
                        List.of()));
    }
}
