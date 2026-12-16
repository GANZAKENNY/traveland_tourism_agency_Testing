import { useState } from 'react'
import { bookingApi } from '../api/bookingApi'
import { expenseApi } from '../api/expenseApi'
import Alert from '../components/common/Alert'
import Button from '../components/common/Button'
import Card from '../components/common/Card'
import ConfirmDialog from '../components/common/ConfirmDialog'
import Modal from '../components/common/Modal'
import PageHeader from '../components/common/PageHeader'
import ExpenseForm from '../components/expenses/ExpenseForm'
import ExpenseTable from '../components/expenses/ExpenseTable'
import { useAsync } from '../hooks/useAsync'
import { useNotice } from '../hooks/useNotice'
import { formatRwf } from '../utils/format'

export default function ExpensesPage() {
  const [passport, setPassport] = useState('')
  const [query, setQuery] = useState('')
  const { data, loading, error, reload } = useAsync(
    () => (query ? expenseApi.byPassport(query) : expenseApi.getAll()),
    [query],
  )
  const conducted = useAsync(() => bookingApi.byStatus('CONDUCTED'), [])
  const notice = useNotice()
  const [creating, setCreating] = useState(false)
  const [deleting, setDeleting] = useState(null)
  const total = (data ?? []).reduce((sum, e) => sum + e.amountRwf, 0)

  const save = async (bookingId, values) => {
    const msg = await expenseApi.create(bookingId, values)
    setCreating(false)
    notice.success(msg)
    reload()
  }

  const remove = async () => {
    try {
      notice.success(await expenseApi.remove(deleting.id))
      reload()
    } catch (e) {
      notice.error(e)
    }
    setDeleting(null)
  }

  return (
    <>
      <PageHeader
        title="Tour Expenses"
        subtitle="Expenses recorded for conducted tours."
        actions={<Button onClick={() => setCreating(true)}>+ Record expense</Button>}
      />
      <Alert type={notice.notice?.type} message={notice.notice?.message ?? error?.message} onClose={notice.clear} />
      <Card>
        <div className="toolbar">
          <form
            className="filters"
            onSubmit={(e) => {
              e.preventDefault()
              setQuery(passport.trim().toUpperCase())
            }}
          >
            <div className="filter-group">
              <input placeholder="Tourist passport number" value={passport} onChange={(e) => setPassport(e.target.value)} />
              <button className="btn btn-secondary btn-sm" disabled={!passport.trim()}>
                Find expenses
              </button>
            </div>
            {query && (
              <button
                type="button"
                className="link-btn"
                onClick={() => {
                  setPassport('')
                  setQuery('')
                }}
              >
                Show all
              </button>
            )}
          </form>
          <strong>Total: {formatRwf(total)}</strong>
        </div>
        <ExpenseTable rows={data} loading={loading} onDelete={setDeleting} />
      </Card>

      <Modal open={creating} title="Record tour expense" onClose={() => setCreating(false)}>
        {creating && <ExpenseForm conductedBookings={conducted.data ?? []} onSubmit={save} onCancel={() => setCreating(false)} />}
      </Modal>
      <ConfirmDialog
        open={!!deleting}
        message={`Delete the expense "${deleting?.item}" (${formatRwf(deleting?.amountRwf)})?`}
        onConfirm={remove}
        onClose={() => setDeleting(null)}
      />
    </>
  )
}
