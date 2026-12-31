import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ApiError,
  fetchBackendHealth,
  fetchMatches,
  fetchScholarshipDetail,
  fetchScholarships,
  recomputeMatches,
  type HealthResponse,
  type MatchesResponse,
  type MatchResult,
  type RuleNode,
  type ScholarshipDetail,
  type ScholarshipSummary,
  type SourceType,
  type VerificationStatus,
} from '../../lib/api';
import { useAuth } from '../auth/AuthContext';

type ApiState =
  | { kind: 'checking' }
  | { kind: 'up'; data: HealthResponse }
  | { kind: 'offline' };

type SourceFilter = 'ALL' | SourceType;

interface DetailSelection {
  code: string;
  match?: MatchResult;
  summary?: ScholarshipSummary;
}

const SOURCE_LABELS: Record<SourceType, string> = {
  STATE_SSP: 'SSP / State',
  QUOTA_RELIEF: 'Quota Relief',
  CENTRAL_NSP_AICTE: 'AICTE / NSP',
  PRIVATE_CSR: 'Private / CSR',
};

const SOURCE_FILTER_OPTIONS: { value: SourceFilter; label: string }[] = [
  { value: 'ALL', label: 'All sources' },
  { value: 'PRIVATE_CSR', label: 'Private / CSR' },
  { value: 'STATE_SSP', label: 'SSP / State' },
  { value: 'CENTRAL_NSP_AICTE', label: 'AICTE / NSP' },
  { value: 'QUOTA_RELIEF', label: 'Quota Relief' },
];

const APP_STATUS_LABELS: Record<MatchResult['applicationStatus'], string> = {
  OPEN: 'Open',
  CLOSING_SOON: 'Closing soon',
  UPCOMING: 'Upcoming',
  CLOSED: 'Closed',
};

const VERIFICATION_META: Record<
  VerificationStatus,
  { label: string; className: string }
> = {
  VERIFIED: { label: 'Verified', className: 'tag-verified' },
  DRAFT: { label: 'DRAFT · Verify caps/deadline', className: 'tag-draft' },
  UNVERIFIED: { label: 'UNVERIFIED', className: 'tag-unverified' },
};

function formatBenefitRange(
  min: number | null | undefined,
  max: number | null | undefined,
): string {
  if (min == null && max == null) {
    return 'Need-based (no fixed cap)';
  }
  const fmt = (n: number) => `₹${n.toLocaleString('en-IN')}`;
  if (min != null && max != null && min !== max) {
    return `${fmt(min)} – ${fmt(max)} / yr (est.)`;
  }
  if (min == null && max != null) {
    return `Up to ${fmt(max)} / yr (est.)`;
  }
  return `${fmt((min ?? max) as number)} / yr (est.)`;
}

function getSafeOfficialUrl(
  record: { officialUrl?: string | null; officialPortalUrl?: string | null },
): string | null {
  const candidate = (record.officialUrl ?? record.officialPortalUrl ?? '').trim();
  if (!candidate) return null;
  try {
    const parsed = new URL(candidate);
    if (parsed.protocol === 'https:' || parsed.protocol === 'http:') {
      return parsed.toString();
    }
    return null;
  } catch {
    return null;
  }
}

function getUrlHostLabel(url: string): string {
  try {
    return new URL(url).hostname.replace(/^www\./, '');
  } catch {
    return 'official site';
  }
}

function resolveVerificationStatus(status?: VerificationStatus): VerificationStatus {
  return status ?? 'UNVERIFIED';
}

function isRuleGroup(node: RuleNode): node is Extract<RuleNode, { op: string }> {
  return 'op' in node && Array.isArray(node.rules);
}

function RuleTreeList({ node }: { node: RuleNode }) {
  if (isRuleGroup(node)) {
    const heading =
      node.op === 'ALL'
        ? 'All of these must hold:'
        : node.op === 'ANY'
          ? 'At least one of these must hold:'
          : 'Must NOT match:';
    return (
      <div className="rule-tree-group">
        <div className="rule-tree-op">{heading}</div>
        <ul className="rule-tree-list">
          {node.rules.map((child) => (
            <li key={child.id}>
              <RuleTreeList node={child} />
            </li>
          ))}
        </ul>
      </div>
    );
  }

  return (
    <span className="rule-tree-leaf">
      <strong>{node.label}</strong>
      <span className="muted"> ({node.wizardSection})</span>
    </span>
  );
}

