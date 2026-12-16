const FIELDS = [
  { value: 'tourDate', label: 'Tour date' },
  { value: 'destination', label: 'Destination' },
  { value: 'travellers', label: 'Travellers' },
  { value: 'status', label: 'Status' },
]

// REQ-SF38 / REQ-SF39: page size and sort for the paginated booking list.
export default function SortControls({ size, sortField, direction, onChange }) {
  return (
    <div className="filter-group">
      <label className="muted inline-label">
        Sort
        <select value={sortField} onChange={(e) => onChange({ sortField: e.target.value })}>
          {FIELDS.map((f) => (
            <option key={f.value} value={f.value}>
              {f.label}
            </option>
          ))}
        </select>
      </label>
      <button
        type="button"
        className="btn btn-secondary btn-sm"
        onClick={() => onChange({ direction: direction === 'asc' ? 'desc' : 'asc' })}
        title="Toggle sort direction"
      >
        {direction === 'asc' ? '↑ Asc' : '↓ Desc'}
      </button>
      <label className="muted inline-label">
        Per page
        <select value={size} onChange={(e) => onChange({ size: Number(e.target.value) })}>
          {[5, 10, 20, 50].map((n) => (
            <option key={n} value={n}>
              {n}
            </option>
          ))}
        </select>
      </label>
    </div>
  )
}
