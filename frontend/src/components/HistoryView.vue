<script setup>
import { ref, onMounted } from 'vue'
import { api, formatCRC } from '../api.js'

const props = defineProps({ accounts: Array })
const transfers = ref([])
const loading = ref(true)

function name(id) {
  return props.accounts.find(a => a.id === id)?.ownerName || id.slice(0, 8)
}

async function load() {
  loading.value = true
  try {
    transfers.value = await api.history(50)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="card">
    <div class="card-title">Historial de transferencias</div>

    <div v-if="loading" class="empty">Cargando…</div>
    <div v-else-if="transfers.length === 0" class="empty">
      Todavía no hay transferencias. Iniciá la primera en la pestaña Transferir.
    </div>
    <div v-else>
      <div class="row" v-for="t in transfers" :key="t.id">
        <div>
          <div class="parties">
            {{ name(t.sourceAccountId) }}<span class="arrow">→</span>{{ name(t.destinationAccountId) }}
          </div>
          <div class="meta">{{ new Date(t.createdAt).toLocaleString('es-CR') }} · ref. {{ t.id.slice(0, 8) }}</div>
        </div>
        <div style="text-align: right; display: flex; flex-direction: column; align-items: flex-end; gap: 6px">
          <div class="amount credit">{{ formatCRC(t.amount) }}</div>
          <span class="tag completed">{{ t.status }}</span>
        </div>
      </div>
    </div>
  </div>
</template>
