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
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Sample Karnataka B.E./B.Tech scholarship catalog with illustrative eligibility rules.
 * Verify exact income caps, benefit amounts, and deadlines on official portals before production use.
 */
@Service
public class ScholarshipCatalogService {

    private static final String SAMPLE_DISCLAIMER =
            "Sample eligibility rule — verify final caps, amounts, and deadlines on the official portal.";

    private final String academicYear;
    private final List<ScholarshipRecord> catalog;

    public ScholarshipCatalogService(
            @Value("${studentclaim.academic-year:2026-27}") String academicYear) {
        this.academicYear = academicYear;
        this.catalog = buildSampleCatalog(academicYear);
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public List<ScholarshipRecord> getAllScholarships() {
        return catalog;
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
                        s.applicationStatus(),
                        s.applicationCloseDate() != null ? s.applicationCloseDate().toString() : null,
                        s.officialPortalUrl(),
                        s.sampleNote()))
                .toList();
    }

    private static List<ScholarshipRecord> buildSampleCatalog(String year) {
        return List.of(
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
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("CASTE_CERT_RD", "Valid Caste Certificate (RD)", true, "hasCasteCertRd"),
                                new DocumentRequirement("NPCI_AADHAAR", "Aadhaar-seeded (NPCI) bank account", true, null),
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
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("CASTE_CERT_RD", "Valid Caste Certificate (RD)", true, "hasCasteCertRd"),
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
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("CASTE_CERT_RD", "Valid Caste Certificate (RD)", true, "hasCasteCertRd"),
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
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD)", true, "hasIncomeCertRd"),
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
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD)", true, "hasIncomeCertRd"),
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
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD)", true, "hasIncomeCertRd"),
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
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD)", true, "hasIncomeCertRd")),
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
                        LocalDate.of(2027, 3, 31),
                        "https://ssp.postmatric.karnataka.gov.in",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
                        new RuleGroup("root", LogicOp.ALL, List.of(
                                new RuleLeaf("domicile", "karnatakaDomicile", RuleOperator.EQ, true,
                                        "Karnataka domicile student", "Domicile & Residency"),
                                new RuleLeaf("defence", "defenceWard", RuleOperator.EQ, true,
                                        "Ward of Defence / Ex-Servicemen personnel", "Category & Status"))),
                        List.of(
                                new DocumentRequirement("SERVICE_CERT", "Defence / Ex-Servicemen ID or certificate", true, null),
                                new DocumentRequirement("BONAFIDE_CERT", "College Bonafide Certificate", true, null)),
                        List.of()),

                new ScholarshipRecord(
                        "CSR_KA_ENGG_MERIT",
                        year,
                        "Karnataka Engineering Merit-cum-Means (CSR Sample)",
                        "Corporate CSR / Foundation Partner (Illustrative)",
                        SourceType.PRIVATE_CSR,
                        "MERIT_GRANT",
                        "Merit grant for B.E./B.Tech students with strong academic record and financial need",
                        25000,
                        75000,
                        ApplicationStatus.CLOSING_SOON,
                        LocalDate.of(2027, 1, 25),
                        "https://scholarships.gov.in",
                        "2026-12-30",
                        SAMPLE_DISCLAIMER,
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
                                new DocumentRequirement("INCOME_CERT_RD", "Valid Income Certificate (RD)", true, "hasIncomeCertRd"),
                                new DocumentRequirement("MARKSHEETS", "Latest semester & 12th/Diploma marks cards", true, null),
                                new DocumentRequirement("FEE_RECEIPT", "Tuition fee receipt", true, null)),
                        List.of()));
    }
}
