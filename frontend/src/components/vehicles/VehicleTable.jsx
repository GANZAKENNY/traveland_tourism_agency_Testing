import DataTable from '../common/DataTable'
import RowActions from '../common/RowActions'

export default function VehicleTable({ rows, loading, freeIds, onEdit, onDelete }) {
  const columns = [
    { key: 'fleetNumber', header: 'Fleet #', render: (v) => <strong>#{v.fleetNumber}</strong> },
    { key: 'name', header: 'Name' },
    {
      key: 'state',
      header: 'Assignment',
      render: (v) =>
        freeIds.has(v.id) ? <span className="pill pill-free">Free</span> : <span className="pill">Assigned</span>,
    },
    {
      key: 'actions',
      header: '',
      className: 'actions-col',
      render: (v) => (
        <RowActions
          actions={[
            { label: 'Edit', onClick: () => onEdit(v) },
            { label: 'Delete', danger: true, onClick: () => onDelete(v) },
          ]}
        />
      ),
    },
  ]
  return <DataTable columns={columns} rows={rows} loading={loading} emptyMessage="No vehicles yet." />
}
