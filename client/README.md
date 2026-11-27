# Invoice dashboard (React)

React 19 + MUI 7 single-page app, built with Vite.

## Run it

Needs Node 20+ and the two APIs running:

- Servlet API on `http://localhost:8080/hrc`. For a quick local run without MySQL or Tomcat, start it on
  embedded Tomcat + H2: see `server/Servlet/hrc/src/test/java/com/invoicemanager/DevServer.java`.
- Flask prediction API on `http://127.0.0.1:5000` (`python server/Flask/app.py`).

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

## Structure

```
src/
  api.js                 all HTTP calls (servlet + prediction API) and error handling
  views/InvoiceDashboard owns the query, data, selection and the predict flow
  components/            table, dialogs, analytics bar lists, notifications
  test/                  unit and integration tests
```
