import { formatDate, formatRwf, fullName } from '../../utils/format'
import DataTable from '../common/DataTable'
import RowActions from '../common/RowActions'

export default function ExpenseTable({ rows, loading, onDelete }) {
  const columns = [
    { key: 'spentDate', header: 'Recorded', render: (e) => formatDate(e.spentDate) },
    { key: 'item', header: 'Item' },
    { key: 'amountRwf', header: 'Amount', className: 'num', render: (e) => formatRwf(e.amountRwf) },
    {
      key: 'booking',
      header: 'Tour',
      render: (e) => (
        <>
          {e.tourBooking?.destination}
          <br />
          <small className="muted">{formatDate(e.tourBooking?.tourDate)}</small>
        </>
      ),
    },
    {
      key: 'tourist',
      header: 'Tourist',
      render: (e) => (
        <>
          {fullName(e.tourBooking?.tourist)}
          <br />
          <small className="muted">{e.tourBooking?.tourist?.passportNumber}</small>
        </>
      ),
    },
    { key: 'notes', header: 'Notes', render: (e) => e.notes || <span className="muted">—</span> },
    {
      key: 'actions',
      header: '',
      className: 'actions-col',
      render: (e) => <RowActions actions={[{ label: 'Delete', danger: true, onClick: () => onDelete(e) }]} />,
    },
  ]
  return <DataTable columns={columns} rows={rows} loading={loading} emptyMessage="No expenses found." />
}
