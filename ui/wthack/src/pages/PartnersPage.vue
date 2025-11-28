<template>
  <q-page class="q-pa-md">
    <div class="row items-center justify-between q-mb-md">
      <div class="text-h5">Find Energy Sharing Partners</div>
      <q-btn flat label="Refresh" @click="loadPartners" icon="refresh" :loading="loading" />
    </div>

    <!-- User Selection -->
    <q-card class="q-mb-md">
      <q-card-section>
        <div class="text-subtitle2 q-mb-sm">Select Your Profile</div>
        <q-select
          v-model="selectedUserId"
          :options="userOptions"
          option-value="value"
          option-label="label"
          outlined
          dense
          @update:model-value="loadPartners"
        />
      </q-card-section>
    </q-card>

    <!-- Loading State -->
    <div v-if="loading" class="text-center q-pa-xl">
      <q-spinner color="primary" size="50px" />
      <div class="q-mt-md text-grey-7">Finding potential partners...</div>
    </div>

    <!-- Error State -->
    <q-banner v-else-if="error" class="bg-negative text-white" rounded>
      <template v-slot:avatar>
        <q-icon name="error" />
      </template>
      {{ errorMessage }}
    </q-banner>

    <!-- No Data State -->
    <q-banner v-else-if="noLoadCurveData" class="bg-warning text-white" rounded>
      <template v-slot:avatar>
        <q-icon name="warning" />
      </template>
      Please upload your load curve data first to find partners.
      <template v-slot:action>
        <q-btn flat label="Upload Data" @click="goToProfile" />
      </template>
    </q-banner>

    <!-- No Matches State -->
    <q-banner v-else-if="partners.length === 0 && !loading" class="bg-info text-white" rounded>
      <template v-slot:avatar>
        <q-icon name="info" />
      </template>
      No potential partners found in your district at this time.
    </q-banner>

    <!-- Partners List -->
    <div v-else class="partners-grid">
      <q-card
        v-for="match in partners"
        :key="match.partner.id"
        class="partner-card"
        @click="viewPartnerDetail(match)"
      >
        <q-img :src="match.partner.photoUrl" ratio="4/3" class="partner-img">
          <div class="absolute-top-right q-pa-sm">
            <q-badge color="green" class="text-bold">
              {{ formatEnergy(match.shareableEnergyKwh) }} kWh
            </q-badge>
          </div>
        </q-img>

        <q-card-section>
          <div class="text-h6">{{ match.partner.name }}</div>
          <div class="text-caption text-grey-7 q-mb-sm">
            {{ match.partner.district }} • Age {{ match.partner.age }}
          </div>

          <q-separator class="q-my-sm" />

          <!-- Savings Information -->
          <div class="savings-section">
            <div class="text-subtitle2 text-primary q-mb-xs">
              💰 Your Potential Savings
            </div>
            <div class="savings-amount text-bold text-positive">
              €{{ formatMoney(match.requesterSavings) }}/year
            </div>

            <div class="text-caption text-grey-7 q-mt-sm">
              Partner saves: €{{ formatMoney(match.partnerSavings) }}/year
            </div>
          </div>

          <q-separator class="q-my-sm" />

          <!-- Energy Details -->
          <div class="energy-details">
            <div class="detail-row">
              <q-icon name="bolt" color="amber" size="xs" />
              <span class="text-caption">Shareable Energy: {{ formatEnergy(match.shareableEnergyKwh) }} kWh/year</span>
            </div>
          </div>
        </q-card-section>

        <q-card-actions align="right">
          <q-btn flat color="primary" label="View Details" @click.stop="viewPartnerDetail(match)" />
          <q-btn color="primary" label="Connect" @click.stop="connectWithPartner(match)" />
        </q-card-actions>
      </q-card>
    </div>

    <!-- Pagination -->
    <div v-if="totalPages > 1" class="q-mt-md flex flex-center">
      <q-pagination
        v-model="currentPage"
        :max="totalPages"
        :max-pages="7"
        direction-links
        @update:model-value="loadPartners"
      />
    </div>

    <!-- Partner Detail Dialog -->
    <q-dialog v-model="detailDialog">
      <q-card style="min-width: 400px; max-width: 600px">
        <q-card-section class="row items-center q-pb-none">
          <div class="text-h6">Partnership Details</div>
          <q-space />
          <q-btn icon="close" flat round dense v-close-popup />
        </q-card-section>

        <q-card-section v-if="selectedMatch">
          <div class="text-center q-mb-md">
            <q-avatar size="80px">
              <img :src="selectedMatch.partner.photoUrl" />
            </q-avatar>
            <div class="text-h6 q-mt-sm">{{ selectedMatch.partner.name }}</div>
            <div class="text-caption text-grey-7">{{ selectedMatch.partner.district }}</div>
          </div>

          <q-separator class="q-my-md" />

          <!-- Detailed Savings Breakdown -->
          <div class="savings-breakdown">
            <div class="text-subtitle1 text-bold q-mb-md">💰 Financial Benefits</div>
            
            <q-list bordered separator>
              <q-item>
                <q-item-section>
                  <q-item-label>Your Annual Savings</q-item-label>
                  <q-item-label caption>By sharing energy with {{ selectedMatch.partner.name }}</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-positive text-bold text-h6">
                    €{{ formatMoney(selectedMatch.requesterSavings) }}
                  </q-item-label>
                </q-item-section>
              </q-item>

              <q-item>
                <q-item-section>
                  <q-item-label>Partner's Annual Savings</q-item-label>
                  <q-item-label caption>{{ selectedMatch.partner.name }}'s benefit</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-positive text-bold text-h6">
                    €{{ formatMoney(selectedMatch.partnerSavings) }}
                  </q-item-label>
                </q-item-section>
              </q-item>

              <q-item>
                <q-item-section>
                  <q-item-label>Total Shareable Energy</q-item-label>
                  <q-item-label caption>Annual energy that can be shared</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-bold">
                    {{ formatEnergy(selectedMatch.shareableEnergyKwh) }} kWh
                  </q-item-label>
                </q-item-section>
              </q-item>

              <q-item>
                <q-item-section>
                  <q-item-label>Combined Savings</q-item-label>
                  <q-item-label caption>Total benefit for both parties</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-positive text-bold text-h6">
                    €{{ formatMoney(selectedMatch.requesterSavings + selectedMatch.partnerSavings) }}
                  </q-item-label>
                </q-item-section>
              </q-item>
            </q-list>
          </div>

          <div class="q-mt-md text-caption text-grey-7">
            <q-icon name="info" size="xs" />
            These savings are calculated based on current energy prices and your load curve patterns.
          </div>
        </q-card-section>

        <q-card-actions align="right">
          <q-btn flat label="Close" v-close-popup />
          <q-btn color="primary" label="Send Connection Request" @click="connectWithPartner(selectedMatch)" />
        </q-card-actions>
      </q-card>
    </q-dialog>
  </q-page>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { api } from 'boot/axios'
