export const EMAIL_REGEX =
  /^[A-Za-z0-9_%+-]+(?:\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\.)+[A-Za-z]{2,}$/

export function isValidEmail(email) {
  return typeof email === 'string' && EMAIL_REGEX.test(email.trim())
}

export function getApiErrorMessage(data, fallback) {
  const firstFieldError = data?.fieldErrors
    ? Object.values(data.fieldErrors)[0]
    : null
  return firstFieldError || data?.message || fallback
}
