import { useState } from 'react'

// Search tourists by nationality (REQ-SF10) or by the guide who led them (REQ-SF25).
export default function TouristFilters({ guides, onSearch, onReset, active }) {
  const [nationality, setNationality] = useState('')
  const [guideId, setGuideId] = useState('')

  const reset = () => {
    setNationality('')
    setGuideId('')
    onReset()
  }

  return (
    <div className="filters">
      <form
        className="filter-group"
        onSubmit={(e) => {
          e.preventDefault()
          if (nationality.trim()) {
            setGuideId('')
            onSearch({ type: 'nationality', value: nationality.trim() })
          }
        }}
      >
        <input placeholder="Nationality, e.g. Rwandan" value={nationality} onChange={(e) => setNationality(e.target.value)} />
        <button className="btn btn-secondary btn-sm" disabled={!nationality.trim()}>
          Search
        </button>
      </form>
      <div className="filter-group">
        <select
          value={guideId}
          onChange={(e) => {
            setGuideId(e.target.value)
            if (e.target.value) {
              setNationality('')
              onSearch({ type: 'guide', value: e.target.value })
            }
          }}
        >
          <option value="">Tourists of a tour guide…</option>
          {guides.map((g) => (
            <option key={g.id} value={g.id}>
              {g.firstName} {g.lastName}
            </option>
          ))}
        </select>
      </div>
      {active && (
        <button className="link-btn" onClick={reset}>
          Clear filters
        </button>
      )}
    </div>
  )
}
