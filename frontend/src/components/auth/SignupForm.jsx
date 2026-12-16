import { useState } from 'react'
import { validateSignup } from '../../utils/validators'
import Alert from '../common/Alert'
import Button from '../common/Button'
import FormField from '../common/FormField'
import PasswordInput from './PasswordInput'

const EMPTY = { fullName: '', email: '', password: '', confirmPassword: '' }

export default function SignupForm({ onSubmit }) {
  const [values, setValues] = useState(EMPTY)
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const change = (e) => setValues((v) => ({ ...v, [e.target.name]: e.target.value }))

  const submit = async (e) => {
    e.preventDefault()
    setServerError('')
    const found = validateSignup(values)
    setErrors(found)
    if (Object.keys(found).length) return
    setSubmitting(true)
    try {
      await onSubmit({ ...values, fullName: values.fullName.trim(), email: values.email.trim() })
    } catch (err) {
      setServerError(err.message)
      setErrors(err.errors ?? {})
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form onSubmit={submit} noValidate>
      <Alert type="error" message={serverError} />
      <FormField
        label="Full name"
        name="fullName"
        autoComplete="name"
        value={values.fullName}
        onChange={change}
        error={errors.fullName}
        autoFocus
      />
      <FormField
        label="Email address"
        name="email"
        type="email"
        autoComplete="email"
        value={values.email}
        onChange={change}
        error={errors.email}
      />
      <PasswordInput
        label="Password"
        name="password"
        autoComplete="new-password"
        value={values.password}
        onChange={change}
        error={errors.password}
        hint="At least 8 characters, including a letter and a number"
      />
      <PasswordInput
        label="Confirm password"
        name="confirmPassword"
        autoComplete="new-password"
        value={values.confirmPassword}
        onChange={change}
        error={errors.confirmPassword}
      />
      <Button type="submit" loading={submitting} className="btn-block">
        Create account
      </Button>
    </form>
  )
}
