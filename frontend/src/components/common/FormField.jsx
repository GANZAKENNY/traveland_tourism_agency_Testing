// Label + input (or custom children) + validation message.
export default function FormField({ label, name, error, hint, children, ...inputProps }) {
  const id = inputProps.id ?? `field-${name}`
  return (
    <div className={`form-field ${error ? 'has-error' : ''}`}>
      {label && <label htmlFor={id}>{label}</label>}
      {children ?? <input id={id} name={name} aria-invalid={!!error} {...inputProps} />}
      {hint && !error && <small className="hint">{hint}</small>}
      {error && <small className="field-error">{error}</small>}
    </div>
  )
}
