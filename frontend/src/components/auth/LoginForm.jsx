import { useState } from 'react'
import { validateLogin } from '../../utils/validators'
import Alert from '../common/Alert'
import Button from '../common/Button'
import FormField from '../common/FormField'
import PasswordInput from './PasswordInput'

export default function LoginForm({ onSubmit }) {
  const [values, setValues] = useState({ email: '', password: '' })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const change = (e) => setValues((v) => ({ ...v, [e.target.name]: e.target.value }))

  const submit = async (e) => {
    e.preventDefault()
    setServerError('')
    const found = validateLogin(values)
    setErrors(found)
    if (Object.keys(found).length) return
    setSubmitting(true)
    try {
      await onSubmit({ email: values.email.trim(), password: values.password })
    } catch (err) {
      // the backend sends one generic message for bad credentials (REQ-SF47)
      setServerError(err.message)
      setErrors(err.errors ?? {})
      setValues((v) => ({ ...v, password: '' }))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={serverError} />
      <FormField
        label="Email address"
        name="email"
        type="email"
        autoComplete="email"
        value={values.email}
        onChange={change}
        error={errors.email}
        autoFocus
      />
      <PasswordInput
        label="Password"
        name="password"
        autoComplete="current-password"
        value={values.password}
        onChange={change}
        error={errors.password}
      />
      <Button type="submit" loading={submitting} className="btn-block">
        Log in
      </Button>
    </form>
  )
}
