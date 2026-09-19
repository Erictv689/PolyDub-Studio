# PolyDub Vbee Batch backend

HTTPS callback bridge for the documented Vbee Batch TTS API.

Required Railway variables:
- `DATABASE_URL` from Railway PostgreSQL
- `PUBLIC_BASE_URL` set to the deployed HTTPS origin
- `NODE_ENV=production`

The backend forwards App ID and Bearer token only for job creation and does not store them. It stores a hash of the device owner secret, Vbee request ID, status and result URL. Never enable request-body or authorization-header logging.
