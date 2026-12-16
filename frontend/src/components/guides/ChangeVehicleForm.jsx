import { useForm } from '../../hooks/useForm'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import SelectField from '../common/SelectField'

export default function ChangeVehicleForm({ guide, freeVehicles, onSubmit, onCancel }) {
  const { values, errors, formError, submitting, change, submit } = useForm(
    { fleetNumber: '' },
    {
      validate: (v) => (v.fleetNumber ? {} : { fleetNumber: 'Choose a vehicle' }),
      onSubmit: (v) => onSubmit(Number(v.fleetNumber)),
    },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <p className="muted">
        Current vehicle: {guide.vehicle ? `#${guide.vehicle.fleetNumber} — ${guide.vehicle.name}` : 'none'}
      </p>
      <SelectField
        label="New vehicle"
        name="fleetNumber"
        value={values.fleetNumber}
        onChange={change}
        error={errors.fleetNumber}
        placeholder={freeVehicles.length ? 'Select a free vehicle' : 'No free vehicles available'}
        options={freeVehicles.map((v) => ({ value: v.fleetNumber, label: `#${v.fleetNumber} — ${v.name}` }))}
      />
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel="Change vehicle" />
    </form>
  )
}
