import { useForm } from '../../hooks/useForm'
import { required } from '../../utils/validators'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import FormField from '../common/FormField'
import SelectField from '../common/SelectField'

function validate(v) {
  const errors = required(v, [
    ['firstName', 'First name'],
    ['lastName', 'Last name'],
    ['phone', 'Phone'],
  ])
  if (!errors.phone && !/^\+?[0-9 ]{7,20}$/.test(v.phone.trim())) errors.phone = 'Phone must contain 7 to 20 digits'
  return errors
}

// On create the guide can get a vehicle (by fleet number) and languages (REQ-SF13, REQ-SF14).
// On edit only the personal details change; vehicle and languages have their own actions.
export default function TourGuideForm({ initial, freeVehicles = [], languages = [], onSubmit, onCancel }) {
  const editing = !!initial
  const { values, setValues, errors, formError, submitting, change, submit } = useForm(
    {
      firstName: initial?.firstName ?? '',
      lastName: initial?.lastName ?? '',
      phone: initial?.phone ?? '',
      fleetNumber: '',
      languageIds: [],
    },
    {
      validate,
      onSubmit: (v) =>
        onSubmit({
          firstName: v.firstName.trim(),
          lastName: v.lastName.trim(),
          phone: v.phone.trim(),
          ...(editing
            ? {}
            : {
                vehicle: v.fleetNumber ? { fleetNumber: Number(v.fleetNumber) } : null,
                languages: v.languageIds.map((id) => ({ id })),
              }),
        }),
    },
  )

  const toggleLanguage = (id) =>
    setValues((v) => ({
      ...v,
      languageIds: v.languageIds.includes(id) ? v.languageIds.filter((x) => x !== id) : [...v.languageIds, id],
    }))

  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <div className="form-row">
        <FormField label="First name" name="firstName" value={values.firstName} onChange={change} error={errors.firstName} autoFocus />
        <FormField label="Last name" name="lastName" value={values.lastName} onChange={change} error={errors.lastName} />
      </div>
      <FormField label="Phone" name="phone" value={values.phone} onChange={change} error={errors.phone} placeholder="+250 788 000 000" />
      {!editing && (
        <>
          <SelectField
            label="Vehicle (optional)"
            name="fleetNumber"
            value={values.fleetNumber}
            onChange={change}
            placeholder="No vehicle"
            options={freeVehicles.map((v) => ({ value: v.fleetNumber, label: `#${v.fleetNumber} — ${v.name}` }))}
          />
          <FormField label="Languages" name="languages" error={errors.languages}>
            {languages.length === 0 ? (
              <small className="muted">No languages yet. Add some on the Languages page.</small>
            ) : (
              <div className="checkbox-grid">
                {languages.map((l) => (
                  <label key={l.id} className="checkbox">
                    <input type="checkbox" checked={values.languageIds.includes(l.id)} onChange={() => toggleLanguage(l.id)} />
                    {l.name}
                  </label>
                ))}
              </div>
            )}
          </FormField>
        </>
      )}
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel={editing ? 'Update' : 'Add tour guide'} />
    </form>
  )
}
