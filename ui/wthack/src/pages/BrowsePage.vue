<template>
  <q-page class="q-pa-md">
    <div class="row items-center justify-between">
      <div class="text-h5">Browse Profiles</div>
      <q-btn flat label="Refresh" @click="load" icon="refresh" />
    </div>

    <div class="q-mt-md grid-list">
      <q-card v-for="p in profiles" :key="p.id" class="browse-card" clickable @click="openProfile(p)">
        <q-img :src="p.photo" ratio="4/3" />
        <q-card-section>
          <div class="text-subtitle1">{{ p.name }} <span class="text-subtitle2">{{ p.age }}</span></div>
          <div class="text-caption">{{ p.district }} • {{ p.energy }} kWh/mo <span v-if="p.pricePerKwh">• €{{ Number(p.pricePerKwh).toFixed(3) }}/kWh</span></div>
        </q-card-section>
      </q-card>
    </div>

    <ProfileModal :model-value="modalVisible" :profile="selectedProfile" @update:modelValue="modalVisible = $event" @connect="onConnect" @message="onMessage" />
  </q-page>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { api } from 'boot/axios'
import ProfileModal from 'components/ProfileModal.vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const profiles = ref([])
const selectedProfile = ref(null)
const modalVisible = ref(false)

async function load() {
  try {
    const res = await api.get('/profiles')
    profiles.value = res.data.map(p => ({ id: p.id, name: p.name, age: p.age, energy: p.energy, district: p.district, photo: p.photoUrl, pricePerKwh: p.pricePerKwh || p.price }))
  } catch (err) { console.warn('Failed to load profiles', err) }
}

function openProfile(p) {
  selectedProfile.value = p
  modalVisible.value = true
}

function onConnect(profile) { console.log('connect', profile); modalVisible.value = false; }
function onMessage(profile) { console.log('message', profile); }

onMounted(load)
</script>

<style scoped>
.grid-list { display:grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 12px; margin-top: 12px }
.browse-card { border-radius: 10px; overflow: hidden }
.browse-card img { object-fit: cover }

@media (max-width: 640px) {
  .grid-list { grid-template-columns: 1fr }
}
</style>
