import { useEffect, useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import {
  ApiError,
  fetchProfile,
  saveProfileDraft,
  submitProfile,
  type ProfileDraftPayload,
  type ProfileSubmitPayload,
  type StudentProfile,
} from '../../lib/api';
import { useAuth } from '../auth/AuthContext';

const STEP_LABELS = [
  'Academic',
  'Domicile & Residency',
  'Category & Status',
  'Income & Performance',
] as const;

const KARNATAKA_DISTRICTS = [
  'Bagalkot',
  'Ballari',
  'Belagavi',
  'Bengaluru Rural',
  'Bengaluru Urban',
  'Bidar',
  'Chamarajanagar',
  'Chikkaballapur',
  'Chikkamagaluru',
  'Chitradurga',
  'Dakshina Kannada',
  'Davanagere',
  'Dharwad',
  'Gadag',
  'Hassan',
  'Haveri',
  'Kalaburagi',
  'Kodagu',
  'Kolar',
  'Koppal',
  'Mandya',
  'Mysuru',
  'Raichur',
  'Ramanagara',
  'Shivamogga',
  'Tumakuru',
  'Udupi',
  'Uttara Kannada',
  'Vijayanagara',
  'Vijayapura',
  'Yadgir',
  'Other / Outside Karnataka',
];

interface WizardFormState {
  degreeType: string;
  branch: string;
  currentSemester: string;
  collegeType: string;
  admissionQuota: string;
  karnatakaDomicile: boolean;
  karnatakaStudyYears: string;
  district: string;
  residencyType: string;
  residenceMode: string;
  socialCategory: string;
  minorityCommunity: string;
  gender: string;
  pwd: boolean;
  pwdPercentage: string;
  defenceWard: boolean;
  hkRegion: boolean;
  annualFamilyIncomeInr: string;
  rationCardType: string;
  hasIncomeCertRd: boolean;
  hasCasteCertRd: boolean;
  twelfthOrDiplomaPercent: string;
  currentCgpa: string;
  activeBacklogs: string;
  consentAccepted: boolean;
}

const INITIAL_FORM: WizardFormState = {
  degreeType: '',
  branch: '',
  currentSemester: '',
  collegeType: '',
  admissionQuota: '',
  karnatakaDomicile: true,
  karnatakaStudyYears: '',
  district: '',
  residencyType: '',
  residenceMode: '',
  socialCategory: '',
  minorityCommunity: 'NONE',
  gender: '',
  pwd: false,
  pwdPercentage: '',
  defenceWard: false,
  hkRegion: false,
  annualFamilyIncomeInr: '',
  rationCardType: '',
  hasIncomeCertRd: false,
  hasCasteCertRd: false,
  twelfthOrDiplomaPercent: '',
  currentCgpa: '',
  activeBacklogs: '',
  consentAccepted: false,
};

function profileToForm(profile: StudentProfile): WizardFormState {
  return {
    degreeType: profile.degreeType ?? '',
    branch: profile.branch ?? '',
    currentSemester: profile.currentSemester != null ? String(profile.currentSemester) : '',
    collegeType: profile.collegeType ?? '',
    admissionQuota: profile.admissionQuota ?? '',
    karnatakaDomicile: profile.karnatakaDomicile ?? true,
    karnatakaStudyYears:
      profile.karnatakaStudyYears != null ? String(profile.karnatakaStudyYears) : '',
    district: profile.district ?? '',
    residencyType: profile.residencyType ?? '',
    residenceMode: profile.residenceMode ?? '',
    socialCategory: profile.socialCategory ?? '',
    minorityCommunity: profile.minorityCommunity ?? 'NONE',
    gender: profile.gender ?? '',
    pwd: profile.pwd ?? false,
    pwdPercentage: profile.pwdPercentage != null ? String(profile.pwdPercentage) : '',
    defenceWard: profile.defenceWard ?? false,
    hkRegion: profile.hkRegion ?? false,
    annualFamilyIncomeInr:
      profile.annualFamilyIncomeInr != null ? String(profile.annualFamilyIncomeInr) : '',
    rationCardType: profile.rationCardType ?? '',
    hasIncomeCertRd: profile.hasIncomeCertRd ?? false,
    hasCasteCertRd: profile.hasCasteCertRd ?? false,
    twelfthOrDiplomaPercent:
      profile.twelfthOrDiplomaPercent != null ? String(profile.twelfthOrDiplomaPercent) : '',
    currentCgpa: profile.currentCgpa != null ? String(profile.currentCgpa) : '',
    activeBacklogs: profile.activeBacklogs != null ? String(profile.activeBacklogs) : '',
    consentAccepted: profile.consentAccepted ?? false,
  };
}

function parseOptionalInt(value: string): number | null {
  if (!value.trim()) return null;
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) ? parsed : null;
}

