import { useForm } from '../../hooks/useForm'
import { required } from '../../utils/validators'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import FormField from '../common/FormField'

function validate(v) {
  const errors = required(v, [
    ['fleetNumber', 'Fleet number'],
    ['name', 'Vehicle name'],
  ])
  if (!errors.fleetNumber && (!Number.isInteger(Number(v.fleetNumber)) || Number(v.fleetNumber) < 1))
    errors.fleetNumber = 'Fleet number must be a positive whole number'
  return errors
}

export default function VehicleForm({ initial, onSubmit, onCancel }) {
  const editing = !!initial
  const { values, errors, formError, submitting, change, submit } = useForm(
    { fleetNumber: initial?.fleetNumber ?? '', name: initial?.name ?? '' },
    { validate, onSubmit: (v) => onSubmit({ fleetNumber: Number(v.fleetNumber), name: v.name.trim() }) },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <FormField
        label="Fleet number"
        name="fleetNumber"
        type="number"
        min="1"
        value={values.fleetNumber}
        onChange={change}
        error={errors.fleetNumber}
        disabled={editing}
        hint={editing ? 'The fleet number identifies the vehicle and cannot change' : undefined}
        autoFocus={!editing}
      />
      <FormField label="Vehicle name / model" name="name" value={values.name} onChange={change} error={errors.name} />
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel={editing ? 'Update' : 'Add vehicle'} />
    </form>
  )
}
