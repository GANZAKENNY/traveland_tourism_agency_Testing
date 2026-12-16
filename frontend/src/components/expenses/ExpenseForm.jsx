import { useForm } from '../../hooks/useForm'
import { formatDate, fullName } from '../../utils/format'
import { required } from '../../utils/validators'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import FormField from '../common/FormField'
import SelectField from '../common/SelectField'

function validate(v) {
  const errors = required(v, [
    ['tourBookingId', 'Tour booking'],
    ['item', 'Item'],
    ['amountRwf', 'Amount'],
  ])
  const n = Number(v.amountRwf)
  if (!errors.amountRwf && (!Number.isInteger(n) || n < 1)) errors.amountRwf = 'Amount must be a whole number greater than 0'
  return errors
}

// REQ-SF27 / REQ-SF32: expenses are recorded against CONDUCTED bookings only.
export default function ExpenseForm({ conductedBookings, onSubmit, onCancel }) {
  const { values, errors, formError, submitting, change, submit } = useForm(
    { tourBookingId: '', item: '', amountRwf: '', notes: '' },
    {
      validate,
      onSubmit: (v) => onSubmit(v.tourBookingId, { item: v.item.trim(), amountRwf: Number(v.amountRwf), notes: v.notes.trim() }),
    },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <SelectField
        label="Conducted tour booking"
        name="tourBookingId"
        value={values.tourBookingId}
        onChange={change}
        error={errors.tourBookingId}
        placeholder={conductedBookings.length ? 'Select a booking' : 'No conducted bookings yet'}
        options={conductedBookings.map((b) => ({
          value: b.id,
          label: `${formatDate(b.tourDate)} · ${b.destination} · ${fullName(b.tourist)}`,
        }))}
      />
      <div className="form-row">
        <FormField label="Item" name="item" value={values.item} onChange={change} error={errors.item} placeholder="e.g. Fuel" />
        <FormField label="Amount (RWF)" name="amountRwf" type="number" min="1" value={values.amountRwf} onChange={change} error={errors.amountRwf} />
      </div>
      <FormField label="Notes (optional)" name="notes" error={errors.notes}>
        <textarea id="field-notes" name="notes" rows={3} value={values.notes} onChange={change} />
      </FormField>
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel="Record expense" />
    </form>
  )
}