function parseOptionalFloat(value: string): number | null {
  if (!value.trim()) return null;
  const parsed = Number.parseFloat(value);
  return Number.isFinite(parsed) ? parsed : null;
}

export function OnboardingPage() {
  const { user, loading: authLoading, setUser } = useAuth();
  const navigate = useNavigate();

  const [step, setStep] = useState(0);
  const [form, setForm] = useState<WizardFormState>(INITIAL_FORM);
  const [loadingProfile, setLoadingProfile] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    if (!user) return;
    let active = true;
    fetchProfile()
      .then((profile) => {
        if (!active) return;
        setForm(profileToForm(profile));
        if (!profile.complete && profile.wizardStepCompleted > 0 && profile.wizardStepCompleted < 4) {
          setStep(profile.wizardStepCompleted);
        }
      })
      .catch(() => {
        if (active) setError('Could not load saved profile draft.');
      })
      .finally(() => {
        if (active) setLoadingProfile(false);
      });
    return () => {
      active = false;
    };
  }, [user]);

  if (!authLoading && !user) {
    return <Navigate to="/login" replace />;
  }

  function update<K extends keyof WizardFormState>(field: K, value: WizardFormState[K]) {
    setForm((prev) => ({ ...prev, [field]: value }));
    setError(null);
    setNotice(null);
  }

  function buildStepDraft(stepIndex: number): ProfileDraftPayload {
    const wizardStepCompleted = stepIndex + 1;
    if (stepIndex === 0) {
      return {
        degreeType: form.degreeType || null,
        branch: form.branch.trim() || null,
        currentSemester: parseOptionalInt(form.currentSemester),
        collegeType: form.collegeType || null,
        admissionQuota: form.admissionQuota || null,
        wizardStepCompleted,
      };
    }
    if (stepIndex === 1) {
      return {
        karnatakaDomicile: form.karnatakaDomicile,
        karnatakaStudyYears: parseOptionalInt(form.karnatakaStudyYears),
        district: form.district || null,
        residencyType: form.residencyType || null,
        residenceMode: form.residenceMode || null,
        wizardStepCompleted,
      };
    }
    if (stepIndex === 2) {
      return {
        socialCategory: form.socialCategory || null,
        minorityCommunity: form.minorityCommunity || 'NONE',
        gender: form.gender || null,
        pwd: form.pwd,
        pwdPercentage: form.pwd ? parseOptionalInt(form.pwdPercentage) : null,
        defenceWard: form.defenceWard,
        hkRegion: form.hkRegion,
        wizardStepCompleted,
      };
    }
    return {
      annualFamilyIncomeInr: parseOptionalInt(form.annualFamilyIncomeInr),
      rationCardType: form.rationCardType || null,
      hasIncomeCertRd: form.hasIncomeCertRd,
      hasCasteCertRd: form.hasCasteCertRd,
      twelfthOrDiplomaPercent: parseOptionalFloat(form.twelfthOrDiplomaPercent),
      currentCgpa: parseOptionalFloat(form.currentCgpa),
      activeBacklogs: parseOptionalInt(form.activeBacklogs),
      consentAccepted: form.consentAccepted,
      wizardStepCompleted,
    };
  }

  function validateStep(stepIndex: number): string | null {
    if (stepIndex === 0) {
      if (!form.degreeType || !form.branch.trim() || !form.currentSemester || !form.collegeType || !form.admissionQuota) {
        return 'Please complete all academic fields before continuing.';
      }
      const sem = parseOptionalInt(form.currentSemester);
      if (sem == null || sem < 1 || sem > 8) {
        return 'Current semester must be between 1 and 8.';
      }
    }
    if (stepIndex === 1) {
      if (!form.district || !form.residencyType || !form.residenceMode) {
        return 'Please select your district, urban/rural status, and residence mode.';
      }
    }
    if (stepIndex === 2) {
      if (!form.socialCategory || !form.gender) {
        return 'Please select your social category and gender.';
      }
      if (form.pwd && form.pwdPercentage.trim()) {
        const pct = parseOptionalInt(form.pwdPercentage);
        if (pct == null || pct < 0 || pct > 100) {
          return 'PwD percentage must be between 0 and 100.';
        }
      }
    }
    if (stepIndex === 3) {
      if (form.annualFamilyIncomeInr.trim() === '' || !form.rationCardType) {
        return 'Please enter your annual family income and ration card type.';
      }
      const income = parseOptionalInt(form.annualFamilyIncomeInr);
      if (income == null || income < 0) {
        return 'Annual family income must be a non-negative number.';
      }
      if (!form.consentAccepted) {
        return 'Please accept the privacy notice to finish onboarding.';
      }
    }
    return null;
  }

  async function handleNext() {
    const validationError = validateStep(step);
    if (validationError) {
      setError(validationError);
      return;
    }

    setSaving(true);
    setError(null);
    setNotice(null);
    try {
      await saveProfileDraft(buildStepDraft(step));
      setStep((prev) => Math.min(prev + 1, STEP_LABELS.length - 1));
      setNotice('Draft saved.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to save draft.');
    } finally {
      setSaving(false);
    }
  }

  async function handleSubmit() {
    for (let i = 0; i < STEP_LABELS.length; i++) {
      const validationError = validateStep(i);
      if (validationError) {
        setStep(i);
        setError(validationError);
        return;
      }
    }

    const payload: ProfileSubmitPayload = {
      degreeType: form.degreeType,
      branch: form.branch.trim(),
      currentSemester: parseOptionalInt(form.currentSemester),
      collegeType: form.collegeType,
      admissionQuota: form.admissionQuota,
      karnatakaDomicile: form.karnatakaDomicile,
      karnatakaStudyYears: parseOptionalInt(form.karnatakaStudyYears),
      district: form.district,
      residencyType: form.residencyType,
      residenceMode: form.residenceMode,
      socialCategory: form.socialCategory,
      minorityCommunity: form.minorityCommunity || 'NONE',
      gender: form.gender,
      pwd: form.pwd,
      pwdPercentage: form.pwd ? parseOptionalInt(form.pwdPercentage) : null,
      defenceWard: form.defenceWard,
      hkRegion: form.hkRegion,
      annualFamilyIncomeInr: parseOptionalInt(form.annualFamilyIncomeInr),
      rationCardType: form.rationCardType,
      hasIncomeCertRd: form.hasIncomeCertRd,
      hasCasteCertRd: form.hasCasteCertRd,
      twelfthOrDiplomaPercent: parseOptionalFloat(form.twelfthOrDiplomaPercent),
      currentCgpa: parseOptionalFloat(form.currentCgpa),
      activeBacklogs: parseOptionalInt(form.activeBacklogs),
      consentAccepted: form.consentAccepted,
    };

    setSaving(true);
    setError(null);
    try {
      await submitProfile(payload);
      if (user) {
        setUser({ ...user, onboardingComplete: true });
      }
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to submit profile.');
    } finally {
      setSaving(false);
    }
  }

  if (authLoading || loadingProfile) {
    return (
      <main className="page wizard-page">
        <div className="card">
          <p className="muted">Loading onboarding profile…</p>
        </div>
      </main>
    );
  }

  return (
    <main className="page wizard-page">
      <div className="card wizard-card">
        <div className="header-bar">
          <div className="header">
            <span className="badge">Step 2 of 3</span>
            <h1>Student Onboarding</h1>
            <p className="muted">
              Complete your Karnataka B.E./B.Tech profile to prepare scholarship matching.
            </p>
          </div>
          <Link to="/dashboard" className="btn btn-secondary">
            Dashboard
          </Link>
        </div>

        <ol className="stepper" aria-label="Onboarding steps">
          {STEP_LABELS.map((label, idx) => (
            <li
              key={label}
              className={`stepper-item ${idx === step ? 'stepper-active' : ''} ${idx < step ? 'stepper-done' : ''}`}
            >
              <button
                type="button"
                className="stepper-btn"
                onClick={() => {
                  setStep(idx);
                  setError(null);
                  setNotice(null);
                }}
              >
                <span className="stepper-num">{idx + 1}</span>
                <span>{label}</span>
              </button>
            </li>
          ))}
        </ol>

        <div className="wizard-body">
          {step === 0 && (
            <div className="form-grid">
              <label className="field">
                <span>Degree *</span>
                <select
                  value={form.degreeType}
                  onChange={(e) => update('degreeType', e.target.value)}
                >
                  <option value="">Select degree</option>
                  <option value="BE">B.E.</option>
                  <option value="BTECH">B.Tech</option>
                </select>
              </label>

              <label className="field">
                <span>Branch *</span>
                <input
                  type="text"
                  value={form.branch}
                  onChange={(e) => update('branch', e.target.value)}
                  placeholder="e.g., CSE, ECE, ME"
                  maxLength={80}
                />
              </label>

              <label className="field">
                <span>Current Semester *</span>
                <select
                  value={form.currentSemester}
                  onChange={(e) => update('currentSemester', e.target.value)}
                >
                  <option value="">Select semester</option>
                  {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
                    <option key={sem} value={String(sem)}>
                      Semester {sem}
                    </option>
                  ))}
                </select>
              </label>

              <label className="field">
                <span>College Type *</span>
                <select
                  value={form.collegeType}
                  onChange={(e) => update('collegeType', e.target.value)}
                >
                  <option value="">Select college type</option>
                  <option value="GOVERNMENT">Government</option>
                  <option value="AIDED">Aided</option>
                  <option value="PRIVATE_UNAIDED">Private Unaided</option>
                  <option value="AUTONOMOUS">Autonomous</option>
                </select>
              </label>

              <label className="field field-full">
                <span>Admission Quota *</span>
                <select
                  value={form.admissionQuota}
                  onChange={(e) => update('admissionQuota', e.target.value)}
                >
                  <option value="">Select quota</option>
                  <option value="KCET">KCET (Government Quota)</option>
                  <option value="SNQ">SNQ (Supernumerary Quota)</option>
                  <option value="COMEDK">COMEDK</option>
                  <option value="LATERAL_ENTRY">Lateral Entry (Diploma)</option>
                  <option value="MANAGEMENT">Management Quota</option>
                </select>
              </label>
            </div>
          )}

          {step === 1 && (
            <div className="form-grid">
              <label className="checkbox-field field-full">
                <input
                  type="checkbox"
                  checked={form.karnatakaDomicile}
                  onChange={(e) => update('karnatakaDomicile', e.target.checked)}
                />
                <span>I am a Karnataka domicile student</span>
              </label>

              <label className="field">
                <span>Years Studied in Karnataka</span>
                <input
                  type="number"
                  min={0}
                  max={20}
                  value={form.karnatakaStudyYears}
                  onChange={(e) => update('karnatakaStudyYears', e.target.value)}
                  placeholder="e.g., 10"
                />
              </label>

              <label className="field">
                <span>District *</span>
                <select
                  value={form.district}
                  onChange={(e) => update('district', e.target.value)}
                >
                  <option value="">Select district</option>
                  {KARNATAKA_DISTRICTS.map((dist) => (
                    <option key={dist} value={dist}>
                      {dist}
                    </option>
                  ))}
                </select>
              </label>

              <label className="field">
                <span>Residency Type *</span>
                <select
                  value={form.residencyType}
                  onChange={(e) => update('residencyType', e.target.value)}
                >
                  <option value="">Select area</option>
                  <option value="URBAN">Urban</option>
                  <option value="RURAL">Rural</option>
                </select>
              </label>

              <label className="field">
                <span>Residence Mode *</span>
                <select
                  value={form.residenceMode}
                  onChange={(e) => update('residenceMode', e.target.value)}
                >
                  <option value="">Select mode</option>
                  <option value="HOSTELLER">Hosteller</option>
                  <option value="DAY_SCHOLAR">Day Scholar</option>
                  <option value="PG">PG / Private Rental</option>
                </select>
              </label>
            </div>
          )}

          {step === 2 && (
            <div className="form-grid">
              <label className="field">
                <span>Social Category *</span>
                <select
                  value={form.socialCategory}
                  onChange={(e) => update('socialCategory', e.target.value)}
                >
                  <option value="">Select category</option>
                  <option value="GM">General Merit (GM)</option>
                  <option value="SC">SC</option>
                  <option value="ST">ST</option>
                  <option value="CAT_1">Category-1</option>
                  <option value="2A">2A</option>
                  <option value="2B">2B</option>
                  <option value="3A">3A</option>
                  <option value="3B">3B</option>
                </select>
              </label>

              <label className="field">
                <span>Minority Community</span>
                <select
                  value={form.minorityCommunity}
                  onChange={(e) => update('minorityCommunity', e.target.value)}
                >
                  <option value="NONE">None / Not applicable</option>
                  <option value="MUSLIM">Muslim</option>
                  <option value="CHRISTIAN">Christian</option>
                  <option value="SIKH">Sikh</option>
                  <option value="BUDDHIST">Buddhist</option>
                  <option value="JAIN">Jain</option>
                  <option value="PARSI">Parsi</option>
                </select>
              </label>

              <label className="field">
                <span>Gender *</span>
                <select
                  value={form.gender}
                  onChange={(e) => update('gender', e.target.value)}
                >
                  <option value="">Select gender</option>
                  <option value="FEMALE">Female</option>
                  <option value="MALE">Male</option>
                  <option value="OTHER">Other</option>
                  <option value="PREFER_NOT_TO_SAY">Prefer not to say</option>
                </select>
              </label>

              {form.pwd && (
                <label className="field">
                  <span>PwD Percentage (%)</span>
                  <input
                    type="number"
                    min={0}
                    max={100}
                    value={form.pwdPercentage}
                    onChange={(e) => update('pwdPercentage', e.target.value)}
                    placeholder="e.g., 40"
                  />
                </label>
              )}

              <label className="checkbox-field field-full">
                <input
                  type="checkbox"
                  checked={form.pwd}
                  onChange={(e) => update('pwd', e.target.checked)}
                />
                <span>Person with Disability (PwD)</span>
              </label>

              <label className="checkbox-field field-full">
                <input
                  type="checkbox"
                  checked={form.defenceWard}
                  onChange={(e) => update('defenceWard', e.target.checked)}
                />
                <span>Ward of Defence / Ex-Servicemen personnel</span>
              </label>

              <label className="checkbox-field field-full">
                <input
                  type="checkbox"
                  checked={form.hkRegion}
                  onChange={(e) => update('hkRegion', e.target.checked)}
                />
                <span>Kalyana-Karnataka (Article 371J) eligible</span>
              </label>
            </div>
          )}

          {step === 3 && (
            <div className="form-grid">
              <label className="field">
                <span>Annual Family Income (INR) *</span>
                <input
                  type="number"
                  min={0}
                  step={1000}
                  value={form.annualFamilyIncomeInr}
                  onChange={(e) => update('annualFamilyIncomeInr', e.target.value)}
                  placeholder="e.g., 200000"
                />
              </label>

              <label className="field">
                <span>Ration Card Type *</span>
                <select
                  value={form.rationCardType}
                  onChange={(e) => update('rationCardType', e.target.value)}
                >
                  <option value="">Select ration card</option>
                  <option value="BPL">BPL</option>
                  <option value="ANTYODAYA">Antyodaya</option>
                  <option value="APL">APL</option>
                  <option value="NONE">None</option>
                </select>
              </label>

              <label className="field">
                <span>12th / Diploma % (optional)</span>
                <input
                  type="number"
                  min={0}
                  max={100}
                  step={0.1}
                  value={form.twelfthOrDiplomaPercent}
                  onChange={(e) => update('twelfthOrDiplomaPercent', e.target.value)}
                  placeholder="e.g., 85.5"
                />
              </label>

              <label className="field">
                <span>Current CGPA (optional)</span>
                <input
                  type="number"
                  min={0}
                  max={10}
                  step={0.01}
                  value={form.currentCgpa}
                  onChange={(e) => update('currentCgpa', e.target.value)}
                  placeholder="e.g., 8.2"
                />
              </label>

              <label className="field">
                <span>Active Backlogs (optional)</span>
                <input
                  type="number"
                  min={0}
                  max={50}
                  value={form.activeBacklogs}
                  onChange={(e) => update('activeBacklogs', e.target.value)}
                  placeholder="e.g., 0"
                />
              </label>

              <div className="field-full checkbox-group">
                <label className="checkbox-field">
                  <input
                    type="checkbox"
                    checked={form.hasIncomeCertRd}
                    onChange={(e) => update('hasIncomeCertRd', e.target.checked)}
                  />
                  <span>I have a valid Income Certificate (RD number ready)</span>
                </label>

                <label className="checkbox-field">
                  <input
                    type="checkbox"
                    checked={form.hasCasteCertRd}
                    onChange={(e) => update('hasCasteCertRd', e.target.checked)}
                  />
                  <span>I have a valid Caste Certificate (RD number ready)</span>
                </label>
              </div>

              <label className="checkbox-field consent-box field-full">
                <input
                  type="checkbox"
                  checked={form.consentAccepted}
                  onChange={(e) => update('consentAccepted', e.target.checked)}
                />
                <span>
                  I consent to storing these details solely for scholarship eligibility matching.
                  No Aadhaar numbers, bank details, or document PDFs are collected.
                </span>
              </label>
            </div>
          )}
        </div>

        {error && (
          <div className="alert-error" role="alert">
            {error}
          </div>
        )}
        {notice && !error && (
          <div className="alert-notice" role="status">
            {notice}
          </div>
        )}

        <div className="wizard-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => {
              setStep((prev) => Math.max(prev - 1, 0));
              setError(null);
              setNotice(null);
            }}
            disabled={step === 0 || saving}
          >
            Back
          </button>

          {step < STEP_LABELS.length - 1 ? (
            <button type="button" className="btn btn-primary" onClick={handleNext} disabled={saving}>
              {saving ? 'Saving…' : 'Save & Next'}
            </button>
          ) : (
            <button
              type="button"
              className="btn btn-primary"
              onClick={handleSubmit}
              disabled={saving}
            >
              {saving ? 'Submitting…' : 'Complete Onboarding'}
            </button>
          )}
        </div>

        <p className="auth-note">
          Dev mode: profiles are stored in memory and reset when the backend restarts.
        </p>
      </div>
    </main>
  );
}
