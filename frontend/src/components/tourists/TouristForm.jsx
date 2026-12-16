import { useForm } from '../../hooks/useForm'
import { required } from '../../utils/validators'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import FormField from '../common/FormField'

function validate(v) {
  const errors = required(v, [
    ['firstName', 'First name'],
    ['lastName', 'Last name'],
    ['passportNumber', 'Passport number'],
    ['nationality', 'Nationality'],
  ])
  if (!errors.passportNumber && !/^[A-Za-z0-9]{5,20}$/.test(v.passportNumber.trim()))
    errors.passportNumber = 'Passport number must be 5 to 20 letters or digits'
  return errors
}

export default function TouristForm({ initial, onSubmit, onCancel }) {
  const editing = !!initial
  const { values, errors, formError, submitting, change, submit } = useForm(
    {
      firstName: initial?.firstName ?? '',
      lastName: initial?.lastName ?? '',
      passportNumber: initial?.passportNumber ?? '',
      nationality: initial?.nationality ?? '',
    },
    {
      validate,
      onSubmit: (v) =>
        onSubmit({
          firstName: v.firstName.trim(),
          lastName: v.lastName.trim(),
          passportNumber: v.passportNumber.trim().toUpperCase(),
          nationality: v.nationality.trim(),
        }),
    },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <div className="form-row">
        <FormField label="First name" name="firstName" value={values.firstName} onChange={change} error={errors.firstName} autoFocus />
        <FormField label="Last name" name="lastName" value={values.lastName} onChange={change} error={errors.lastName} />
      </div>
      <FormField
        label="Passport number"
        name="passportNumber"
        value={values.passportNumber}
        onChange={change}
        error={errors.passportNumber}
        disabled={editing}
        hint={editing ? 'The passport number is unique and cannot change' : 'Must be unique'}
      />
      <FormField label="Nationality" name="nationality" value={values.nationality} onChange={change} error={errors.nationality} />
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel={editing ? 'Update' : 'Add tourist'} />
    </form>
  )
}
