// Checks the palette in src/assets/theme.css against NFR4 (WCAG 2 contrast ratios).
import { readFileSync } from 'node:fs'

const NORMAL_TEXT = 4.5
const NON_TEXT = 3

// [foreground, background, minimum ratio]
const PAIRS = [
  ['text', 'surface', NORMAL_TEXT],
  ['text', 'background', NORMAL_TEXT],
  ['heading', 'surface', NORMAL_TEXT],
  ['heading', 'background', NORMAL_TEXT],
  ['text-muted', 'surface', NORMAL_TEXT],
  ['text-muted', 'background', NORMAL_TEXT],
  ['primary', 'surface', NORMAL_TEXT],
  ['primary', 'background', NORMAL_TEXT],
  ['on-primary', 'primary', NORMAL_TEXT],
  ['on-primary', 'primary-hover', NORMAL_TEXT],
  ['error', 'surface', NORMAL_TEXT],
  ['error', 'error-background', NORMAL_TEXT],
  ['success', 'surface', NORMAL_TEXT],
  ['success', 'success-background', NORMAL_TEXT],
  ['warning', 'surface', NORMAL_TEXT],
  ['warning', 'warning-background', NORMAL_TEXT],
  ['on-primary', 'error', NORMAL_TEXT],
  ['on-primary', 'danger-hover', NORMAL_TEXT],
  ['disabled-text', 'disabled-background', NORMAL_TEXT],
  ['input-border', 'surface', NON_TEXT],
  ['focus', 'surface', NON_TEXT],
  ['focus', 'background', NON_TEXT],
]

const css = readFileSync(new URL('../src/assets/theme.css', import.meta.url), 'utf8')
const colors = Object.fromEntries(
  [...css.matchAll(/--color-([\w-]+):\s*(#[0-9a-fA-F]{6})\s*;/g)].map((m) => [m[1], m[2]]),
)

function luminance(hex) {
  const channels = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255)
  const [r, g, b] = channels.map((c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4))
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

function contrast(a, b) {
  const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x)
  return (light + 0.05) / (dark + 0.05)
}

let failed = false
for (const [fg, bg, min] of PAIRS) {
  if (!colors[fg] || !colors[bg]) {
    console.error(`MISSING --color-${!colors[fg] ? fg : bg} in theme.css`)
    failed = true
    continue
  }
  const ratio = contrast(colors[fg], colors[bg])
  const ok = ratio >= min
  if (!ok) failed = true
  console.log(`${ok ? 'OK  ' : 'FAIL'} ${ratio.toFixed(2)}:1 (min ${min}:1)  ${fg} on ${bg}`)
}
process.exit(failed ? 1 : 0)
