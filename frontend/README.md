# frontend

The Vue 3 + Vite frontend of the hardware store: browsing and renting tools, workshops, accounts, and the employee
and manager pages. It talks to the Spring Boot backend in the repository root.

## Recommended IDE Setup

[VS Code](https://code.visualstudio.com/) + [Vue (Official)](https://marketplace.visualstudio.com/items?itemName=Vue.volar) (and disable Vetur).

## Recommended Browser Setup

- Chromium-based browsers (Chrome, Edge, Brave, etc.):
  - [Vue.js devtools](https://chromewebstore.google.com/detail/vuejs-devtools/nhdogjmejiglipccpnnnanhbledajbpd)
  - [Turn on Custom Object Formatter in Chrome DevTools](http://bit.ly/object-formatters)
- Firefox:
  - [Vue.js devtools](https://addons.mozilla.org/en-US/firefox/addon/vue-js-devtools/)
  - [Turn on Custom Object Formatter in Firefox DevTools](https://fxdx.dev/firefox-devtools-custom-object-formatters/)

## Customize configuration

See [Vite Configuration Reference](https://vite.dev/config/).

## Project Setup

```sh
npm install
```

### Compile and Hot-Reload for Development

```sh
npm run dev
```

### Pages

Log in at `/login`. The header shows the links for the account's roles, and the router sends anyone without the
role back to the home page (or to log in first).

| Who | Pages |
| --- | --- |
| Everyone | `/` (home), `/tools` (categories), `/tools/:category` (tools in a category), `/tools/:category/:id` (one tool: rent it, read its reviews), `/workshops`, `/login`, `/signup`, `/about` |
| Signed in | `/account` (profile and password), `/cart` (customers and employees) |
| Employee | `/employee/rentals` (rentals, with checkout and return under `/employee/rentals/:id`), `/employee/tools` (inspection, with verify and history under `/employee/tools/:id`) |
| Manager | `/manager/inventory` (tool types and tools), `/manager/workshops` (schedule and edit), `/manager/discounts` (loyalty discounts), `/manager/employees/new` (create an employee) |
| Customer | `/customer/rewards` (progress toward loyalty discounts) |

Each tool page (`/tools/:category/:id`) ends with its reviews, which everyone can read. Customers who have picked up
a rental of that tool can leave, edit or delete one 1–5 star review with an optional comment
(`components/reviews/ToolTypeReviews.vue`).

### Backend calls

Start the backend first (`./gradlew bootRun` from the repository root). Call backend endpoints through
`apiFetch` in `src/api.js`, e.g. `apiFetch('/tools')`. The dev server forwards every `/api/...` request to
`http://localhost:8080` without the `/api` prefix, so new endpoints need no proxy changes.

For JSON endpoints, use the helpers in the same file:

- `apiGet(path)`, `apiPost(path, body)`, `apiPut(path, body)` and `apiDelete(path)` return the response's JSON body
  (`null` for a 204 No Content).
- For lower-level control, `apiSend(path, method, body)` returns the raw response; pass it to `readJson(response)`.

Every request other than a GET needs a CSRF token, which these helpers fetch for you. Dates are sent and received
as plain `yyyy-MM-dd` strings; use `today()`, `formatDate()` and `dayBefore()` from `src/utils/dates.js`. On failure the helpers
throw an `ApiError`. Its `messages` are the backend's error messages, ready to show with
`components/common/ErrorMessage.vue`. See `src/services/rentals.js` and `src/api/inventory.js` for examples.

### Colours (NFR4)

Use only the colour variables in `src/assets/theme.css`, e.g. `var(--color-primary)`. To add a colour, add it
there and add its pairs to `scripts/check-contrast.js`, then run `npm run check:contrast`.

Before writing your own button, message, table or card styles, reuse the shared classes in
`src/assets/components.css`, such as `.button`, `.button-danger`, `.message-error`, `.data-table` and `.choice`
(a checkbox or radio button with its label). They only use
checked colour pairs, so a component's own styles only need layout. A `<form>` inside a `.card` (or a `form.card`)
automatically gets the shared "paper" form style: a pale tint, a tape strip and a folded corner. See the
[Accessibility (NFR4) wiki page](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/Accessibility-NFR4).

### Compile and Minify for Production

```sh
npm run build
```

### Lint with [ESLint](https://eslint.org/)

```sh
npm run lint
```

### Test and check colours

```sh
npm run test:frontend   # Vitest component tests in tests/
npm run check:contrast  # NFR4 colour pairs from scripts/check-contrast.js
```

The frontend CI job runs these checks and the production build.

### Customer workshops and accounts

The customer workshop flow is available at `/workshops`. It loads the workshop list and details from the backend and sends registration with the simulated payment token; no real payment is taken. Signup is at `/signup`, profile and password changes are at `/account`, and managers can create employees at `/manager/employees/new`. API writes use the shared session and CSRF helper. Username and password changes invalidate the current session, so the user must log in again.