import { useRouter } from 'vue-router'
import { useQuasar } from 'quasar'

const router = useRouter()
const $q = useQuasar()

const loading = ref(false)
const error = ref(false)
const errorMessage = ref('')
const noLoadCurveData = ref(false)
const partners = ref([])
const selectedUserId = ref(null)
const userOptions = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const totalMatches = ref(0)
const detailDialog = ref(false)
const selectedMatch = ref(null)

const totalPages = computed(() => Math.ceil(totalMatches.value / pageSize.value))

async function loadUsers() {
  try {
    const res = await api.get('/profiles')
    userOptions.value = res.data.map(u => ({
      label: `${u.name} (${u.district})`,
      value: u.id
    }))
    
    // Auto-select first user or from localStorage
    if (userOptions.value.length > 0) {
      const savedUserId = localStorage.getItem('wthack_current_user_id')
      if (savedUserId) {
        selectedUserId.value = parseInt(savedUserId)
      } else {
        selectedUserId.value = userOptions.value[0].value
      }
    }
  } catch (err) {
    console.error('Failed to load users', err)
  }
}

async function loadPartners() {
  if (!selectedUserId.value) return

  loading.value = true
  error.value = false
  noLoadCurveData.value = false
  errorMessage.value = ''

  try {
    const res = await api.get(`/users/${selectedUserId.value}/potential-partners`, {
      params: {
        page: currentPage.value - 1, // Backend uses 0-based indexing
        size: pageSize.value
      }
    })

    partners.value = res.data.matches || []
    totalMatches.value = res.data.totalMatches || 0

    // Check if user has no load curve data
    if (res.data.message && res.data.message.includes('no load curve data')) {
      noLoadCurveData.value = true
    }

  } catch (err) {
    error.value = true
    if (err.response?.data?.message) {
      errorMessage.value = err.response.data.message
      if (errorMessage.value.includes('no load curve data')) {
        noLoadCurveData.value = true
        error.value = false
      }
    } else {
      errorMessage.value = 'Failed to load potential partners'
    }
    console.error('Failed to load partners', err)
  } finally {
    loading.value = false
  }
}

function formatEnergy(kwh) {
  return kwh.toFixed(2)
}

function formatMoney(amount) {
  return amount.toFixed(2)
}

function viewPartnerDetail(match) {
  selectedMatch.value = match
  detailDialog.value = true
}

function connectWithPartner(match) {
  $q.notify({
    type: 'positive',
    message: `Connection request sent to ${match.partner.name}!`,
    caption: 'They will be notified of your interest in energy sharing.'
  })
  detailDialog.value = false
}

function goToProfile() {
  router.push(`/profile/${selectedUserId.value}`)
}

onMounted(async () => {
  await loadUsers()
  if (selectedUserId.value) {
    await loadPartners()
  }
})
</script>

<style scoped>
.partners-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
  margin-top: 16px;
}

.partner-card {
  border-radius: 12px;
  overflow: hidden;
  transition: transform 0.2s, box-shadow 0.2s;
  cursor: pointer;
}

.partner-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.partner-img {
  position: relative;
}

.savings-section {
  background: linear-gradient(135deg, #f5f7fa 0%, #e8f5e9 100%);
  padding: 12px;
  border-radius: 8px;
}

.savings-amount {
  font-size: 1.5rem;
}

.energy-details {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.detail-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.savings-breakdown {
  background: #f5f7fa;
  padding: 16px;
  border-radius: 8px;
}

@media (max-width: 640px) {
  .partners-grid {
    grid-template-columns: 1fr;
  }
}
</style>
