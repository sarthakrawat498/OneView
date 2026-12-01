export type TrendStatus =
  | 'NEEDS_ATTENTION'
  | 'IMPROVING'
  | 'STABLE'
  | 'INSUFFICIENT_DATA'

export interface ServicesResponse {
  services: string[]
  minimumDate: string
  maximumDate: string
}

export interface MetricSnapshot {
  observedDays: number
  expectedDays: number
  requests: number
  averageRequestsPerDay: number | null
  errors: number
  errorRatePct: number | null
  latestP95Ms: number | null
  averageDailyP95Ms: number | null
  costUsd: number | null
  costPerThousandRequests: number | null
}

export interface StatusReason {
  metric: string
  direction: 'UP' | 'DOWN'
  current: number
  baseline: number
  relativeChangePct: number
  absoluteChange: number
  unit: string
  message: string
}

export interface ServiceCardData {
  service: string
  status: TrendStatus
  currentFrom: string
  currentTo: string
  current: MetricSnapshot
  baseline: MetricSnapshot | null
  reasons: StatusReason[]
}

export interface DataQualityIssue {
  code: string
  date: string
  service: string
  field?: string
  action: string
  message: string
}

export interface DashboardResponse {
  from: string
  to: string
  service?: string
  services: ServiceCardData[]
  primaryInsight: ServiceCardData | null
  dataQuality: {
    acceptedRecords: number
    issueCount: number
    issues: DataQualityIssue[]
  }
}

