import { useState } from 'react'
import { BOOKING_STATUSES } from '../../api/bookingApi'

// Horizontal bars: number of bookings in each status (REQ-SF33). One series, so no legend.
export default function StatusChart({ counts }) {
  const [hover, setHover] = useState(null)
  const [showTable, setShowTable] = useState(false)
  const rows = BOOKING_STATUSES.map((s) => ({ status: s, count: counts?.[s] ?? 0 }))
  const total = rows.reduce((sum, r) => sum + r.count, 0)
  const max = Math.max(1, ...rows.map((r) => r.count))

  return (
    <div className="status-chart">
      <div className="chart-toolbar">
        <span className="muted">{total} bookings in total</span>
        <button type="button" className="link-btn" onClick={() => setShowTable((v) => !v)}>
          {showTable ? 'Show chart' : 'Show table'}
        </button>
      </div>
      {showTable ? (
        <table className="data-table compact">
          <thead>
            <tr>
              <th>Status</th>
              <th className="num">Bookings</th>
              <th className="num">Share</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.status}>
                <td>{r.status}</td>
                <td className="num">{r.count}</td>
                <td className="num">{total ? Math.round((r.count / total) * 100) : 0}%</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <ul className="bar-list" role="list">
          {rows.map((r) => (
            <li
              key={r.status}
              className="bar-row"
              onMouseEnter={() => setHover(r.status)}
              onMouseLeave={() => setHover(null)}
              onFocus={() => setHover(r.status)}
              onBlur={() => setHover(null)}
              tabIndex={0}
              aria-label={`${r.status}: ${r.count} bookings`}
            >
              <span className="bar-label">{r.status}</span>
              <span className="bar-track">
                <span className="bar-fill" style={{ width: `${(r.count / max) * 100}%` }} />
                {hover === r.status && (
                  <span className="bar-tooltip" role="tooltip">
                    <strong>{r.status}</strong>
                    {r.count} booking{r.count === 1 ? '' : 's'} · {total ? Math.round((r.count / total) * 100) : 0}%
                  </span>
                )}
              </span>
              <span className="bar-value">{r.count}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
