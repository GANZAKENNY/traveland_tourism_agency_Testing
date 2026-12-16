import { useState } from 'react'
import { bookingApi } from '../api/bookingApi'
import { tourGuideApi } from '../api/tourGuideApi'
import { touristApi } from '../api/touristApi'
import BookingFilters from '../components/bookings/BookingFilters'
import BookingForm from '../components/bookings/BookingForm'
import BookingTable from '../components/bookings/BookingTable'
import CancelDayForm from '../components/bookings/CancelDayForm'
import ChangeStatusForm from '../components/bookings/ChangeStatusForm'
import SortControls from '../components/bookings/SortControls'
import Alert from '../components/common/Alert'
import Button from '../components/common/Button'
import Card from '../components/common/Card'
import ConfirmDialog from '../components/common/ConfirmDialog'
import Modal from '../components/common/Modal'
import PageHeader from '../components/common/PageHeader'
import Pagination from '../components/common/Pagination'
import { useAsync } from '../hooks/useAsync'
import { useNotice } from '../hooks/useNotice'

function load(search, paging) {
  if (search?.type === 'status') return bookingApi.byStatus(search.status)
  if (search?.type === 'between') return bookingApi.between(search.start, search.end)
  return bookingApi.page({ page: paging.page, size: paging.size, sort: `${paging.sortField},${paging.direction}` })
}

export default function BookingsPage() {
  const [search, setSearch] = useState(null)
  const [paging, setPaging] = useState({ page: 0, size: 10, sortField: 'tourDate', direction: 'desc' })
  const { data, loading, error, reload } = useAsync(() => load(search, paging), [search, paging])
  const refs = useAsync(() => Promise.all([touristApi.getAll(), tourGuideApi.getAll()]), [])
  const [tourists, guides] = refs.data ?? [[], []]
  const notice = useNotice()
  const [dialog, setDialog] = useState(null) // { type: 'form' | 'status' | 'cancelDay', booking }
  const [deleting, setDeleting] = useState(null)

  const isPaged = !search
  const rows = isPaged ? data?.content : data
  const close = () => setDialog(null)
  const done = (msg) => {
    close()
    notice.success(msg)
    reload()
  }

  const remove = async () => {
    try {
      notice.success(await bookingApi.remove(deleting.id))
      reload()
    } catch (e) {
      notice.error(e)
    }
    setDeleting(null)
  }

  const titles = { form: dialog?.booking ? 'Edit booking' : 'New booking', status: 'Change booking status', cancelDay: "Cancel a guide's day" }

  return (
    <>
      <PageHeader
        title="Tour Bookings"
        subtitle="Bookings made by tourists for guided tours."
        actions={
          <>
            <Button variant="secondary" onClick={() => setDialog({ type: 'cancelDay' })}>
              Cancel a guide&apos;s day
            </Button>
            <Button onClick={() => setDialog({ type: 'form', booking: null })}>+ New booking</Button>
          </>
        }
      />
      <Alert type={notice.notice?.type} message={notice.notice?.message ?? error?.message} onClose={notice.clear} />
      <Card>
        <div className="toolbar">
          <BookingFilters active={!!search} onSearch={setSearch} onReset={() => setSearch(null)} />
          {isPaged && (
            <SortControls
              size={paging.size}
              sortField={paging.sortField}
              direction={paging.direction}
              onChange={(change) => setPaging((p) => ({ ...p, ...change, page: 0 }))}
            />
          )}
        </div>
        <BookingTable
          rows={rows}
          loading={loading}
          onEdit={(b) => setDialog({ type: 'form', booking: b })}
          onStatus={(b) => setDialog({ type: 'status', booking: b })}
          onDelete={setDeleting}
        />
        {isPaged && data?.page && (
          <Pagination
            page={data.page.number}
            totalPages={data.page.totalPages}
            totalElements={data.page.totalElements}
            onPageChange={(page) => setPaging((p) => ({ ...p, page }))}
          />
        )}
        {!isPaged && rows && <p className="muted result-count">{rows.length} matching booking(s)</p>}
      </Card>

      <Modal open={!!dialog} title={titles[dialog?.type]} onClose={close} width={560}>
        {dialog?.type === 'form' && (
          <BookingForm
            initial={dialog.booking}
            tourists={tourists}
            guides={guides}
            onCancel={close}
            onSubmit={async (values) =>
              done(dialog.booking ? await bookingApi.update(dialog.booking.id, values) : await bookingApi.create(values))
            }
          />
        )}
        {dialog?.type === 'status' && (
          <ChangeStatusForm
            booking={dialog.booking}
            onCancel={close}
            onSubmit={async (status) => done(await bookingApi.changeStatus(dialog.booking.id, status))}
          />
        )}
        {dialog?.type === 'cancelDay' && (
          <CancelDayForm guides={guides} onCancel={close} onSubmit={async (id, date) => done(await bookingApi.cancelDay(id, date))} />
        )}
      </Modal>
      <ConfirmDialog
        open={!!deleting}
        message={`Delete the booking to ${deleting?.destination} on ${deleting?.tourDate}?`}
        onConfirm={remove}
        onClose={() => setDeleting(null)}
      />
    </>
  )
}
