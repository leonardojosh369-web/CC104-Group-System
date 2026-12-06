# Deploying RoomSync online (Docker)

1. Push this folder to GitHub (the `Dockerfile` must be at the repository root).
2. On your host (Render, Railway, Fly.io, etc.) create a **Web Service from a Dockerfile**.
3. Set environment variables:
   - `ADMIN_USER` - your admin username
   - `ADMIN_PASSWORD` - a strong password (**never keep the default `change-this-password`**)
4. Attach a **persistent disk / volume mounted at `/data`**, otherwise all records are lost every redeploy.
5. The app listens on `$PORT` (default 8080). Open the service URL and sign in.

Do not commit passwords or `roomsync-data.json` to GitHub.