function OfficialPortalLink({
  record,
  label = 'Official portal',
  className = 'step-link',
}: {
  record: { officialUrl?: string | null; officialPortalUrl?: string | null };
  label?: string;
  className?: string;
}) {
  const safeUrl = getSafeOfficialUrl(record);
  if (!safeUrl) {
    return <span className="muted small-text">Official URL pending verification</span>;
  }
  const host = getUrlHostLabel(safeUrl);
  return (
    <a
      href={safeUrl}
      target="_blank"
      rel="noopener noreferrer"
      className={className}
      title={safeUrl}
    >
      {label} ({host}) ↗
    </a>
  );
}

function MatchCard({
  match,
  onOpenDetails,
}: {
  match: MatchResult;
  onOpenDetails: (selection: DetailSelection) => void;
}) {
  const benefitRange = formatBenefitRange(match.estimatedAmountMinInr, match.estimatedAmountMaxInr);
  const verification = VERIFICATION_META[resolveVerificationStatus(match.verificationStatus)];

  return (
    <article className="match-card">
      <div className="match-top">
        <div>
          <div className="tag-row">
            <span
              className={`tag ${
                match.sourceType === 'PRIVATE_CSR' ? 'tag-private' : 'tag-source'
              }`}
            >
              {SOURCE_LABELS[match.sourceType]}
            </span>
            <span
              className={`tag ${
                match.applicationStatus === 'CLOSING_SOON' ? 'tag-warn' : 'tag-neutral'
              }`}
            >
              {APP_STATUS_LABELS[match.applicationStatus]}
              {match.applicationCloseDate
                ? ` · Due ${match.applicationCloseDate}`
                : ' · Confirm deadline'}
            </span>
            <span className={`tag ${verification.className}`}>{verification.label}</span>
          </div>
          <h4 className="match-title">{match.name}</h4>
          <p className="muted match-provider">{match.providerName}</p>
        </div>
        <div className="match-amount">{benefitRange}</div>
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
        <div className="card-actions">
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => onOpenDetails({ code: match.scholarshipCode, match })}
          >
            View details
          </button>
          <OfficialPortalLink record={match} label="Apply / Official" className="card-ext-link" />
        </div>
      </div>
    </article>
  );
}

function CatalogCard({
  item,
  onOpenDetails,
}: {
  item: ScholarshipSummary;
  onOpenDetails: (selection: DetailSelection) => void;
}) {
  const verification = VERIFICATION_META[resolveVerificationStatus(item.verificationStatus)];
  const benefitRange = formatBenefitRange(item.estimatedAmountMinInr, item.estimatedAmountMaxInr);

  return (
    <article className="match-card">
      <div className="match-top">
        <div>
          <div className="tag-row">
            <span
              className={`tag ${
                item.sourceType === 'PRIVATE_CSR' ? 'tag-private' : 'tag-source'
              }`}
            >
              {SOURCE_LABELS[item.sourceType]}
            </span>
            <span
              className={`tag ${
                item.applicationStatus === 'CLOSING_SOON' ? 'tag-warn' : 'tag-neutral'
              }`}
            >
              {APP_STATUS_LABELS[item.applicationStatus]}
              {item.applicationCloseDate
                ? ` · Due ${item.applicationCloseDate}`
                : ' · Confirm deadline'}
            </span>
            <span className={`tag ${verification.className}`}>{verification.label}</span>
          </div>
          <h4 className="match-title">{item.name}</h4>
          <p className="muted match-provider">{item.providerName}</p>
        </div>
        <div className="match-amount">{benefitRange}</div>
      </div>

      <p className="match-summary">{item.benefitSummary}</p>

      <div className="match-footer">
        <span className="sample-note">{item.sampleNote}</span>
        <div className="card-actions">
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => onOpenDetails({ code: item.code, summary: item })}
          >
            View details
          </button>
          <OfficialPortalLink record={item} label="Apply / Official" className="card-ext-link" />
        </div>
      </div>
    </article>
  );
}

