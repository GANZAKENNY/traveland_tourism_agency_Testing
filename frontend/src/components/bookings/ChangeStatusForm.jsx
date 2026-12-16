import { NEXT_STATUSES } from '../../api/bookingApi'
import { useForm } from '../../hooks/useForm'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import SelectField from '../common/SelectField'
import StatusBadge from '../common/StatusBadge'

export default function ChangeStatusForm({ booking, onSubmit, onCancel }) {
  const next = NEXT_STATUSES[booking.status] ?? []
  const { values, errors, formError, submitting, change, submit } = useForm(
    { status: next[0] ?? '' },
    { validate: (v) => (v.status ? {} : { status: 'Choose a status' }), onSubmit: (v) => onSubmit(v.status) },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <p>
        Current status: <StatusBadge status={booking.status} />
      </p>
      {next.length === 0 ? (
        <p className="muted">{booking.status} is a final status and cannot be changed.</p>
      ) : (
        <SelectField
          label="New status"
          name="status"
          value={values.status}
          onChange={change}
          error={errors.status}
          options={next.map((s) => ({ value: s, label: s }))}
        />
      )}
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel="Change status" />
    </form>
  )
}
