<script setup>
import { ref, onMounted, provide } from 'vue'
import { api } from './api.js'
import AccountsView from './components/AccountsView.vue'
import TransferView from './components/TransferView.vue'
import HistoryView from './components/HistoryView.vue'

const tab = ref('transfer')
const accounts = ref([])
const loadError = ref(null)

async function loadAccounts() {
  try {
    accounts.value = await api.listAccounts()
    loadError.value = null
  } catch (e) {
    loadError.value = e.message
  }
}

// Child views call this after a transfer so balances + history stay fresh.
provide('refresh', loadAccounts)

onMounted(loadAccounts)
</script>

<template>
  <div class="shell">
    <header class="masthead">
      <div class="brand">
        <span class="mark" aria-hidden="true">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none">
            <path d="M13 2 4 14h6l-1 8 9-12h-6l1-8Z" fill="currentColor" />
          </svg>
        </span>
        <div>
          <h1>Flash<span class="accent">Pay</span></h1>
          <span class="sub">Payments Core</span>
        </div>
      </div>
      <span class="status"><span class="dot"></span> Sandbox · En vivo</span>
    </header>

    <p class="lede">
      Liquidación de transferencias instantáneas estilo SINPE sobre un
      <em>ledger de doble entrada</em>, con idempotencia y control de concurrencia de grado bancario.
    </p>

    <nav class="tabs">
      <button :class="{ active: tab === 'accounts' }" @click="tab = 'accounts'">Cuentas</button>
      <button :class="{ active: tab === 'transfer' }" @click="tab = 'transfer'">Transferir</button>
      <button :class="{ active: tab === 'history' }" @click="tab = 'history'">Historial</button>
    </nav>

    <div v-if="loadError" class="alert err">
      <svg class="ico" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
        <path d="M12 8v5" /><path d="M12 16.5v.5" /><circle cx="12" cy="12" r="9" />
      </svg>
      <span>No se pudo conectar con la API: {{ loadError }}. Verificá que el backend esté disponible.</span>
    </div>

    <AccountsView v-if="tab === 'accounts'" :accounts="accounts" @refresh="loadAccounts" />
    <TransferView v-else-if="tab === 'transfer'" :accounts="accounts" @done="loadAccounts" />
    <HistoryView v-else :accounts="accounts" />

    <footer>
      <span>FlashPay — Luis Felipe Bolaños Dixon</span>
      <a href="https://github.com/Lubodi-Code" target="_blank" rel="noopener">github.com/Lubodi-Code</a>
    </footer>
  </div>
</template>
