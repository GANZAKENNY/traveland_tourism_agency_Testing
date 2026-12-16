import { useState } from 'react'
import { tourGuideApi } from '../api/tourGuideApi'
import { touristApi } from '../api/touristApi'
import Alert from '../components/common/Alert'
import Button from '../components/common/Button'
import Card from '../components/common/Card'
import ConfirmDialog from '../components/common/ConfirmDialog'
import Modal from '../components/common/Modal'
import PageHeader from '../components/common/PageHeader'
import TouristFilters from '../components/tourists/TouristFilters'
import TouristForm from '../components/tourists/TouristForm'
import TouristTable from '../components/tourists/TouristTable'
import { useAsync } from '../hooks/useAsync'
import { useNotice } from '../hooks/useNotice'

function loadTourists(search) {
  if (search?.type === 'nationality') return touristApi.byNationality(search.value)
  if (search?.type === 'guide') return touristApi.ofTourGuide(search.value)
  return touristApi.getAll()
}

export default function TouristsPage() {
  const [search, setSearch] = useState(null)
  const { data, loading, error, reload } = useAsync(() => loadTourists(search), [search])
  const guides = useAsync(() => tourGuideApi.getAll(), [])
  const notice = useNotice()
  const [editing, setEditing] = useState(null)
  const [deleting, setDeleting] = useState(null)

  const save = async (values) => {
    const msg = editing?.id ? await touristApi.update(editing.id, values) : await touristApi.create(values)
    setEditing(null)
    notice.success(msg)
    reload()
  }

  const remove = async () => {
    try {
      notice.success(await touristApi.remove(deleting.id))
      reload()
    } catch (e) {
      notice.error(e)
    }
    setDeleting(null)
  }

  return (
    <>
      <PageHeader
        title="Tourists"
        subtitle="Tourist records used for tour bookings."
        actions={<Button onClick={() => setEditing({})}>+ New tourist</Button>}
      />
      <Alert type={notice.notice?.type} message={notice.notice?.message ?? error?.message} onClose={notice.clear} />
      <Card>
        <TouristFilters guides={guides.data ?? []} onSearch={setSearch} onReset={() => setSearch(null)} active={!!search} />
        <TouristTable rows={data} loading={loading} onEdit={setEditing} onDelete={setDeleting} />
      </Card>

      <Modal open={!!editing} title={editing?.id ? 'Edit tourist' : 'New tourist'} onClose={() => setEditing(null)}>
        {editing && <TouristForm initial={editing.id ? editing : null} onSubmit={save} onCancel={() => setEditing(null)} />}
      </Modal>
      <ConfirmDialog
        open={!!deleting}
        message={`Delete tourist ${deleting?.firstName} ${deleting?.lastName} (${deleting?.passportNumber})?`}
        onConfirm={remove}
        onClose={() => setDeleting(null)}
      />
    </>
  )
}
