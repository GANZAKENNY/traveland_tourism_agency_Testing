import { useState } from 'react'
import { languageApi } from '../api/languageApi'
import Alert from '../components/common/Alert'
import Button from '../components/common/Button'
import Card from '../components/common/Card'
import ConfirmDialog from '../components/common/ConfirmDialog'
import FilterTabs from '../components/common/FilterTabs'
import Modal from '../components/common/Modal'
import PageHeader from '../components/common/PageHeader'
import LanguageForm from '../components/languages/LanguageForm'
import LanguageTable from '../components/languages/LanguageTable'
import { useAsync } from '../hooks/useAsync'
import { useNotice } from '../hooks/useNotice'

export default function LanguagesPage() {
  const [filter, setFilter] = useState('all')
  const { data, loading, error, reload } = useAsync(
    () => (filter === 'unused' ? languageApi.getUnused() : languageApi.getAll()),
    [filter],
  )
  const notice = useNotice()
  const [editing, setEditing] = useState(null) // {} for new, language for edit
  const [deleting, setDeleting] = useState(null)

  const save = async (values) => {
    const msg = editing?.id ? await languageApi.update(editing.id, values) : await languageApi.create(values)
    setEditing(null)
    notice.success(msg)
    reload()
  }

  const remove = async () => {
    try {
      notice.success(await languageApi.remove(deleting.id))
      reload()
    } catch (e) {
      notice.error(e)
    }
    setDeleting(null)
  }

  return (
    <>
      <PageHeader
        title="Languages"
        subtitle="Languages spoken by the agency's tour guides."
        actions={<Button onClick={() => setEditing({})}>+ New language</Button>}
      />
      <Alert type={notice.notice?.type} message={notice.notice?.message ?? error?.message} onClose={notice.clear} />
      <Card
        actions={
          <FilterTabs
            value={filter}
            onChange={setFilter}
            options={[
              { value: 'all', label: 'All' },
              { value: 'unused', label: 'Not assigned to a guide' },
            ]}
          />
        }
      >
        <LanguageTable rows={data} loading={loading} onEdit={setEditing} onDelete={setDeleting} />
      </Card>

      <Modal open={!!editing} title={editing?.id ? 'Edit language' : 'New language'} onClose={() => setEditing(null)}>
        {editing && <LanguageForm initial={editing.id ? editing : null} onSubmit={save} onCancel={() => setEditing(null)} />}
      </Modal>
      <ConfirmDialog
        open={!!deleting}
        message={`Delete the language "${deleting?.name}"?`}
        onConfirm={remove}
        onClose={() => setDeleting(null)}
      />
    </>
  )
}
