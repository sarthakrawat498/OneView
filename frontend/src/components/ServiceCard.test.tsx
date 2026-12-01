import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { ServiceCard } from './ServiceCard'
import type { ServiceCardData } from '../types'

const card: ServiceCardData = {
  service: 'search',
  status: 'NEEDS_ATTENTION',
  currentFrom: '2026-10-24',
  currentTo: '2026-10-30',
  current: {
    observedDays: 7,
    expectedDays: 7,
    requests: 1_563_182,
    averageRequestsPerDay: 223_311.71,
    errors: 42_156,
    errorRatePct: 2.6968,
    latestP95Ms: 1389,
    averageDailyP95Ms: 1058.71,
    costUsd: 782.03,
    costPerThousandRequests: 0.5003,
  },
  baseline: null,
  reasons: [{
    metric: 'ERROR_RATE', direction: 'UP', current: 2.6968, baseline: 0.84,
    relativeChangePct: 221, absoluteChange: 1.85, unit: 'percentage points',
    message: 'error rate is up 221%',
  }],
}

describe('ServiceCard', () => {
  it('renders an accessible status and decision metrics', () => {
    render(<ServiceCard card={card} onSelect={() => undefined} />)

    expect(screen.getByLabelText('Status: Needs attention')).toBeInTheDocument()
    expect(screen.getByText('2.7%')).toBeInTheDocument()
    expect(screen.getByText('1,059 ms')).toBeInTheDocument()
    expect(screen.getByText('$0.50')).toBeInTheDocument()
  })

  it('uses the service name as a filter action', () => {
    const onSelect = vi.fn()
    render(<ServiceCard card={card} onSelect={onSelect} />)

    fireEvent.click(screen.getByRole('button', { name: 'Filter to search' }))
    expect(onSelect).toHaveBeenCalledWith('search')
  })
})
