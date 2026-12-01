import type { ServiceCardData, TrendStatus } from '../types'

const statusLabels: Record<TrendStatus, string> = {
  NEEDS_ATTENTION: 'Needs attention',
  IMPROVING: 'Improving',
  STABLE: 'Stable',
  INSUFFICIENT_DATA: 'Insufficient data',
}

const number = new Intl.NumberFormat('en-US')

function formatMetric(value: number | null, suffix: string, digits = 2) {
  if (value === null || value === undefined) return 'Unknown'
  return `${value.toLocaleString('en-US', { maximumFractionDigits: digits })}${suffix}`
}

function comparison(card: ServiceCardData, metric: string) {
  return card.reasons.find((reason) => reason.metric === metric)
}

function Direction({ value, baseline }: { value: ReturnType<typeof comparison>; baseline: string }) {
  const change = !value
    ? 'No material change'
    : `${value.direction === 'UP' ? '↑' : '↓'} ${Math.abs(value.relativeChangePct).toFixed(0)}% vs baseline`
  return <span className={`metric-change ${value ? value.direction.toLowerCase() : 'neutral'}`}>Baseline {baseline} · {change}</span>
}

export function ServiceCard({ card, onSelect }: { card: ServiceCardData; onSelect: (service: string) => void }) {
  const incomplete = card.current.observedDays !== card.current.expectedDays
  const p95 = card.current.averageDailyP95Ms ?? card.current.latestP95Ms
  const costPerThousand = card.current.costPerThousandRequests
    ?? (card.current.costUsd != null && card.current.requests > 0
      ? (card.current.costUsd * 1000) / card.current.requests
      : null)
  return (
    <article className={`service-card status-${card.status.toLowerCase()}`}>
      <header className="card-header">
        <div>
          <button className="service-name" onClick={() => onSelect(card.service)} aria-label={`Filter to ${card.service}`}>
            {card.service}
          </button>
          <p className="window-label">{card.currentFrom} – {card.currentTo}</p>
        </div>
        <span className="status-pill" aria-label={`Status: ${statusLabels[card.status]}`}>
          <span aria-hidden="true" className="status-dot" />
          {statusLabels[card.status]}
        </span>
      </header>

      <dl className="metrics">
        <div className="metric">
          <dt>Weighted error rate</dt>
          <dd>{formatMetric(card.current.errorRatePct, '%')}</dd>
          <Direction value={comparison(card, 'ERROR_RATE')} baseline={formatMetric(card.baseline?.errorRatePct ?? null, '%')} />
        </div>
        <div className="metric">
          <dt>Avg reported daily p95</dt>
          <dd>{formatMetric(p95, ' ms', 0)}</dd>
          <Direction value={comparison(card, 'P95_LATENCY')} baseline={formatMetric(card.baseline?.averageDailyP95Ms ?? card.baseline?.latestP95Ms ?? null, ' ms', 0)} />
        </div>
        <div className="metric">
          <dt>Cost / 1K requests</dt>
          <dd>{costPerThousand == null ? 'Unknown' : `$${costPerThousand.toFixed(2)}`}</dd>
          <Direction value={comparison(card, 'COST_EFFICIENCY')} baseline={card.baseline?.costPerThousandRequests == null ? 'Unknown' : `$${card.baseline.costPerThousandRequests.toFixed(2)}`} />
        </div>
      </dl>

      <footer className="card-footer">
        <span>{number.format(card.current.requests)} requests</span>
        <span className={incomplete ? 'coverage-warning' : ''}>
          {card.current.observedDays}/{card.current.expectedDays} days reporting
        </span>
      </footer>
    </article>
  )
}

