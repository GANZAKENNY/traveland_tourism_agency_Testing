import { useForm } from '../../hooks/useForm'
import { todayIso } from '../../utils/format'
import { required } from '../../utils/validators'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import FormField from '../common/FormField'
import SelectField from '../common/SelectField'

function validate(v) {
  const errors = required(v, [
    ['tourDate', 'Tour date'],
    ['destination', 'Destination'],
    ['travellers', 'Number of travellers'],
    ['passportNumber', 'Tourist'],
    ['tourGuideId', 'Tour guide'],
  ])
  const n = Number(v.travellers)
  if (!errors.travellers && (!Number.isInteger(n) || n < 1 || n > 100))
    errors.travellers = 'Travellers must be a whole number from 1 to 100'
  return errors
}

// REQ-SF18: date, destination, traveller count, tourist and tour guide.
export default function BookingForm({ initial, tourists, guides, onSubmit, onCancel }) {
  const editing = !!initial
  const { values, errors, formError, submitting, change, submit } = useForm(
    {
      tourDate: initial?.tourDate ?? '',
      destination: initial?.destination ?? '',
      travellers: initial?.travellers ?? 1,
      passportNumber: initial?.tourist?.passportNumber ?? '',
      tourGuideId: initial?.tourGuide?.id ?? '',
    },
    {
      validate: (v) => {
        const e = validate(v)
        if (!e.tourDate && v.tourDate < todayIso() && v.tourDate !== initial?.tourDate)
          e.tourDate = 'Tour date cannot be in the past'
        return e
      },
      onSubmit: (v) =>
        onSubmit({
          tourDate: v.tourDate,
          destination: v.destination.trim(),
          travellers: Number(v.travellers),
          tourist: { passportNumber: v.passportNumber },
          tourGuide: { id: v.tourGuideId },
        }),
    },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <div className="form-row">
        <FormField label="Tour date" name="tourDate" type="date" min={todayIso()} value={values.tourDate} onChange={change} error={errors.tourDate} />
        <FormField label="Travellers" name="travellers" type="number" min="1" max="100" value={values.travellers} onChange={change} error={errors.travellers} />
      </div>
      <FormField label="Destination" name="destination" value={values.destination} onChange={change} error={errors.destination} placeholder="e.g. Volcanoes National Park" />
      <SelectField
        label="Tourist"
        name="passportNumber"
        value={values.passportNumber}
        onChange={change}
        error={errors.passportNumber ?? errors.tourist}
        disabled={editing}
        placeholder="Select a tourist"
        options={tourists.map((t) => ({ value: t.passportNumber, label: `${t.firstName} ${t.lastName} (${t.passportNumber})` }))}
      />
      <SelectField
        label="Tour guide"
        name="tourGuideId"
        value={values.tourGuideId}
        onChange={change}
        error={errors.tourGuideId ?? errors.tourGuide}
        disabled={editing}
        placeholder="Select a tour guide"
        options={guides.map((g) => ({ value: g.id, label: `${g.firstName} ${g.lastName}` }))}
      />
      {editing && <small className="hint">Tourist and guide cannot be changed on an existing booking.</small>}
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel={editing ? 'Update booking' : 'Create booking'} />
    </form>
  )
}
