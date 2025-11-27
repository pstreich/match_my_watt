<template>
  <q-page class="q-pa-md">
    <q-btn flat icon="arrow_back" label="Back" @click="$router.back()" />

    <div class="row items-start q-mt-md">
      <q-card class="detail-card">
        <q-img :src="profile.photo" ratio="4/3" />
        <q-card-section>
          <div class="text-h5">{{ profile.name }} <span class="text-subtitle2">{{ profile.age }}</span></div>
          <div class="text-caption q-mt-sm">{{ profile.district }} • {{ profile.energy }} kWh/mo • <span v-if="profile.pricePerKwh">€{{ Number(profile.pricePerKwh).toFixed(3) }}/kWh</span></div>

          <div class="q-mt-md">This is a more detailed view for the selected profile. You can add additional fields here (contact info, availability, notes).</div>
          <div class="q-mt-lg row q-gutter-sm">
            <q-btn color="primary" label="Connect" @click="connect" />
            <q-btn flat label="Message" @click="message" />
          </div>
        </q-card-section>
      </q-card>
      <div class="q-mt-md">
        <div class="row q-gutter-md">
          <div style="flex:1">
              <load-curve-chart :entries="consumptionEntries" title="Consumption (last 24h)" unit="kW" color="#ef4444"></load-curve-chart>
              <div class="q-mt-sm text-caption">Consumption entries: {{ consumptionEntries.length }} — first: {{ consumptionEntries[0]?.startedAt || '-' }}</div>
          </div>
          <div style="flex:1">
              <load-curve-chart :entries="productionEntries" title="Production (last 24h)" unit="kW" color="#10b981"></load-curve-chart>
              <div class="q-mt-sm text-caption">Production entries: {{ productionEntries.length }} — first: {{ productionEntries[0]?.startedAt || '-' }}</div>
          </div>
        </div>
      </div>
    </div>
  </q-page>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { api } from 'boot/axios'
import { useRoute } from 'vue-router'
import LoadCurveChart from 'components/LoadCurveChart.vue'

const route = useRoute()
const profile = ref({ name: 'Unknown', photo: '', age: '', energy: '', district: '' })
const consumptionEntries = ref([])
const productionEntries = ref([])

async function load() {
  let id = route.params.id
  try {
    const res = await api.get(`/profiles`)
    const list = res.data

    if (!id || id === '0' || id === 'me') {
      // try to load current user id from localStorage
      const cur = localStorage.getItem('wthack_current_user_id')
      if (cur) id = cur
      else if (list && list.length > 0) id = String(list[0].id)
    }

    const found = list.find(p => String(p.id) === String(id))
    if (found) {
      if (found) {
        profile.value = { id: found.id, name: found.name, age: found.age, energy: found.energy, district: found.district, photo: found.photoUrl, pricePerKwh: found.pricePerKwh }
        // map loadcurve entries for charts
        consumptionEntries.value = (found.consumptionEntries || []).map(e => ({ value: e.value, startedAt: e.startedAt }))
        productionEntries.value = (found.productionEntries || []).map(e => ({ value: e.value, startedAt: e.startedAt }))
      }
    }
  } catch () { /* ignore */ }
}

function connect() { alert('Connection request sent') }
function message() { alert('Messaging not implemented') }

onMounted(load)
</script>

<style scoped>
.detail-card { max-width:720px }

@media (max-width: 720px) {
  .detail-card { width: 94vw }
  .detail-card q-img { height: auto }
}
</style>
