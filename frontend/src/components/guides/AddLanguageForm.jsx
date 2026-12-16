import { useForm } from '../../hooks/useForm'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import SelectField from '../common/SelectField'

export default function AddLanguageForm({ guide, languages, onSubmit, onCancel }) {
  const held = new Set(guide.languages.map((l) => l.id))
  const available = languages.filter((l) => !held.has(l.id))
  const { values, errors, formError, submitting, change, submit } = useForm(
    { languageId: '' },
    {
      validate: (v) => (v.languageId ? {} : { languageId: 'Choose a language' }),
      onSubmit: (v) => onSubmit(v.languageId),
    },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <p className="muted">
        Current languages: {guide.languages.length ? guide.languages.map((l) => l.name).join(', ') : 'none'}
      </p>
      <SelectField
        label="Language to add"
        name="languageId"
        value={values.languageId}
        onChange={change}
        error={errors.languageId}
        placeholder={available.length ? 'Select a language' : 'The guide already speaks every language'}
        options={available.map((l) => ({ value: l.id, label: l.name }))}
      />
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel="Add language" />
    </form>
  )
}
