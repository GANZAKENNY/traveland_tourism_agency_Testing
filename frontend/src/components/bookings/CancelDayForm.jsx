import { useForm } from '../../hooks/useForm'
import { required } from '../../utils/validators'
import Alert from '../common/Alert'
import FormActions from '../common/FormActions'
import FormField from '../common/FormField'
import SelectField from '../common/SelectField'

// REQ-SF36 / REQ-SF37: cancel every open booking of a guide on one date.
export default function CancelDayForm({ guides, onSubmit, onCancel }) {
  const { values, errors, formError, submitting, change, submit } = useForm(
    { tourGuideId: '', date: '' },
    {
      validate: (v) => required(v, [['tourGuideId', 'Tour guide'], ['date', 'Date']]),
      onSubmit: (v) => onSubmit(v.tourGuideId, v.date),
    },
  )
  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={formError} />
      <p className="muted">All BOOKED and PAID bookings of the guide on that day will be set to CANCELLED.</p>
      <SelectField
        label="Tour guide"
        name="tourGuideId"
        value={values.tourGuideId}
        onChange={change}
        error={errors.tourGuideId}
        placeholder="Select a tour guide"
        options={guides.map((g) => ({ value: g.id, label: `${g.firstName} ${g.lastName}` }))}
      />
      <FormField label="Date" name="date" type="date" value={values.date} onChange={change} error={errors.date} />
      <FormActions onCancel={onCancel} submitting={submitting} submitLabel="Cancel bookings" />
    </form>
  )
}
