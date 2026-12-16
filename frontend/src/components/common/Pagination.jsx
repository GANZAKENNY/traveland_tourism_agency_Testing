export default function Pagination({ page, totalPages, totalElements, onPageChange }) {
  if (totalPages === undefined) return null
  return (
    <div className="pagination">
      <span className="muted">
        {totalElements} record{totalElements === 1 ? '' : 's'} · page {totalPages === 0 ? 0 : page + 1} of {totalPages}
      </span>
      <div className="pagination-buttons">
        <button className="btn btn-secondary btn-sm" disabled={page <= 0} onClick={() => onPageChange(page - 1)}>
          ← Previous
        </button>
        <button
          className="btn btn-secondary btn-sm"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          Next →
        </button>
      </div>
    </div>
  )
}
