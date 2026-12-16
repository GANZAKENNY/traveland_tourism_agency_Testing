import DataTable from '../common/DataTable'
import RowActions from '../common/RowActions'

export default function LanguageTable({ rows, loading, onEdit, onDelete }) {
  const columns = [
    { key: 'name', header: 'Language' },
    {
      key: 'actions',
      header: '',
      className: 'actions-col',
      render: (l) => (
        <RowActions
          actions={[
            { label: 'Edit', onClick: () => onEdit(l) },
            { label: 'Delete', danger: true, onClick: () => onDelete(l) },
          ]}
        />
      ),
    },
  ]
  return <DataTable columns={columns} rows={rows} loading={loading} emptyMessage="No languages yet." />
}
