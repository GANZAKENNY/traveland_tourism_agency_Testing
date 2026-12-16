const ICONS = { BOOKED: '●', PAID: '$', CONDUCTED: '✓', CANCELLED: '✕' }

export default function StatusBadge({ status }) {
  return (
    <span className={`badge badge-${String(status).toLowerCase()}`}>
      <span aria-hidden="true">{ICONS[status]}</span> {status}
    </span>
  )
}
