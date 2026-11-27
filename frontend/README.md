# frontend

This template should help get you started developing with Vue 3 in Vite.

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

### Backend calls

Start the backend first (`./gradlew bootRun` from the repository root). Call backend endpoints through
`apiFetch` in `src/api.js`, e.g. `apiFetch('/tools')`. The dev server forwards every `/api/...` request to
`http://localhost:8080` without the `/api` prefix, so new endpoints need no proxy changes.

For JSON endpoints, use `apiGet(path)` and `apiPost(path, body)` from the same file. `apiPost` adds the CSRF token
the backend requires on every POST. Both throw an `ApiError` whose `messages` are the backend's error messages,
ready to show with `components/common/ErrorMessage.vue`. See `src/services/rentals.js` for an example.

### Colours (NFR4)

Use only the colour variables in `src/assets/theme.css`, e.g. `var(--color-primary)`. To add a colour, add it
there and add its pairs to `scripts/check-contrast.js`, then run `npm run check:contrast`. See the
[Accessibility (NFR4) wiki page](https://github.com/McGill-ECSE321-F26/ecse321-project-07/wiki/Accessibility-NFR4).

### Compile and Minify for Production

```sh
npm run build
```

### Lint with [ESLint](https://eslint.org/)

```sh
npm run lint
```
