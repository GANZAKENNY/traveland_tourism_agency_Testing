import DataTable from '../common/DataTable'
import RowActions from '../common/RowActions'

export default function TouristTable({ rows, loading, onEdit, onDelete }) {
  const columns = [
    { key: 'name', header: 'Name', render: (t) => `${t.firstName} ${t.lastName}` },
    { key: 'passportNumber', header: 'Passport', render: (t) => <code>{t.passportNumber}</code> },
    { key: 'nationality', header: 'Nationality' },
    {
      key: 'actions',
      header: '',
      className: 'actions-col',
      render: (t) => (
        <RowActions
          actions={[
            { label: 'Edit', onClick: () => onEdit(t) },
            { label: 'Delete', danger: true, onClick: () => onDelete(t) },
          ]}
        />
      ),
    },
  ]
  return <DataTable columns={columns} rows={rows} loading={loading} emptyMessage="No tourists match." />
}
