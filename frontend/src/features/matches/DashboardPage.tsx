import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ApiError,
  fetchBackendHealth,
  fetchMatches,
  recomputeMatches,
  type HealthResponse,
  type MatchesResponse,
  type MatchResult,
} from '../../lib/api';
import { useAuth } from '../auth/AuthContext';

type ApiState =
  | { kind: 'checking' }
  | { kind: 'up'; data: HealthResponse }
  | { kind: 'offline' };

const SOURCE_LABELS: Record<MatchResult['sourceType'], string> = {
  STATE_SSP: 'SSP / State',
  QUOTA_RELIEF: 'Quota Relief',
  CENTRAL_NSP_AICTE: 'AICTE / NSP',
  PRIVATE_CSR: 'Private / CSR',
};

const APP_STATUS_LABELS: Record<MatchResult['applicationStatus'], string> = {
  OPEN: 'Open',
  CLOSING_SOON: 'Closing soon',
  UPCOMING: 'Upcoming',
  CLOSED: 'Closed',
};

function formatBenefitRange(min: number | null, max: number | null): string | null {
  if (min == null && max == null) return null;
  const fmt = (n: number) => `₹${n.toLocaleString('en-IN')}`;
  if (min != null && max != null && min !== max) {
    return `${fmt(min)} – ${fmt(max)} / yr (est.)`;
  }
  return `${fmt((min ?? max) as number)} / yr (est.)`;
}

