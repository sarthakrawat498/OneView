import { useEffect, useState } from 'react'
import { getDashboard, getServices } from './api'
import { ServiceCard } from './components/ServiceCard'
import type { DashboardResponse, ServicesResponse } from './types'

export default function App() {
  const [metadata, setMetadata] = useState<ServicesResponse | null>(null)
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null)
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [service, setService] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    getServices(controller.signal)
      .then((result) => {
        setMetadata(result)
        setFrom(result.minimumDate)
        setTo(result.maximumDate)
      })
      .catch((reason: Error) => {
        if (reason.name !== 'AbortError') setError(reason.message)
      })
    return () => controller.abort()
  }, [])

  useEffect(() => {
    if (!from || !to) return
    const controller = new AbortController()
    setLoading(true)
    setError('')
    getDashboard(from, to, service, controller.signal)
      .then(setDashboard)
      .catch((reason: Error) => {
        if (reason.name !== 'AbortError') setError(reason.message)
      })
      .finally(() => setLoading(false))
    return () => controller.abort()
  }, [from, to, service])

  const insight = dashboard?.primaryInsight
  const topReason = insight?.reasons[0]

  return (
    <main>
      <header className="page-header">
        <div>
          <p className="eyebrow">OneView · Operations brief</p>
          <h1>OneView</h1>
          <p className="subtitle">Start with what changed, then decide where to look.</p>
        </div>
        <div className="updated-label" aria-label="Dataset coverage">
          <span>Dataset</span>
          <strong>{metadata ? `${metadata.minimumDate} – ${metadata.maximumDate}` : 'Loading…'}</strong>
        </div>
      </header>

      <section className="filters" aria-label="Dashboard filters">
        <label>
          Service
          <select value={service} onChange={(event) => setService(event.target.value)} disabled={!metadata}>
            <option value="">All eight services</option>
            {metadata?.services.map((item) => <option key={item} value={item}>{item}</option>)}
          </select>
        </label>
        <label>
          From
          <input type="date" value={from} min={metadata?.minimumDate} max={to || metadata?.maximumDate} onChange={(event) => setFrom(event.target.value)} />
        </label>
        <label>
          To
          <input type="date" value={to} min={from || metadata?.minimumDate} max={metadata?.maximumDate} onChange={(event) => setTo(event.target.value)} />
        </label>
        {service && <button className="clear-button" onClick={() => setService('')}>Clear service filter</button>}
      </section>

      {error && <div className="error-banner" role="alert"><strong>Couldn’t load the brief.</strong> {error}</div>}

      {!error && !loading && dashboard && (
        <>
          <section className={`insight ${insight ? 'attention' : 'clear'}`} aria-live="polite">
            <div className="insight-icon" aria-hidden="true">{insight ? '!' : '✓'}</div>
            <div>
              <p className="insight-label">First look</p>
              {insight && topReason ? (
                <>
                  <h2>{insight.service} needs attention</h2>
                  <p>{topReason.message}. Review the card below before choosing an investigation.</p>
                </>
              ) : (
                <>
                  <h2>No material deterioration detected</h2>
                  <p>The selected services are stable or improving against their preceding comparison window.</p>
                </>
              )}
            </div>
          </section>

          <div className="section-heading">
            <div>
              <p className="eyebrow">Latest comparison window</p>
              <h2>{dashboard.services.length === 1 ? 'Service brief' : 'Service overview'}</h2>
            </div>
            <span>{dashboard.services.length} {dashboard.services.length === 1 ? 'service' : 'services'}</span>
          </div>

          <section className="card-grid" aria-label="Service status cards">
            {dashboard.services.map((card) => (
              <ServiceCard key={card.service} card={card} onSelect={setService} />
            ))}
          </section>

          <details className="quality-panel">
            <summary>
              <span>Data quality</span>
              <span>{dashboard.dataQuality.issueCount} handled issues · {dashboard.dataQuality.acceptedRecords} accepted records</span>
            </summary>
            <div className="quality-content">
              <p>Issues are handled field-by-field where safe. Ambiguous records are quarantined; they are never guessed or silently rewritten.</p>
              <ul>
                {dashboard.dataQuality.issues.map((issue, index) => (
                  <li key={`${issue.code}-${issue.date}-${index}`}>
                    <strong>{issue.date} · {issue.service}</strong>
                    <span>{issue.message} ({issue.action.toLowerCase().replace('_', ' ')})</span>
                  </li>
                ))}
              </ul>
            </div>
          </details>
        </>
      )}

      {loading && <section className="loading" aria-label="Loading operations brief"><span /><span /><span /></section>}
    </main>
  )
}

