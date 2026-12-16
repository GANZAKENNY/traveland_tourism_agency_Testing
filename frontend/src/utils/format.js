export const formatRwf = (n) => `${Number(n ?? 0).toLocaleString()} RWF`

export const formatDate = (iso) =>
  iso ? new Date(`${iso}T00:00:00`).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' }) : '—'

export const todayIso = () => {
  const d = new Date()
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export const fullName = (p) => (p ? `${p.firstName} ${p.lastName}` : '—')