function MatchCard({ match }: { match: MatchResult }) {
  const benefitRange = formatBenefitRange(match.estimatedAmountMinInr, match.estimatedAmountMaxInr);

  return (
    <article className="match-card">
      <div className="match-top">
        <div>
          <div className="tag-row">
            <span className="tag tag-source">{SOURCE_LABELS[match.sourceType]}</span>
            <span
              className={`tag ${
                match.applicationStatus === 'CLOSING_SOON' ? 'tag-warn' : 'tag-neutral'
              }`}
            >
              {APP_STATUS_LABELS[match.applicationStatus]}
              {match.applicationCloseDate ? ` · Due ${match.applicationCloseDate}` : ''}
            </span>
          </div>
          <h4 className="match-title">{match.name}</h4>
          <p className="muted match-provider">{match.providerName}</p>
        </div>
        {benefitRange && <div className="match-amount">{benefitRange}</div>}
      </div>

      <p className="match-summary">{match.benefitSummary}</p>

      {match.passedRules.length > 0 && (
        <ul className="reason-list reason-pass">
          {match.passedRules.map((rule) => (
            <li key={rule.id}>
              <strong>✓ {rule.label}</strong> — {rule.detail}
            </li>
          ))}
        </ul>
      )}

      {match.missingFields.length > 0 && (
        <ul className="reason-list reason-missing">
          {match.missingFields.map((rule) => (
            <li key={rule.id}>
              <strong>? {rule.label}</strong> — {rule.detail}{' '}
              <Link to="/onboarding" className="inline-link">
                Update profile
              </Link>
            </li>
          ))}
        </ul>
      )}

      {match.failedRules.length > 0 && (
        <ul className="reason-list reason-fail">
          {match.failedRules.map((rule) => (
            <li key={rule.id}>
              <strong>✕ {rule.label}</strong> — {rule.detail}
            </li>
          ))}
        </ul>
      )}

      {match.documentReadiness.length > 0 && (
        <div className="doc-row">
          <span className="doc-heading">Documents:</span>
          {match.documentReadiness.map((doc) => (
            <span
              key={doc.documentCode}
              className={`doc-pill ${
                doc.ready === true ? 'doc-ready' : doc.ready === false ? 'doc-missing' : ''
              }`}
            >
              {doc.ready === true ? '✓ ' : doc.ready === false ? '! ' : ''}
              {doc.label}
            </span>
          ))}
        </div>
      )}

      {match.exclusionWarnings.map((warning) => (
        <div key={warning.conflictingCode} className="exclusion-note">
          Note: {warning.reason}
        </div>
      ))}

      <div className="match-footer">
        <span className="sample-note">{match.sampleNote}</span>
        <a
          href={match.officialPortalUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="step-link"
        >
          Official portal ↗
        </a>
      </div>
    </article>
  );
}

export function DashboardPage() {
  const { user, loading: authLoading, logout } = useAuth();
  const [apiState, setApiState] = useState<ApiState>({ kind: 'checking' });
  const [matches, setMatches] = useState<MatchesResponse | null>(null);
  const [loadingMatches, setLoadingMatches] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [matchError, setMatchError] = useState<string | null>(null);
  const [showNotEligible, setShowNotEligible] = useState(false);

  useEffect(() => {
    let active = true;
    fetchBackendHealth()
      .then((data) => {
        if (active) setApiState({ kind: 'up', data });
      })
      .catch(() => {
        if (active) setApiState({ kind: 'offline' });
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!user) {
      setMatches(null);
      return;
    }
    let active = true;
    setLoadingMatches(true);
    setMatchError(null);
    fetchMatches()
      .then((data) => {
        if (active) setMatches(data);
      })
      .catch((err) => {
        if (active) {
          setMatchError(
            err instanceof ApiError ? err.message : 'Unable to load scholarship matches.',
          );
        }
      })
      .finally(() => {
        if (active) setLoadingMatches(false);
      });
    return () => {
      active = false;
    };
  }, [user]);

  const handleRefresh = useCallback(async () => {
    if (!user) return;
    setRefreshing(true);
    setMatchError(null);
    try {
      const updated = await recomputeMatches();
      setMatches(updated);
    } catch (err) {
      setMatchError(
        err instanceof ApiError ? err.message : 'Unable to refresh scholarship matches.',
      );
    } finally {
      setRefreshing(false);
    }
  }, [user]);

  return (
    <main className="page">
      <div className="card">
        <div className="header-bar">
          <div className="header">
            <span className="badge">StudentClaim Portal</span>
            <h1>Scholarship Dashboard</h1>
            <p className="muted">
              Karnataka B.E. / B.Tech scholarship discovery and explainable eligibility matching.
            </p>
          </div>
          <div className="header-actions">
            {!authLoading && user ? (
              <div className="user-chip">
                <span>
                  <strong>{user.fullName}</strong> ({user.email})
                </span>
                <button type="button" className="btn btn-secondary" onClick={logout}>
                  Log out
                </button>
              </div>
            ) : (
              <Link to="/login" className="btn btn-primary">
                Login / Register
              </Link>
            )}
          </div>
        </div>

        <section className="steps" aria-label="3-step scholarship flow">
          <article className="step">
            <div className="step-num">Step 1</div>
            <h2>Login / Register</h2>
            <p>
              {user
                ? `Signed in as ${user.email}.`
                : 'Create a student account or sign in to continue.'}
            </p>
            {!user && (
              <Link to="/login" className="step-link">
                Go to Login / Register →
              </Link>
            )}
          </article>
          <article className="step">
            <div className="step-num">Step 2</div>
            <h2>Onboarding Wizard</h2>
            <p>
              {user?.onboardingComplete
                ? 'Profile completed. Update anytime and refresh matches.'
                : 'Academic, domicile, category, and income profile sections.'}
            </p>
            {user && (
              <Link to="/onboarding" className="step-link">
                {user.onboardingComplete ? 'Edit profile →' : 'Start onboarding →'}
              </Link>
            )}
          </article>
          <article className="step">
            <div className="step-num">Step 3</div>
            <h2>Scholarship Matches</h2>
            <p>
              {matches
                ? `${matches.eligible.length} eligible, ${matches.needsVerification.length} need verification.`
                : 'Grouped into Eligible, Needs Verification, and Not Eligible.'}
            </p>
          </article>
        </section>

        {user && (
          <section className="matches-section" aria-label="Scholarship match results">
            <div className="matches-toolbar">
              <div>
                <h2 className="section-title">Your Scholarship Matches</h2>
                {matches && (
                  <p className="muted small-text">
                    Academic year {matches.academicYear} · Profile v{matches.profileVersion}
                    {!matches.profileComplete && ' · Incomplete profile (some schemes need verification)'}
                  </p>
                )}
              </div>
              <div className="toolbar-actions">
                <Link to="/onboarding" className="btn btn-secondary">
                  Edit Profile
                </Link>
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={handleRefresh}
                  disabled={refreshing || loadingMatches}
                >
                  {refreshing ? 'Refreshing…' : 'Refresh Matches'}
                </button>
              </div>
            </div>

            {!matches?.profileComplete && !loadingMatches && (
              <div className="info-banner">
                Complete your <Link to="/onboarding">Onboarding Wizard</Link> to move items out of
                <strong> Needs Verification</strong>.
              </div>
            )}

            {matchError && (
              <div className="alert-error" role="alert">
                {matchError}
              </div>
            )}

            {loadingMatches && !matches && <p className="muted">Evaluating scholarships…</p>}

            {matches && (
              <>
                <div className="summary-grid">
                  <div className="summary-tile summary-eligible">
                    <span className="summary-count">{matches.eligible.length}</span>
                    <span>Eligible</span>
                  </div>
                  <div className="summary-tile summary-verify">
                    <span className="summary-count">{matches.needsVerification.length}</span>
                    <span>Needs Verification</span>
                  </div>
                  <div className="summary-tile summary-not">
                    <span className="summary-count">{matches.notEligible.length}</span>
                    <span>Not Eligible</span>
                  </div>
                </div>

                <div className="match-group">
                  <h3 className="group-heading group-eligible">
                    Eligible ({matches.eligible.length})
                  </h3>
                  {matches.eligible.length === 0 ? (
                    <p className="muted small-text">
                      No schemes fully matched yet. Complete missing profile fields or review Needs
                      Verification below.
                    </p>
                  ) : (
                    <div className="match-list">
                      {matches.eligible.map((m) => (
                        <MatchCard key={m.scholarshipCode} match={m} />
                      ))}
                    </div>
                  )}
                </div>

                <div className="match-group">
                  <h3 className="group-heading group-verify">
                    Needs Verification ({matches.needsVerification.length})
                  </h3>
                  {matches.needsVerification.length === 0 ? (
                    <p className="muted small-text">
                      All schemes have enough profile data for a clear decision.
                    </p>
                  ) : (
                    <div className="match-list">
                      {matches.needsVerification.map((m) => (
                        <MatchCard key={m.scholarshipCode} match={m} />
                      ))}
                    </div>
                  )}
                </div>

                <div className="match-group">
                  <div className="group-header-row">
                    <h3 className="group-heading group-not">
                      Not Eligible ({matches.notEligible.length})
                    </h3>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => setShowNotEligible((prev) => !prev)}
                    >
                      {showNotEligible ? 'Hide' : 'Show reasons'}
                    </button>
                  </div>
                  {showNotEligible && (
                    <div className="match-list">
                      {matches.notEligible.map((m) => (
                        <MatchCard key={m.scholarshipCode} match={m} />
                      ))}
                    </div>
                  )}
                </div>
              </>
            )}
          </section>
        )}

        <div className="status-row">
          <span className="muted">
            Backend API health (<code>/api/v1/health</code>)
          </span>
          {apiState.kind === 'checking' && (
            <span className="status-pill status-down">Checking…</span>
          )}
          {apiState.kind === 'up' && (
            <span className="status-pill status-up">
              {apiState.data.status} ({apiState.data.service})
            </span>
          )}
          {apiState.kind === 'offline' && (
            <span className="status-pill status-down">Offline (start backend on :4000)</span>
          )}
        </div>
      </div>
    </main>
  );
}
