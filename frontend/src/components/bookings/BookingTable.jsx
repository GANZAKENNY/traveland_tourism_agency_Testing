import { NEXT_STATUSES } from '../../api/bookingApi'
import { formatDate, fullName } from '../../utils/format'
import DataTable from '../common/DataTable'
import RowActions from '../common/RowActions'
import StatusBadge from '../common/StatusBadge'

export default function BookingTable({ rows, loading, onEdit, onStatus, onDelete }) {
  const columns = [
    { key: 'tourDate', header: 'Tour date', render: (b) => formatDate(b.tourDate) },
    { key: 'destination', header: 'Destination' },
    { key: 'travellers', header: 'Travellers', className: 'num' },
    {
      key: 'tourist',
      header: 'Tourist',
      render: (b) => (
        <>
          {fullName(b.tourist)}
          <br />
          <small className="muted">{b.tourist?.passportNumber}</small>
        </>
      ),
    },
    { key: 'guide', header: 'Tour guide', render: (b) => fullName(b.tourGuide) },
    { key: 'status', header: 'Status', render: (b) => <StatusBadge status={b.status} /> },
    {
      key: 'actions',
      header: '',
      className: 'actions-col',
      render: (b) => (
        <RowActions
          actions={[
            { label: 'Status', onClick: () => onStatus(b), disabled: NEXT_STATUSES[b.status].length === 0, title: 'Change status' },
            { label: 'Edit', onClick: () => onEdit(b) },
            { label: 'Delete', danger: true, onClick: () => onDelete(b) },
          ]}
        />
      ),
    },
  ]
  return <DataTable columns={columns} rows={rows} loading={loading} emptyMessage="No bookings match." />
}
