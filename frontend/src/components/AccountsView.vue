<script setup>
import { ref } from 'vue'
import { api, formatCRC } from '../api.js'

const props = defineProps({ accounts: Array })
const emit = defineEmits(['refresh'])

const openId = ref(null)
const ledger = ref([])
const loadingLedger = ref(false)

function initials(name) {
  return name.split(' ').map(p => p[0]).slice(0, 2).join('').toUpperCase()
}

async function toggle(account) {
  if (openId.value === account.id) {
    openId.value = null
    return
  }
  openId.value = account.id
  loadingLedger.value = true
  try {
    ledger.value = await api.ledger(account.id)
  } finally {
    loadingLedger.value = false
  }
}
</script>

<template>
  <div class="card">
    <div class="card-title">Cuentas — saldo derivado del ledger</div>

    <div v-for="a in accounts" :key="a.id">
      <div class="account" :class="{ open: openId === a.id }" @click="toggle(a)" style="cursor: pointer">
        <div class="who">
          <div class="avatar">{{ initials(a.ownerName) }}</div>
          <div>
            <div class="name">{{ a.ownerName }}</div>
            <div class="ccy">{{ a.currency }} · rev. {{ a.version }}</div>
          </div>
        </div>
        <div style="display: flex; align-items: center">
          <div class="bal">{{ formatCRC(a.balance) }}</div>
          <svg class="chev" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m9 6 6 6-6 6" /></svg>
        </div>
      </div>

      <div v-if="openId === a.id" class="subcard">
        <div class="card-title">Asientos contables</div>
        <div v-if="loadingLedger" class="empty">Cargando…</div>
        <div v-else-if="ledger.length === 0" class="empty">Sin movimientos todavía.</div>
        <div v-else>
          <div class="row" v-for="e in ledger" :key="e.id">
            <div>
              <span class="tag" :class="e.direction === 'DEBIT' ? 'debit' : 'credit'">{{ e.direction }}</span>
              <div class="meta">{{ new Date(e.createdAt).toLocaleString('es-CR') }}</div>
            </div>
            <div class="amount" :class="e.direction === 'DEBIT' ? 'debit' : 'credit'">
              {{ e.direction === 'DEBIT' ? '−' : '+' }}{{ formatCRC(e.amount) }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <p class="hint">
      El saldo nunca se edita a mano: es la suma de los asientos. Cada transferencia genera
      un <code>DEBIT</code> en origen y un <code>CREDIT</code> en destino (doble entrada).
    </p>
  </div>
</template>
