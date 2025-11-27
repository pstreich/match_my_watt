<template>
  <q-page class="q-pa-md">
    <div class="row items-start justify-center">
      <div style="max-width:720px; width:100%">
        <div class="row items-center justify-between q-mb-md">
          <div class="text-h5">Your Matches</div>
          <div>
            <div v-if="matches.length === 0" class="q-pa-md text-center text-caption">No matches yet. Go to Swipe to like profiles.</div>
          </div>
        </div>
  
      <ProfileModal :model-value="modalVisible" :profile="selectedProfile" @update:modelValue="modalVisible = $event" @connect="onConnect" @message="onMessage" />
          </div>
        </div>

        <div class="matches-grid">
              <q-card v-for="m in matches" :key="m.id" class="match-card q-ma-sm" clickable @click="viewProfile(m)">
            <q-card-section class="row items-center">
              <q-avatar size="64px" class="q-mr-md shadow-avatar"><img :src="m.photo" /></q-avatar>
              <div>
                <div class="text-subtitle1">{{ m.name }}</div>
                <div class="text-caption">{{ m.district }} • {{ m.energy }} kWh/mo <span v-if="m.pricePerKwh">• €{{ Number(m.pricePerKwh).toFixed(3) }}/kWh</span></div>
              </div>
            </q-card-section>
          </q-card>
        </div>
        <div v-if="matches.length === 0" class="q-pa-md text-center text-caption">No matches yet. Go to Swipe to like profiles.</div>
  </q-page>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import ProfileModal from 'components/ProfileModal.vue'

const router = useRouter()
const matches = ref([])
const selectedProfile = ref(null)
const modalVisible = ref(false)

function loadMatches() {
  try {
    matches.value = JSON.parse(localStorage.getItem('wthack_matches') || '[]')
  } catch (e) { matches.value = [] }
}

function viewProfile(profile) {
  selectedProfile.value = profile
  modalVisible.value = true
}

function onConnect(p) {
  // placeholder: already a match
  alert(`Connection request sent to ${p.name}`)
  modalVisible.value = false
}

function onMessage(p) { alert('Messaging not implemented') }

onMounted(() => loadMatches())
</script>

<style scoped>
.q-page { padding-top: 24px }
.matches-grid { display:flex; flex-wrap:wrap; gap:12px }
.match-card { width:100%; max-width:680px; border-radius:10px; box-shadow:0 8px 22px rgba(10,30,50,0.06) }
.shadow-avatar img { object-fit:cover }

@media (max-width: 700px) {
  .matches-grid { flex-direction: column; gap: 10px }
  .match-card { max-width: 100% }
}
</style>
