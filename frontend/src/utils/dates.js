// Today's date as yyyy-MM-dd in the user's time zone. toISOString() would use UTC,
// which is already tomorrow in Montreal every evening and the backend would reject it as a future date.
export function today() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

// Formats a yyyy-MM-dd date from the backend for display, e.g. "Oct 1, 2026".
export function formatDate(value) {
  if (!value) return '—'
  const [year, month, day] = value.split('-').map(Number)
  return new Date(year, month - 1, day).toLocaleDateString('en-CA', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  })
}

// Formats two yyyy-MM-dd dates as a short month/day/year range, e.g. "12/1/2026 - 12/4/2026".
export function formatDateRange(start, end) {
  const short = (value) => {
    const [year, month, day] = value.split('-').map(Number)
    return `${month}/${day}/${year}`
  }
  return `${short(start)} - ${short(end)}`
}

// The day before a yyyy-MM-dd date, e.g. the last day a discount applies, since its end date is excluded.
export function dayBefore(value) {
  const [year, month, day] = value.split('-').map(Number)
  const date = new Date(year, month - 1, day - 1)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}
