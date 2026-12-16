import { useForm } from '../../hooks/useForm'
import { required } from '../../utils/validators'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import FormField from '../common/FormField'

export default function LanguageForm({ initial, onSubmit, onCancel }) {
  const { values, errors, formError, submitting, change, submit } = useForm(
    { name: initial?.name ?? '' },
    { validate: (v) => required(v, [['name', 'Language name']]), onSubmit: (v) => onSubmit({ name: v.name.trim() }) },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <FormField label="Language name" name="name" value={values.name} onChange={change} error={errors.name} autoFocus />
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel={initial ? 'Update' : 'Add language'} />
    </form>
  )
}
