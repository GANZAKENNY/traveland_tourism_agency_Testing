import { useMemo, useState } from 'react'
import { vehicleApi } from '../api/vehicleApi'
import Alert from '../components/common/Alert'
import Button from '../components/common/Button'
import Card from '../components/common/Card'
import ConfirmDialog from '../components/common/ConfirmDialog'
import FilterTabs from '../components/common/FilterTabs'
import Modal from '../components/common/Modal'
import PageHeader from '../components/common/PageHeader'
import VehicleForm from '../components/vehicles/VehicleForm'
import VehicleTable from '../components/vehicles/VehicleTable'
import { useAsync } from '../hooks/useAsync'
import { useNotice } from '../hooks/useNotice'

export default function VehiclesPage() {
  const [filter, setFilter] = useState('all')
  const { data, loading, error, reload } = useAsync(
    () => Promise.all([vehicleApi.getAll(), vehicleApi.getFree()]),
    [],
  )
  const notice = useNotice()
  const [editing, setEditing] = useState(null)
  const [deleting, setDeleting] = useState(null)

  const [all, free] = data ?? [[], []]
  const freeIds = useMemo(() => new Set(free.map((v) => v.id)), [free])
  const rows = filter === 'free' ? free : [...all].sort((a, b) => a.fleetNumber - b.fleetNumber)

  const save = async (values) => {
    const msg = editing?.id ? await vehicleApi.update(editing.id, values) : await vehicleApi.create(values)
    setEditing(null)
    notice.success(msg)
    reload()
  }

  const remove = async () => {
    try {
      notice.success(await vehicleApi.remove(deleting.id))
      reload()
    } catch (e) {
      notice.error(e)
    }
    setDeleting(null)
  }

  return (
    <>
      <PageHeader
        title="Vehicles"
        subtitle="Fleet used for tours, identified by fleet number."
        actions={<Button onClick={() => setEditing({})}>+ New vehicle</Button>}
      />
      <Alert type={notice.notice?.type} message={notice.notice?.message ?? error?.message} onClose={notice.clear} />
      <Card
        actions={
          <FilterTabs
            value={filter}
            onChange={setFilter}
            options={[
              { value: 'all', label: `All (${all.length})` },
              { value: 'free', label: `Free for assignment (${free.length})` },
            ]}
          />
        }
      >
        <VehicleTable rows={rows} loading={loading} freeIds={freeIds} onEdit={setEditing} onDelete={setDeleting} />
      </Card>

      <Modal open={!!editing} title={editing?.id ? 'Edit vehicle' : 'New vehicle'} onClose={() => setEditing(null)}>
        {editing && <VehicleForm initial={editing.id ? editing : null} onSubmit={save} onCancel={() => setEditing(null)} />}
      </Modal>
      <ConfirmDialog
        open={!!deleting}
        message={`Delete vehicle #${deleting?.fleetNumber} (${deleting?.name})?`}
        onConfirm={remove}
        onClose={() => setDeleting(null)}
      />
    </>
  )
}
