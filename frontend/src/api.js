// Thin API client for the FlashPay backend.
const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080'

async function handle(res) {
  if (!res.ok) {
    let detail = `${res.status} ${res.statusText}`
    try {
      const body = await res.json()
      detail = body.detail || body.title || detail
    } catch (_) {
      /* non-JSON error body */
    }
    throw new Error(detail)
  }
  return res.status === 204 ? null : res.json()
}

export const api = {
  listAccounts() {
    return fetch(`${BASE}/api/accounts`).then(handle)
  },

  ledger(accountId) {
    return fetch(`${BASE}/api/accounts/${accountId}/ledger`).then(handle)
  },

  history(limit = 25) {
    return fetch(`${BASE}/api/transfers?limit=${limit}`).then(handle)
  },

  // The Idempotency-Key is generated once per submit attempt and reused on retry,
  // so a double-click or a network retry never moves money twice.
  transfer({ sourceAccountId, destinationAccountId, amount, idempotencyKey }) {
    return fetch(`${BASE}/api/transfers`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Idempotency-Key': idempotencyKey,
      },
      body: JSON.stringify({ sourceAccountId, destinationAccountId, amount }),
    }).then(handle)
  },
}

export function newIdempotencyKey() {
  return crypto.randomUUID()
}

export function formatCRC(amount) {
  return new Intl.NumberFormat('es-CR', {
    style: 'currency',
    currency: 'CRC',
    minimumFractionDigits: 2,
  }).format(amount)
}
