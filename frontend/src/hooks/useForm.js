import { useState } from 'react'

// Form state with client-side validation and server field errors.
export function useForm(initialValues, { validate, onSubmit }) {
  const [values, setValues] = useState(initialValues)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const change = (e) => {
    const { name, value, type, checked } = e.target
    setValues((v) => ({ ...v, [name]: type === 'checkbox' ? checked : value }))
  }

  const submit = async (e) => {
    e?.preventDefault()
    setFormError('')
    const found = validate ? validate(values) : {}
    setErrors(found)
    if (Object.keys(found).length) return
    setSubmitting(true)
    try {
      await onSubmit(values)
    } catch (err) {
      setErrors(err.errors ?? {})
      setFormError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return { values, setValues, errors, formError, submitting, change, submit }
}
