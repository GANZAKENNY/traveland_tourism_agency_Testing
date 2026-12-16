import DataTable from '../common/DataTable'
import RowActions from '../common/RowActions'

export default function TourGuideTable({ rows, loading, onEdit, onAddLanguage, onChangeVehicle, onDelete }) {
  const columns = [
    { key: 'name', header: 'Name', render: (g) => `${g.firstName} ${g.lastName}` },
    { key: 'phone', header: 'Phone' },
    {
      key: 'vehicle',
      header: 'Vehicle',
      render: (g) => (g.vehicle ? `#${g.vehicle.fleetNumber} — ${g.vehicle.name}` : <span className="muted">None</span>),
    },
    {
      key: 'languages',
      header: 'Languages',
      render: (g) =>
        g.languages.length ? (
          <div className="chips">
            {g.languages.map((l) => (
              <span key={l.id} className="chip">
                {l.name}
              </span>
            ))}
          </div>
        ) : (
          <span className="muted">None</span>
        ),
    },
    {
      key: 'actions',
      header: '',
      className: 'actions-col',
      render: (g) => (
        <RowActions
          actions={[
            { label: 'Edit', onClick: () => onEdit(g) },
            { label: '+ Language', onClick: () => onAddLanguage(g) },
            { label: 'Vehicle', onClick: () => onChangeVehicle(g) },
            { label: 'Delete', danger: true, onClick: () => onDelete(g) },
          ]}
        />
      ),
    },
  ]
  return <DataTable columns={columns} rows={rows} loading={loading} emptyMessage="No tour guides match." />
}
