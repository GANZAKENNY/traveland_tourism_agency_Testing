// Client-side checks that mirror the backend rules (REQ-SF42); the server re-validates everything.
export const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
export const PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/

export function validateSignup({ fullName, email, password, confirmPassword }) {
  const errors = {}
  if (!fullName.trim()) errors.fullName = 'Full name is required'
  if (!email.trim()) errors.email = 'Email is required'
  else if (!EMAIL_RE.test(email.trim())) errors.email = 'Email address is not valid'
  if (!password) errors.password = 'Password is required'
  else if (!PASSWORD_RE.test(password))
    errors.password = 'Password must be at least 8 characters and include a letter and a number'
  if (!confirmPassword) errors.confirmPassword = 'Please confirm your password'
  else if (password !== confirmPassword) errors.confirmPassword = 'Passwords do not match'
  return errors
}

export function validateLogin({ email, password }) {
  const errors = {}
  if (!email.trim()) errors.email = 'Email is required'
  else if (!EMAIL_RE.test(email.trim())) errors.email = 'Email address is not valid'
  if (!password) errors.password = 'Password is required'
  return errors
}

export function required(values, fields) {
  const errors = {}
  fields.forEach(([key, label]) => {
    const v = values[key]
    if (v === undefined || v === null || String(v).trim() === '') errors[key] = `${label} is required`
  })
  return errors
}
