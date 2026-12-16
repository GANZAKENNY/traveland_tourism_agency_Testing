import Button from './Button'

export default function FormActions({ onCancel, submitting, submitLabel = 'Save' }) {
  return (
    <div className="form-actions">
      {onCancel && (
        <Button type="button" variant="secondary" onClick={onCancel}>
          Cancel
        </Button>
      )}
      <Button type="submit" loading={submitting}>
        {submitLabel}
      </Button>
    </div>
  )
}
