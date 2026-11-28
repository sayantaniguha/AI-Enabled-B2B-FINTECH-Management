# Invoice dashboard (React)

React 19 + MUI 7 single-page app, built with Vite. For what the app does and how the whole project fits
together, see the [main README](../README.md).

## Run it

Needs Node 20+ and the two APIs running: the servlet API on `http://localhost:8080/hrc` and the prediction
API on `http://127.0.0.1:5000`. The main README's [Getting Started](../README.md#-getting-started) shows
how to start them, including a quick start that needs no MySQL or Tomcat.

```bash
npm install
npm run dev        # http://localhost:3000
```

The API addresses can be changed in `.env.local` (see `.env.example`). Port 3000 matters: both APIs
allow CORS from `http://localhost:3000` by default.

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Dev server with hot reload |
| `npm test` | Vitest + Testing Library: the API client, formatting, and the dashboard flows against a mocked backend |
| `npm run lint` | ESLint, including the React hooks rules |
| `npm run build` | Production build into `dist/` |
| `npm run preview` | Serve the production build locally to check it |

## Docker and the live demo

The API addresses are fixed at build time through `VITE_API_URL` and `VITE_PREDICT_URL`:

- **Docker** (`docker compose up` from the repository root): `Dockerfile` builds the site with the relative
  addresses `/hrc` and `/ml`, and `nginx.conf` serves it and forwards those paths to the two API containers,
  so everything runs from the single address `http://localhost:3000`.
- **Live demo**: Render builds this folder as a static site, with the two APIs' public URLs set in
  [`render.yaml`](../render.yaml).

If an API takes more than a few seconds to answer, the dashboard explains that the free demo server may be
waking up.

## Structure

```
src/
  api.js                 all HTTP calls (servlet + prediction API) and error handling
  config.js              the two API addresses (from VITE_API_URL / VITE_PREDICT_URL)
  views/InvoiceDashboard owns the query, data, selection and the predict flow
  components/            table, dialogs, analytics bar lists, notifications
  test/                  unit and integration tests
Dockerfile, nginx.conf   production image used by docker compose
```
