export const EMAIL_REGEX =
  /^[A-Za-z0-9_%+-]+(?:\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\.)+[A-Za-z]{2,}$/

export const PASSWORD_REGEX =
  /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9\s])\S{6,72}$/

export const PASSWORD_ERROR_MESSAGE =
  'Password must be at least 6 characters long with uppercase, lowercase, number, special character, and no spaces'

export function isValidEmail(email) {
  return typeof email === 'string' && EMAIL_REGEX.test(email.trim())
}

export function isStrongPassword(password) {
  return typeof password === 'string' && PASSWORD_REGEX.test(password)
}

export function getApiErrorMessage(data, fallback) {
  const firstFieldError = data?.fieldErrors
    ? Object.values(data.fieldErrors)[0]
    : null
  return firstFieldError || data?.message || fallback
}
