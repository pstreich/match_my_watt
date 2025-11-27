<template>
  <q-page class="row items-center justify-evenly swipe-page">
    <div class="column items-center profile-column" style="max-width:420px; width:100%">
        <q-banner dense class="q-mb-md bg-red-1 text-red-10" v-if="errorMessage">
          <div class="row items-center justify-between" style="width:100%">
            <div>{{ errorMessage }}</div>
            <div>
              <q-btn dense flat label="Retry" color="white" @click="fetchProfiles" />
            </div>
          </div>
        </q-banner>

            <div class="relative">
              <div class="q-mt-md">
                <ProfileModal :inline="true" :profile="currentProfile" @connect="onConnect" @message="onMessage" />
              </div>
            </div>

      <div class="row q-mt-md items-center justify-between action-row">
        <q-btn unelevated rounded color="negative" icon="close" label="Nope" @click="swipe(false)" class="action-btn no" />
        <q-btn unelevated rounded color="orange" icon="star" label="Maybe" @click="maybe()" class="action-btn maybe" />
        <q-btn unelevated rounded color="positive" icon="favorite" label="Like" @click="swipe(true)" class="action-btn yes" />
      </div>

      <div class="q-mt-sm text-caption">Profiles left: {{ remaining }}</div>
    </div>

    <!-- Matches column removed from swipe page to keep swipe focused -->
  
  
  </q-page>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import ProfileCard from 'components/ProfileCard.vue'
import ProfileModal from 'components/ProfileModal.vue'
import { api } from 'boot/axios'

const sampleProfiles = [
  { id: 1, name: 'Claire', age: 32, energy: 420, district: 'Luxembourg-City', photo: 'https://picsum.photos/seed/claire/400/600' },
  { id: 2, name: 'Marc', age: 28, energy: 250, district: 'Esch-sur-Alzette', photo: 'https://picsum.photos/seed/marc/400/600' },
  { id: 3, name: 'Sophie', age: 40, energy: 600, district: 'Differdange', photo: 'https://picsum.photos/seed/sophie/400/600' },
  { id: 4, name: 'Luc', age: 35, energy: 300, district: 'Dudelange', photo: 'https://picsum.photos/seed/luc/400/600' },
]

const profiles = ref([...sampleProfiles])
const index = ref(0)
const matches = ref([])
const loading = ref(false)
const errorMessage = ref('')

const currentProfile = computed(() => profiles.value[index.value] || null)
const remaining = computed(() => Math.max(0, profiles.value.length - index.value))

function loadMatches() {
  try {
    matches.value = JSON.parse(localStorage.getItem('wthack_matches') || '[]')
  } catch (e) { matches.value = [] }
}

function saveMatches() {
  localStorage.setItem('wthack_matches', JSON.stringify(matches.value))
}

function swipe(like) {
  const p = currentProfile.value
  if (!p) return
  if (like) {
    // simple: add if not already matched
    if (!matches.value.find(m => m.id === p.id)) {
      matches.value.unshift(p)
      saveMatches()
    }
  }
  index.value++
}

function maybe() {
  // leave for later: just move on for now
  index.value++
}

onMounted(() => {
  loadMatches()
  fetchProfiles()
})

function onConnect(profile) {
  if (!matches.value.find(m => m.id === profile.id)) {
    matches.value.unshift(profile)
    saveMatches()
  }
  // when inline, we keep showing the profile; no modal to close
}

function onMessage(profile) {
  alert(`Messaging ${profile.name} is not implemented yet.`)
}

async function fetchProfiles() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await api.get('/profiles')
    const data = res.data
    // map backend User shape to frontend shape (photoUrl -> photo)
    profiles.value = data.map(p => ({
      id: p.id,
      name: p.name,
      age: p.age,
      energy: p.energy,
      district: p.district,
      photo: p.photoUrl || p.photo || '',
      pricePerKwh: p.pricePerKwh || p.price || 0
    }))
    index.value = 0
  } catch (err) {
    console.warn('Could not fetch profiles from backend, using local samples', err)
    errorMessage.value = 'Unable to load profiles from server. Showing local samples.'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.relative { position: relative }
.q-page { padding: 20px }
.action-row { gap: 12px }
.action-btn { min-width: 100px }
.action-btn.no { background: #ffecec; color: #b00020 }
.action-btn.maybe { background: #fff4e6; color: #ff8c42 }
.action-btn.yes { background: #e6ffef; color: #007a3d }
.matches-list .q-item { transition: transform 160ms, box-shadow 160ms }
.matches-list .q-item:hover { transform: translateX(6px); box-shadow: 0 6px 18px rgba(10,30,50,0.06) }
.shadow-avatar img { object-fit: cover }
.match-name { font-weight: 600 }
.match-caption { color: rgba(0,0,0,0.6) }

@media (max-width: 720px) {
  .swipe-page { flex-direction: column; align-items: stretch }
  .profile-column { width: 100%; max-width: 100% }
  .matches-column { width: 100%; max-width: 100%; margin-top: 18px }
  .action-row { justify-content: space-around }
  .action-btn { min-width: 80px }
}
</style>
