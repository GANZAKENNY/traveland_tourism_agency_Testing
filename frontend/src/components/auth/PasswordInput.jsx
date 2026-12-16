import { useState } from 'react'
import FormField from '../common/FormField'

export default function PasswordInput({ label, name, error, hint, ...props }) {
  const [visible, setVisible] = useState(false)
  return (
    <FormField label={label} name={name} error={error} hint={hint}>
      <div className="password-input">
        <input id={`field-${name}`} name={name} type={visible ? 'text' : 'password'} aria-invalid={!!error} {...props} />
        <button type="button" className="link-btn" onClick={() => setVisible((v) => !v)}>
          {visible ? 'Hide' : 'Show'}
        </button>
      </div>
    </FormField>
  )
}
