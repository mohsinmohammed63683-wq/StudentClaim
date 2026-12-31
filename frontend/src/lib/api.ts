const API_BASE_URL = 'https://studentclaim-1.onrender.com/api/v1';
export interface HealthResponse {
  status: string;
  service: string;
  timestamp: string;
}

export interface AuthUser {
  id: string;
  fullName: string;
  email: string;
  onboardingComplete: boolean;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  password: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface StudentProfile {
  userId: string;
  degreeType: string | null;
  branch: string | null;
  currentSemester: number | null;
  collegeType: string | null;
  admissionQuota: string | null;
  karnatakaDomicile: boolean | null;
  karnatakaStudyYears: number | null;
  district: string | null;
  residencyType: string | null;
  residenceMode: string | null;
  socialCategory: string | null;
  minorityCommunity: string | null;
  gender: string | null;
  pwd: boolean | null;
  pwdPercentage: number | null;
  defenceWard: boolean | null;
  hkRegion: boolean | null;
  annualFamilyIncomeInr: number | null;
  rationCardType: string | null;
  hasIncomeCertRd: boolean | null;
  hasCasteCertRd: boolean | null;
  twelfthOrDiplomaPercent: number | null;
  currentCgpa: number | null;
  activeBacklogs: number | null;
  consentAccepted: boolean | null;
  complete: boolean;
  wizardStepCompleted: number;
  profileVersion: number;
  updatedAt: string | null;
}

export type ProfileDraftPayload = Partial<
  Omit<StudentProfile, 'userId' | 'complete' | 'profileVersion' | 'updatedAt'>
>;

export type ProfileSubmitPayload = Omit<
  StudentProfile,
  'userId' | 'complete' | 'wizardStepCompleted' | 'profileVersion' | 'updatedAt'
>;

export type MatchBucket = 'ELIGIBLE' | 'NEEDS_VERIFICATION' | 'NOT_ELIGIBLE';

export type VerificationStatus = 'VERIFIED' | 'DRAFT' | 'UNVERIFIED';

export type SourceType = 'STATE_SSP' | 'QUOTA_RELIEF' | 'CENTRAL_NSP_AICTE' | 'PRIVATE_CSR';

export interface EvaluatedRule {
  id: string;
  field: string;
  label: string;
  wizardSection: string;
  detail: string;
}

export interface DocumentReadiness {
  documentCode: string;
  label: string;
  mandatory: boolean;
  ready: boolean | null;
}

export interface ExclusionWarning {
  conflictingCode: string;
  reason: string;
}

export interface MatchResult {
  scholarshipCode: string;
  name: string;
  providerName: string;
  sourceType: SourceType;
  benefitType: string;
  benefitSummary: string;
  estimatedAmountMinInr: number | null;
  estimatedAmountMaxInr: number | null;
  applicationStatus: 'OPEN' | 'CLOSING_SOON' | 'UPCOMING' | 'CLOSED';
  verificationStatus?: VerificationStatus;
  applicationCloseDate: string | null;
  officialUrl?: string | null;
  officialPortalUrl?: string | null;
  lastVerifiedAt: string;
  sampleNote: string;
  status: MatchBucket;
  rankScore: number;
  passedRules: EvaluatedRule[];
  failedRules: EvaluatedRule[];
  missingFields: EvaluatedRule[];
  documentReadiness: DocumentReadiness[];
  exclusionWarnings: ExclusionWarning[];
}

export interface ScholarshipSummary {
  code: string;
  academicYear: string;
  name: string;
  providerName: string;
  sourceType: SourceType;
  benefitType: string;
  benefitSummary: string;
  estimatedAmountMinInr?: number | null;
  estimatedAmountMaxInr?: number | null;
  applicationStatus: 'OPEN' | 'CLOSING_SOON' | 'UPCOMING' | 'CLOSED';
  verificationStatus?: VerificationStatus;
  applicationCloseDate: string | null;
  officialUrl?: string | null;
  officialPortalUrl?: string | null;
  lastVerifiedAt?: string;
  sampleNote: string;
}

export interface RuleLeafNode {
  id: string;
  field: string;
  operator: string;
  value: unknown;
  label: string;
  wizardSection: string;
}

export interface RuleGroupNode {
  id: string;
  op: 'ALL' | 'ANY' | 'NOT';
  rules: RuleNode[];
}

export type RuleNode = RuleLeafNode | RuleGroupNode;

export interface DocumentRequirement {
  documentCode: string;
  label: string;
  mandatory: boolean;
  readinessField: string | null;
}

export interface ScholarshipDetail {
  code: string;
  academicYear: string;
  name: string;
  providerName: string;
  sourceType: SourceType;
  benefitType: string;
  benefitSummary: string;
  estimatedAmountMinInr: number | null;
  estimatedAmountMaxInr: number | null;
  applicationStatus: 'OPEN' | 'CLOSING_SOON' | 'UPCOMING' | 'CLOSED';
  verificationStatus?: VerificationStatus;
  applicationCloseDate: string | null;
  officialUrl?: string | null;
  officialPortalUrl?: string | null;
  lastVerifiedAt: string;
  sampleNote: string;
  ruleTree: RuleNode;
  documents: DocumentRequirement[];
  exclusions: ExclusionWarning[];
}

export interface MatchesResponse {
  academicYear: string;
  profileComplete: boolean;
  profileVersion: number;
  evaluatedAt: string;
  eligible: MatchResult[];
  needsVerification: MatchResult[];
  notEligible: MatchResult[];
}

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

async function requestJson<T>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    credentials: 'include',
    ...init,
    headers: {
      Accept: 'application/json',
      ...(init.body ? { 'Content-Type': 'application/json' } : {}),
      ...init.headers,
    },
  });

  if (!response.ok) {
    let code = 'REQUEST_FAILED';
    let message = `Request failed with status ${response.status}`;
    try {
      const data = (await response.json()) as {
        error?: { code?: string; message?: string };
      };
      if (data.error?.code) code = data.error.code;
      if (data.error?.message) message = data.error.message;
    } catch {
      // Keep default error message when response body is not JSON.
    }
    throw new ApiError(response.status, code, message);
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export function fetchBackendHealth(): Promise<HealthResponse> {
  return requestJson<HealthResponse>('/health');
}

export function registerStudent(payload: RegisterRequest): Promise<AuthUser> {
  return requestJson<AuthUser>('/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function loginStudent(payload: LoginRequest): Promise<AuthUser> {
  return requestJson<AuthUser>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function logoutStudent(): Promise<void> {
  return requestJson<void>('/auth/logout', { method: 'POST' });
}

export function fetchCurrentUser(): Promise<AuthUser> {
  return requestJson<AuthUser>('/auth/me');
}

export function fetchProfile(): Promise<StudentProfile> {
  return requestJson<StudentProfile>('/profile');
}

export function saveProfileDraft(payload: ProfileDraftPayload): Promise<StudentProfile> {
  return requestJson<StudentProfile>('/profile/draft', {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function submitProfile(payload: ProfileSubmitPayload): Promise<StudentProfile> {
  return requestJson<StudentProfile>('/profile', {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function fetchMatches(): Promise<MatchesResponse> {
  return requestJson<MatchesResponse>('/matches');
}

export function recomputeMatches(): Promise<MatchesResponse> {
  return requestJson<MatchesResponse>('/matches/recompute', { method: 'POST' });
}

export function fetchScholarships(): Promise<ScholarshipSummary[]> {
  return requestJson<ScholarshipSummary[]>('/scholarships');
}

export function fetchScholarshipDetail(code: string): Promise<ScholarshipDetail> {
  return requestJson<ScholarshipDetail>(`/scholarships/${encodeURIComponent(code)}`);
}