function ScholarshipDetailModal({
  selection,
  onClose,
}: {
  selection: DetailSelection;
  onClose: () => void;
}) {
  const [detail, setDetail] = useState<ScholarshipDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [detailError, setDetailError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setDetailError(null);
    fetchScholarshipDetail(selection.code)
      .then((data) => {
        if (active) setDetail(data);
      })
      .catch(() => {
        if (active) {
          setDetailError('Full rule details could not be loaded; showing available summary.');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [selection.code]);

  useEffect(() => {
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        onClose();
      }
    }
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [onClose]);

  const base = detail ?? selection.match ?? selection.summary;
  if (!base) return null;

  const verification = VERIFICATION_META[resolveVerificationStatus(base.verificationStatus)];
  const benefitRange = formatBenefitRange(base.estimatedAmountMinInr, base.estimatedAmountMaxInr);
  const safeOfficialUrl = getSafeOfficialUrl(base);

  const documents = selection.match?.documentReadiness ?? null;
  const rawDocs = detail?.documents ?? null;
  const exclusions = selection.match?.exclusionWarnings ?? detail?.exclusions ?? [];

  return (
    <div
      className="modal-backdrop"
      role="presentation"
      onClick={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div
        className="modal-panel"
        role="dialog"
        aria-modal="true"
        aria-labelledby="scholarship-detail-title"
      >
        <div className="modal-header">
          <div>
            <div className="tag-row">
              <span
                className={`tag ${
                  base.sourceType === 'PRIVATE_CSR' ? 'tag-private' : 'tag-source'
                }`}
              >
                {SOURCE_LABELS[base.sourceType]}
              </span>
              <span
                className={`tag ${
                  base.applicationStatus === 'CLOSING_SOON' ? 'tag-warn' : 'tag-neutral'
                }`}
              >
                {APP_STATUS_LABELS[base.applicationStatus]}
                {base.applicationCloseDate
                  ? ` · Due ${base.applicationCloseDate}`
                  : ' · Deadline TBC'}
              </span>
              <span className={`tag ${verification.className}`}>{verification.label}</span>
            </div>
            <h2 id="scholarship-detail-title" className="modal-title">
              {base.name}
            </h2>
            <p className="muted small-text">{base.providerName}</p>
          </div>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={onClose}
            aria-label="Close scholarship details"
          >
            Close
          </button>
        </div>

        <div className="modal-body">
          <div className="detail-meta-grid">
            <div className="detail-meta-item">
              <span className="detail-meta-label">Estimated benefit</span>
              <strong>{benefitRange}</strong>
            </div>
            <div className="detail-meta-item">
              <span className="detail-meta-label">Last verified</span>
              <strong>{base.lastVerifiedAt ?? 'Pending'}</strong>
            </div>
            <div className="detail-meta-item">
              <span className="detail-meta-label">Official destination</span>
              <strong>
                {safeOfficialUrl ? getUrlHostLabel(safeOfficialUrl) : 'Pending verification'}
              </strong>
            </div>
          </div>

          <p className="match-summary">{base.benefitSummary}</p>

          <div className="detail-note-box">
            <strong>Status & Verification:</strong> {base.sampleNote}
          </div>

          {selection.match && (
            <section className="detail-section">
              <h3>Your Deterministic Eligibility Breakdown</h3>
              {selection.match.passedRules.length > 0 && (
                <ul className="reason-list reason-pass">
                  {selection.match.passedRules.map((rule) => (
                    <li key={rule.id}>
                      <strong>✓ {rule.label}</strong> — {rule.detail}
                    </li>
                  ))}
                </ul>
              )}
              {selection.match.missingFields.length > 0 && (
                <ul className="reason-list reason-missing">
                  {selection.match.missingFields.map((rule) => (
                    <li key={rule.id}>
                      <strong>? {rule.label}</strong> — {rule.detail}{' '}
                      <Link to="/onboarding" className="inline-link" onClick={onClose}>
                        Update profile
                      </Link>
                    </li>
                  ))}
                </ul>
              )}
              {selection.match.failedRules.length > 0 && (
                <ul className="reason-list reason-fail">
                  {selection.match.failedRules.map((rule) => (
                    <li key={rule.id}>
                      <strong>✕ {rule.label}</strong> — {rule.detail}
                    </li>
                  ))}
                </ul>
              )}
            </section>
          )}

          <section className="detail-section">
            <h3>Eligibility Criteria</h3>
            {loading && <p className="muted small-text">Loading full eligibility rule tree…</p>}
            {!loading && detailError && <p className="muted small-text">{detailError}</p>}
            {!loading && detail?.ruleTree && <RuleTreeList node={detail.ruleTree} />}
          </section>

          <section className="detail-section">
            <h3>Document Requirements</h3>
            {documents && documents.length > 0 ? (
              <ul className="detail-doc-list">
                {documents.map((doc) => (
                  <li key={doc.documentCode}>
                    <span
                      className={`doc-pill ${
                        doc.ready === true ? 'doc-ready' : doc.ready === false ? 'doc-missing' : ''
                      }`}
                    >
                      {doc.ready === true ? '✓ Ready' : doc.ready === false ? '! Missing' : 'Check'}
                    </span>{' '}
                    <span>{doc.label}</span>
                    {!doc.mandatory && <span className="muted small-text"> (Optional)</span>}
                  </li>
                ))}
              </ul>
            ) : rawDocs && rawDocs.length > 0 ? (
              <ul className="detail-doc-list">
                {rawDocs.map((doc) => (
                  <li key={doc.documentCode}>
                    <span className="doc-pill">{doc.mandatory ? 'Required' : 'Optional'}</span>{' '}
                    <span>{doc.label}</span>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="muted small-text">Confirm required documents on the official portal.</p>
            )}
            <p className="privacy-reminder">
              Privacy reminder: StudentClaim never stores Aadhaar numbers, PAN, bank account
              details, or uploaded document PDFs. Submit sensitive documents only on the official
              portal below.
            </p>
          </section>

          {exclusions.length > 0 && (
            <section className="detail-section">
              <h3>Mutual-Exclusivity / Stacking Notes</h3>
              {exclusions.map((warning) => (
                <div key={warning.conflictingCode} className="exclusion-note">
                  {warning.reason}
                </div>
              ))}
            </section>
          )}
        </div>

        <div className="modal-footer">
          {safeOfficialUrl ? (
            <a
              href={safeOfficialUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="btn btn-primary"
            >
              Open official portal ({getUrlHostLabel(safeOfficialUrl)}) ↗
            </a>
          ) : (
            <span className="muted small-text">Official URL pending verification</span>
          )}
          <button type="button" className="btn btn-secondary" onClick={onClose}>
            Done
          </button>
        </div>
      </div>
    </div>
  );
}

export function DashboardPage() {
  const { user, loading: authLoading, logout } = useAuth();
  const [apiState, setApiState] = useState<ApiState>({ kind: 'checking' });
  const [matches, setMatches] = useState<MatchesResponse | null>(null);
  const [catalog, setCatalog] = useState<ScholarshipSummary[]>([]);
  const [catalogLoading, setCatalogLoading] = useState(true);
  const [catalogError, setCatalogError] = useState<string | null>(null);
  const [loadingMatches, setLoadingMatches] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [matchError, setMatchError] = useState<string | null>(null);
  const [showNotEligible, setShowNotEligible] = useState(false);
  const [sourceFilter, setSourceFilter] = useState<SourceFilter>('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedDetail, setSelectedDetail] = useState<DetailSelection | null>(null);

  useEffect(() => {
    let active = true;
    fetchBackendHealth()
      .then((data) => {
        if (active) setApiState({ kind: 'up', data });
      })
      .catch(() => {
        if (active) setApiState({ kind: 'offline' });
      });

    fetchScholarships()
      .then((items) => {
        if (active) setCatalog(items);
      })
      .catch(() => {
        if (active) setCatalogError('Unable to load scholarship directory.');
      })
      .finally(() => {
        if (active) setCatalogLoading(false);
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

  const normalizedQuery = searchQuery.trim().toLowerCase();

  const matchesFilter = useCallback(
    (item: { name: string; providerName: string; benefitSummary: string; sourceType: SourceType }) => {
      if (sourceFilter !== 'ALL' && item.sourceType !== sourceFilter) {
        return false;
      }
      if (!normalizedQuery) return true;
      return (
        item.name.toLowerCase().includes(normalizedQuery) ||
        item.providerName.toLowerCase().includes(normalizedQuery) ||
        item.benefitSummary.toLowerCase().includes(normalizedQuery)
      );
    },
    [sourceFilter, normalizedQuery],
  );

  const filteredEligible = useMemo(
    () => (matches ? matches.eligible.filter(matchesFilter) : []),
    [matches, matchesFilter],
  );
  const filteredVerify = useMemo(
    () => (matches ? matches.needsVerification.filter(matchesFilter) : []),
    [matches, matchesFilter],
  );
  const filteredNotEligible = useMemo(
    () => (matches ? matches.notEligible.filter(matchesFilter) : []),
    [matches, matchesFilter],
  );
  const filteredCatalog = useMemo(
    () => catalog.filter(matchesFilter),
    [catalog, matchesFilter],
  );

  return (
    <main className="page">
      <div className="card">
        <div className="header-bar">
          <div className="header">
            <span className="badge">StudentClaim Portal</span>
            <h1>Scholarship Dashboard</h1>
            <p className="muted">
              Karnataka B.E. / B.Tech scholarship discovery and explainable eligibility matching
              across State SSP, Quota Relief, AICTE/NSP, and Private/Corporate CSR programs.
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
                : `${catalog.length} Karnataka engineering schemes available to browse below.`}
            </p>
          </article>
        </section>

        <section className="filter-bar" aria-label="Filter scholarships">
          <div className="filter-chips" role="group" aria-label="Source filter">
            {SOURCE_FILTER_OPTIONS.map((option) => (
              <button
                key={option.value}
                type="button"
                className={`filter-chip ${sourceFilter === option.value ? 'filter-chip-active' : ''}`}
                onClick={() => setSourceFilter(option.value)}
              >
                {option.label}
              </button>
            ))}
          </div>
          <input
            type="search"
            className="filter-search"
            placeholder="Search provider or scheme (e.g. Tata, Jindal, Kotak)…"
            value={searchQuery}
            onChange={(event) => setSearchQuery(event.target.value)}
            aria-label="Search scholarships"
          />
        </section>

        {user && (
          <section className="matches-section" aria-label="Scholarship match results">
            <div className="matches-toolbar">
              <div>
                <h2 className="section-title">Your Scholarship Matches</h2>
                {matches && (
                  <p className="muted small-text">
                    Academic year {matches.academicYear} · Profile v{matches.profileVersion}
                    {!matches.profileComplete &&
                      ' · Incomplete profile (some schemes need verification)'}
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
                    <span className="summary-count">{filteredEligible.length}</span>
                    <span>Eligible</span>
                  </div>
                  <div className="summary-tile summary-verify">
                    <span className="summary-count">{filteredVerify.length}</span>
                    <span>Needs Verification</span>
                  </div>
                  <div className="summary-tile summary-not">
                    <span className="summary-count">{filteredNotEligible.length}</span>
                    <span>Not Eligible</span>
                  </div>
                </div>

                <div className="match-group">
                  <h3 className="group-heading group-eligible">
                    Eligible ({filteredEligible.length})
                  </h3>
                  {filteredEligible.length === 0 ? (
                    <p className="muted small-text">
                      No schemes matched the current filter yet. Complete missing profile fields or
                      review Needs Verification below.
                    </p>
                  ) : (
                    <div className="match-list">
                      {filteredEligible.map((m) => (
                        <MatchCard
                          key={m.scholarshipCode}
                          match={m}
                          onOpenDetails={setSelectedDetail}
                        />
                      ))}
                    </div>
                  )}
                </div>

                <div className="match-group">
                  <h3 className="group-heading group-verify">
                    Needs Verification ({filteredVerify.length})
                  </h3>
                  {filteredVerify.length === 0 ? (
                    <p className="muted small-text">
                      No schemes in Needs Verification for the current filter.
                    </p>
                  ) : (
                    <div className="match-list">
                      {filteredVerify.map((m) => (
                        <MatchCard
                          key={m.scholarshipCode}
                          match={m}
                          onOpenDetails={setSelectedDetail}
                        />
                      ))}
                    </div>
                  )}
                </div>

                <div className="match-group">
                  <div className="group-header-row">
                    <h3 className="group-heading group-not">
                      Not Eligible ({filteredNotEligible.length})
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
                      {filteredNotEligible.map((m) => (
                        <MatchCard
                          key={m.scholarshipCode}
                          match={m}
                          onOpenDetails={setSelectedDetail}
                        />
                      ))}
                    </div>
                  )}
                </div>
              </>
            )}
          </section>
        )}

        {!user && (
          <section className="matches-section" aria-label="Scholarship directory">
            <div className="matches-toolbar">
              <div>
                <h2 className="section-title">Scholarship Catalog ({filteredCatalog.length})</h2>
                <p className="muted small-text">
                  Every scheme links directly to its own official application URL. Sign in to run
                  deterministic eligibility matching against your profile.
                </p>
              </div>
              <Link to="/login" className="btn btn-primary btn-sm">
                Sign in to match
              </Link>
            </div>

            {catalogError && (
              <div className="alert-error" role="alert">
                {catalogError}
              </div>
            )}
            {catalogLoading && <p className="muted">Loading scholarship catalog…</p>}
            {!catalogLoading && filteredCatalog.length === 0 && !catalogError && (
              <p className="muted small-text">No scholarships match your current filter.</p>
            )}
            {!catalogLoading && filteredCatalog.length > 0 && (
              <div className="match-list">
                {filteredCatalog.map((item) => (
                  <CatalogCard
                    key={item.code}
                    item={item}
                    onOpenDetails={setSelectedDetail}
                  />
                ))}
              </div>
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

      {selectedDetail && (
        <ScholarshipDetailModal
          selection={selectedDetail}
          onClose={() => setSelectedDetail(null)}
        />
      )}
    </main>
  );
}
