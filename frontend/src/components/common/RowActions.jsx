// Small action buttons shown at the end of a table row.
export default function RowActions({ actions }) {
  return (
    <div className="row-actions">
      {actions
        .filter((a) => !a.hidden)
        .map((a) => (
          <button
            key={a.label}
            type="button"
            className={`link-btn ${a.danger ? 'danger' : ''}`}
            onClick={a.onClick}
            disabled={a.disabled}
            title={a.title}
          >
            {a.label}
          </button>
        ))}
    </div>
  )
}
