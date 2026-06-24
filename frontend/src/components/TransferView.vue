<script setup>
import { ref, computed, watch } from 'vue'
import { api, newIdempotencyKey, formatCRC } from '../api.js'

const props = defineProps({ accounts: Array })
const emit = defineEmits(['done'])

const source = ref('')
const destination = ref('')
const amount = ref('')
const submitting = ref(false)
const result = ref(null) // { type: 'ok' | 'replay' | 'err', message }

// One key per filled-in form. It stays stable across retries/double-clicks, and
// only rotates once a transfer actually succeeds — that's what idempotency needs.
let idempotencyKey = newIdempotencyKey()

watch([source, destination, amount], () => {
  if (result.value?.type === 'err') result.value = null
})

const canSubmit = computed(() =>
  source.value && destination.value && source.value !== destination.value && Number(amount.value) > 0
)

async function submit() {
  if (!canSubmit.value || submitting.value) return
  submitting.value = true
  result.value = null
  try {
    const res = await api.transfer({
      sourceAccountId: source.value,
      destinationAccountId: destination.value,
      amount: Number(amount.value),
      idempotencyKey,
    })
    result.value = res.replayed
      ? { type: 'replay', message: `Petición repetida (misma llave): no se movió dinero de nuevo. Transferencia ${res.id.slice(0, 8)}.` }
      : { type: 'ok', message: `Transferencia completada: ${formatCRC(res.amount)}. ID ${res.id.slice(0, 8)}.` }
    if (!res.replayed) {
      amount.value = ''
      idempotencyKey = newIdempotencyKey() // new operation gets a fresh key
    }
    emit('done')
  } catch (e) {
    result.value = { type: 'err', message: e.message }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="card">
    <div class="card-title">Nueva transferencia</div>

    <label>Cuenta de origen</label>
    <div class="field">
      <select v-model="source">
        <option value="" disabled>Seleccioná una cuenta…</option>
        <option v-for="a in accounts" :key="a.id" :value="a.id">
          {{ a.ownerName }} — {{ formatCRC(a.balance) }}
        </option>
      </select>
      <svg class="caret" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6" /></svg>
    </div>

    <div class="swap">
      <span aria-hidden="true">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14" /><path d="m19 12-7 7-7-7" /></svg>
      </span>
    </div>

    <label>Cuenta de destino</label>
    <div class="field">
      <select v-model="destination">
        <option value="" disabled>Seleccioná una cuenta…</option>
        <option v-for="a in accounts" :key="a.id" :value="a.id" :disabled="a.id === source">
          {{ a.ownerName }} — {{ formatCRC(a.balance) }}
        </option>
      </select>
      <svg class="caret" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6" /></svg>
    </div>

    <label>Monto (CRC)</label>
    <input v-model="amount" type="number" min="0.01" step="0.01" placeholder="0.00" />

    <button class="btn" :disabled="!canSubmit || submitting" @click="submit">
      <svg v-if="!submitting" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14" /><path d="m13 6 6 6-6 6" /></svg>
      {{ submitting ? 'Procesando…' : 'Confirmar transferencia' }}
    </button>

    <div v-if="result" class="alert" :class="{ ok: result.type === 'ok', replay: result.type === 'replay', err: result.type === 'err' }">
      <svg class="ico" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
        <template v-if="result.type === 'ok'"><path d="M20 6 9 17l-5-5" /></template>
        <template v-else-if="result.type === 'replay'"><path d="M3 12a9 9 0 1 0 3-6.7L3 8" /><path d="M3 3v5h5" /></template>
        <template v-else><circle cx="12" cy="12" r="9" /><path d="M12 8v5" /><path d="M12 16.5v.5" /></template>
      </svg>
      <span>{{ result.message }}</span>
    </div>

    <p class="hint">
      Cada envío lleva un <code>Idempotency-Key</code> único. Hacé doble-click o reintentá:
      el backend devuelve el mismo resultado sin volver a mover plata.
    </p>
  </div>
</template>
