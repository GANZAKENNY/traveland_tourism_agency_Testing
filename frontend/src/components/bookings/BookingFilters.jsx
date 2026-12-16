import { useState } from 'react'
import { BOOKING_STATUSES } from '../../api/bookingApi'

// Search by status (REQ-SF23) or tour-date range (REQ-SF24).
export default function BookingFilters({ active, onSearch, onReset }) {
  const [status, setStatus] = useState('')
  const [range, setRange] = useState({ start: '', end: '' })
  const [error, setError] = useState('')

  const searchRange = (e) => {
    e.preventDefault()
    if (!range.start || !range.end) return setError('Choose both a start and an end date')
    if (range.start > range.end) return setError('The start date must be on or before the end date')
    setError('')
    setStatus('')
    onSearch({ type: 'between', ...range })
  }

  const reset = () => {
    setStatus('')
    setRange({ start: '', end: '' })
    setError('')
    onReset()
  }

  return (
    <div className="filters">
      <div className="filter-group">
        <select
          value={status}
          aria-label="Filter by status"
          onChange={(e) => {
            setStatus(e.target.value)
            if (e.target.value) onSearch({ type: 'status', status: e.target.value })
            else onReset()
          }}
        >
          <option value="">Any status</option>
          {BOOKING_STATUSES.map((s) => (
            <option key={s} value={s}>
              {s}
            </option>
          ))}
        </select>
      </div>
      <form className="filter-group" onSubmit={searchRange} noValidate>
        <input type="date" aria-label="From date" value={range.start} onChange={(e) => setRange((r) => ({ ...r, start: e.target.value }))} />
        <span className="muted">to</span>
        <input type="date" aria-label="To date" value={range.end} onChange={(e) => setRange((r) => ({ ...r, end: e.target.value }))} />
        <button className="btn btn-secondary btn-sm">Search dates</button>
      </form>
      {active && (
        <button className="link-btn" onClick={reset}>
          Clear filters
        </button>
      )}
      {error && <small className="field-error filters-error">{error}</small>}
    </div>
  )
}
