import FormField from './FormField'

export default function SelectField({ label, name, error, options, placeholder, ...props }) {
  return (
    <FormField label={label} name={name} error={error}>
      <select id={`field-${name}`} name={name} aria-invalid={!!error} {...props}>
        {placeholder !== undefined && <option value="">{placeholder}</option>}
        {options.map((o) => (
          <option key={o.value} value={o.value}>
            {o.label}
          </option>
        ))}
      </select>
    </FormField>
  )
}
