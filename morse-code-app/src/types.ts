export type StatusSeverity = 'info' | 'success' | 'warning' | 'error'

export interface StatusMessage {
  message: string
  severity: StatusSeverity
}