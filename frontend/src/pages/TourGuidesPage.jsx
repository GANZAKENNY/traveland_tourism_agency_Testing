import { useState } from 'react'
import { languageApi } from '../api/languageApi'
import { tourGuideApi } from '../api/tourGuideApi'
import { vehicleApi } from '../api/vehicleApi'
import Alert from '../components/common/Alert'
import Button from '../components/common/Button'
import Card from '../components/common/Card'
import ConfirmDialog from '../components/common/ConfirmDialog'
import Modal from '../components/common/Modal'
import PageHeader from '../components/common/PageHeader'
import AddLanguageForm from '../components/guides/AddLanguageForm'
import ChangeVehicleForm from '../components/guides/ChangeVehicleForm'
import TourGuideForm from '../components/guides/TourGuideForm'
import TourGuideTable from '../components/guides/TourGuideTable'
import { useAsync } from '../hooks/useAsync'
import { useNotice } from '../hooks/useNotice'

export default function TourGuidesPage() {
  const [languageFilter, setLanguageFilter] = useState('')
  const { data, loading, error, reload } = useAsync(
    () => (languageFilter ? tourGuideApi.byLanguage(languageFilter) : tourGuideApi.getAll()),
    [languageFilter],
  )
  const refs = useAsync(() => Promise.all([languageApi.getAll(), vehicleApi.getFree()]), [])
  const [languages, freeVehicles] = refs.data ?? [[], []]
  const notice = useNotice()

  const [dialog, setDialog] = useState(null) // { type: 'form' | 'language' | 'vehicle', guide }
  const [deleting, setDeleting] = useState(null)
  const close = () => setDialog(null)

  const done = (msg) => {
    close()
    notice.success(msg)
    reload()
    refs.reload()
  }

  const save = async (values) =>
    done(dialog.guide ? await tourGuideApi.update(dialog.guide.id, values) : await tourGuideApi.create(values))

  const remove = async () => {
    try {
      notice.success(await tourGuideApi.remove(deleting.id))
      reload()
      refs.reload()
    } catch (e) {
      notice.error(e)
    }
    setDeleting(null)
  }

  const titles = { form: dialog?.guide ? 'Edit tour guide' : 'New tour guide', language: 'Add language', vehicle: 'Change vehicle' }

  return (
    <>
      <PageHeader
        title="Tour Guides"
        subtitle="Guides with their vehicles and spoken languages."
        actions={<Button onClick={() => setDialog({ type: 'form', guide: null })}>+ New tour guide</Button>}
      />
      <Alert type={notice.notice?.type} message={notice.notice?.message ?? error?.message} onClose={notice.clear} />
      <Card>
        <div className="filters">
          <div className="filter-group">
            <select value={languageFilter} onChange={(e) => setLanguageFilter(e.target.value)} aria-label="Filter by language">
              <option value="">All languages</option>
              {languages.map((l) => (
                <option key={l.id} value={l.name}>
                  Speaks {l.name}
                </option>
              ))}
            </select>
          </div>
        </div>
        <TourGuideTable
          rows={data}
          loading={loading}
          onEdit={(g) => setDialog({ type: 'form', guide: g })}
          onAddLanguage={(g) => setDialog({ type: 'language', guide: g })}
          onChangeVehicle={(g) => setDialog({ type: 'vehicle', guide: g })}
          onDelete={setDeleting}
        />
      </Card>

      <Modal open={!!dialog} title={titles[dialog?.type]} onClose={close}>
        {dialog?.type === 'form' && (
          <TourGuideForm initial={dialog.guide} freeVehicles={freeVehicles} languages={languages} onSubmit={save} onCancel={close} />
        )}
        {dialog?.type === 'language' && (
          <AddLanguageForm
            guide={dialog.guide}
            languages={languages}
            onSubmit={async (languageId) => done(await tourGuideApi.addLanguage(dialog.guide.id, languageId))}
            onCancel={close}
          />
        )}
        {dialog?.type === 'vehicle' && (
          <ChangeVehicleForm
            guide={dialog.guide}
            freeVehicles={freeVehicles}
            onSubmit={async (fleetNumber) => done(await tourGuideApi.changeVehicle(dialog.guide.id, fleetNumber))}
            onCancel={close}
          />
        )}
      </Modal>
      <ConfirmDialog
        open={!!deleting}
        message={`Delete tour guide ${deleting?.firstName} ${deleting?.lastName}?`}
        onConfirm={remove}
        onClose={() => setDeleting(null)}
      />
    </>
  )
}
