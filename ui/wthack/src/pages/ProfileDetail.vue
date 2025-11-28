<template>
  <q-page class="q-pa-md">
    <q-btn flat icon="arrow_back" label="Back" @click="$router.back()" />

    <div class="row items-start q-mt-md">
      <q-card class="detail-card">
        <q-img :src="profile.photo" ratio="4/3" />
        <q-card-section>
          <div class="text-h5">{{ profile.name }} <span class="text-subtitle2">{{ profile.age }}</span></div>
          <div class="text-caption q-mt-sm">{{ profile.district }} • {{ profile.energy }} kWh/mo • <span v-if="profile.pricePerKwh">€{{ Number(profile.pricePerKwh).toFixed(3) }}/kWh</span></div>

          <div class="q-mt-md">Upload your load curve data below to find energy sharing partners and see how much you can save!</div>
        </q-card-section>
      </q-card>
    </div>

    <!-- Pricing Configuration Section -->
    <div class="row q-mt-lg">
      <q-card class="upload-card">
        <q-card-section>
          <div class="text-h6">Pricing Configuration</div>
          <div class="text-caption q-mb-md">Configure your energy prices (leave empty to use default values)</div>

          <div class="q-gutter-md">
            <q-input
              v-model.number="buyingPrice"
              label="Buying Price (€/kWh)"
              type="number"
              step="0.001"
              outlined
              dense
              :disable="savingProfile"
              hint="Price you pay for consuming energy from the grid (default: €0.25)"
              :rules="[val => val === null || val === '' || val > 0 || 'Price must be positive']"
            >
              <template v-slot:prepend>
                <q-icon name="shopping_cart" />
              </template>
            </q-input>

            <q-input
              v-model.number="sellingPrice"
              label="Selling Price (€/kWh)"
              type="number"
              step="0.001"
              outlined
              dense
              :disable="savingProfile"
              hint="Price you receive for feeding energy to the grid (default: €0.04)"
              :rules="[val => val === null || val === '' || val >= 0 || 'Price cannot be negative']"
            >
              <template v-slot:prepend>
                <q-icon name="sell" />
              </template>
            </q-input>

            <q-input
              v-model.number="sharingPrice"
              label="Sharing Price (€/kWh)"
              type="number"
              step="0.001"
              outlined
              dense
              :disable="savingProfile"
              hint="Price for shared energy between partners (default: €0.15)"
              :rules="[val => val === null || val === '' || val >= 0 || 'Price cannot be negative']"
            >
              <template v-slot:prepend>
                <q-icon name="handshake" />
              </template>
            </q-input>

            <q-btn
              color="primary"
              label="Save Pricing Settings"
              :loading="savingProfile"
              @click="savePricingSettings"
              icon="save"
            />
          </div>

          <!-- Save Status Messages -->
          <q-banner v-if="saveSuccess" class="bg-positive text-white q-mt-md" rounded>
            <template v-slot:avatar>
              <q-icon name="check_circle" />
            </template>
            {{ saveMessage }}
          </q-banner>
          <q-banner v-if="saveError" class="bg-negative text-white q-mt-md" rounded>
            <template v-slot:avatar>
              <q-icon name="error" />
            </template>
            {{ saveMessage }}
          </q-banner>
        </q-card-section>
      </q-card>
    </div>

    <!-- Green Coin Settings Section (Companies Only) -->
    <div v-if="profile.userType === 'COMPANY'" class="row q-mt-lg">
      <q-card class="upload-card">
        <q-card-section>
          <div class="text-h6">Green Coin Incentive Settings</div>
          <div class="text-caption q-mb-md">Set your Green Coin rewards for private individuals who share energy with you</div>

          <div class="q-gutter-md">
            <q-input
              v-model.number="greenCoinRate"
              label="Green Coin Rate (per kWh)"
              type="number"
              outlined
              dense
              :disable="savingProfile"
              hint="Number of Green Coins awarded per kWh of energy shared"
              :rules="[val => val === null || val === '' || val > 0 || 'Rate must be a positive number']"
            >
              <template v-slot:prepend>
                <q-icon name="eco" />
              </template>
            </q-input>

            <q-input
              v-model="greenCoinPromoText"
              label="Promotional Text"
              type="textarea"
              outlined
              rows="3"
              counter
              maxlength="500"
              :disable="savingProfile"
              hint="Describe what private individuals can redeem with Green Coins (max 500 characters)"
            >
              <template v-slot:prepend>
                <q-icon name="description" />
              </template>
            </q-input>

            <q-btn
              color="primary"
              label="Save Green Coin Settings"
              :loading="savingProfile"
              @click="saveGreenCoinSettings"
              icon="save"
            />
          </div>

          <!-- Save Status Messages -->
          <q-banner v-if="saveSuccess" class="bg-positive text-white q-mt-md" rounded>
            <template v-slot:avatar>
              <q-icon name="check_circle" />
            </template>
            {{ saveMessage }}
          </q-banner>
          <q-banner v-if="saveError" class="bg-negative text-white q-mt-md" rounded>
            <template v-slot:avatar>
              <q-icon name="error" />
            </template>
            {{ saveMessage }}
          </q-banner>
        </q-card-section>
      </q-card>
    </div>

    <!-- Load Curve Upload Section -->
    <div class="row q-mt-lg">
      <q-card class="upload-card">
        <q-card-section>
          <div class="text-h6">Upload Load Curve Data</div>
          <div class="text-caption q-mb-md">Import your energy consumption and production data</div>

          <q-tabs v-model="uploadTab" dense class="text-grey" active-color="primary" indicator-color="primary" align="left">
            <q-tab name="csv" label="CSV Upload" />
            <q-tab name="leneda" label="Leneda API" />
          </q-tabs>

          <q-separator />

          <q-tab-panels v-model="uploadTab" animated>
            <!-- CSV Upload Tab -->
            <q-tab-panel name="csv">
              <div class="q-gutter-md">
                <q-input
                  v-model="csvMeteringPoint"
                  label="Metering Point Number"
                  outlined
                  dense
                  :disable="uploading"
                />
                <q-file
                  v-model="csvFile"
                  label="Select CSV File"
                  outlined
                  dense
                  accept=".csv"
                  :disable="uploading"
                  @update:model-value="onFileSelected"
                >
                  <template v-slot:prepend>
                    <q-icon name="attach_file" />
                  </template>
                </q-file>
                <q-btn
                  color="primary"
                  label="Upload CSV"
                  :loading="uploading"
                  :disable="!csvFile || !csvMeteringPoint"
                  @click="uploadCsv"
                />
              </div>
            </q-tab-panel>

            <!-- Leneda API Tab -->
            <q-tab-panel name="leneda">
              <div class="q-gutter-md">
                <q-input
                  v-model="lenedaEnergyId"
                  label="Energy ID"
                  outlined
                  dense
                  :disable="uploading"
                />
                <q-input
                  v-model="lenedaApiKey"
                  label="API Key"
                  type="password"
                  outlined
                  dense
                  :disable="uploading"
                />
                <q-input
                  v-model="lenedaProductionPoint"
                  label="Production Metering Point Code"
                  outlined
                  dense
                  :disable="uploading"
                />
                <q-input
                  v-model="lenedaConsumptionPoint"
                  label="Consumption Metering Point Code"
                  outlined
                  dense
                  :disable="uploading"
                />
                <q-btn
                  color="primary"
                  label="Import from Leneda"
                  :loading="uploading"
                  :disable="!lenedaEnergyId || !lenedaApiKey || !lenedaProductionPoint || !lenedaConsumptionPoint"
                  @click="uploadLeneda"
                />
              </div>
            </q-tab-panel>
          </q-tab-panels>

          <!-- Upload Status Messages -->
          <q-banner v-if="uploadSuccess" class="bg-positive text-white q-mt-md" rounded>
            <template v-slot:avatar>
              <q-icon name="check_circle" />
            </template>
            {{ uploadMessage }}
          </q-banner>
          <q-banner v-if="uploadError" class="bg-negative text-white q-mt-md" rounded>
            <template v-slot:avatar>
              <q-icon name="error" />
            </template>
            {{ uploadMessage }}
          </q-banner>
        </q-card-section>
      </q-card>
    </div>

    <div class="row q-mt-md">
        <load-curve-chart
          :consumptionEntries="consumptionEntries"
          :productionEntries="productionEntries"
        ></load-curve-chart>
        <div class="q-mt-sm text-caption">
          Consumption entries: {{ consumptionEntries.length }} — Production entries: {{ productionEntries.length }}
        </div>
      </div>

    <!-- User Switcher Section -->
    <div class="row q-mt-xl">
      <q-card class="upload-card">
        <q-card-section>
          <div class="text-h6 q-mb-sm">Switch User Profile</div>
          <div class="text-caption q-mb-md">View different user profiles for testing</div>
          
          <div class="row q-gutter-sm">
            <q-btn
              v-for="user in allUsers"
              :key="user.id"
              :color="profile.id === user.id ? 'primary' : 'grey-3'"
              :text-color="profile.id === user.id ? 'white' : 'grey-8'"
              :label="user.name"
              @click="switchUser(user.id)"
              :outline="profile.id !== user.id"
            />
          </div>
        </q-card-section>
      </q-card>
    </div>
  </q-page>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { api } from 'boot/axios'
import { useRoute, useRouter } from 'vue-router'
import { useQuasar } from 'quasar'
import LoadCurveChart from 'components/LoadCurveChart.vue'

const route = useRoute()
const router = useRouter()
const $q = useQuasar()
const profile = ref({ name: 'Unknown', photo: '', age: '', energy: '', district: '' })
const consumptionEntries = ref([])
const productionEntries = ref([])
const consumptionChart = ref(null)
const productionChart = ref(null)
const allUsers = ref([])

// Upload form state
const uploadTab = ref('csv')
const uploading = ref(false)
const uploadSuccess = ref(false)
const uploadError = ref(false)
const uploadMessage = ref('')

// CSV upload fields
const csvFile = ref(null)
const csvMeteringPoint = ref('')
const csvContent = ref('')

// Leneda upload fields
const lenedaEnergyId = ref('')
const lenedaApiKey = ref('')
const lenedaProductionPoint = ref('')
const lenedaConsumptionPoint = ref('')

// Pricing settings
const buyingPrice = ref(null)
const sellingPrice = ref(null)
const sharingPrice = ref(null)

// Green Coin settings
const greenCoinRate = ref(null)
const greenCoinPromoText = ref('')
const savingProfile = ref(false)
const saveSuccess = ref(false)
const saveError = ref(false)
const saveMessage = ref('')

async function load() {
  let id = route.params.id
    const res = await api.get(`/profiles`)
    const list = res.data
    
    // Store all users for the switcher
    allUsers.value = list.map(u => ({ id: u.id, name: u.name }))

    if (!id || id === '0' || id === 'me') {
      // try to load current user id from localStorage
      const cur = localStorage.getItem('wthack_current_user_id')
      if (cur) {
        id = cur
      } else {
        // Default to Charel if available
        const charelUser = list.find(u => u.name === 'Charel')
        if (charelUser) {
          id = String(charelUser.id)
          localStorage.setItem('wthack_current_user_id', String(charelUser.id))
        } else if (list && list.length > 0) {
          id = String(list[0].id)
        }
      }
    }

    const found = list.find(p => String(p.id) === String(id))
    if (found) {
      if (found) {
        profile.value = { 
          id: found.id, 
          name: found.name, 
          age: found.age, 
          energy: found.energy, 
          district: found.district, 
          photo: found.photoUrl, 
          pricePerKwh: found.pricePerKwh,
          userType: found.userType || 'PRIVATE'
        }
        
        // Load pricing settings
        buyingPrice.value = found.buyingPricePerKwh || null
        sellingPrice.value = found.sellingPricePerKwh || null
        sharingPrice.value = found.sharingPricePerKwh || null
        
        // Load Green Coin settings if user is a company
        if (found.userType === 'COMPANY') {
          greenCoinRate.value = found.greenCoinRatePerKwh || null
          greenCoinPromoText.value = found.greenCoinPromotionalText || ''
        }
        
        // map loadcurve entries for charts (fallback) and accept Chart.js shaped data from backend
        consumptionEntries.value = (found.consumptionEntries || []).map(e => ({ value: e.value, startedAt: e.startedAt }))
        productionEntries.value = (found.productionEntries || []).map(e => ({ value: e.value, startedAt: e.startedAt }))
        consumptionChart.value = found.consumptionChart || null
        productionChart.value = found.productionChart || null
        
        // Save to localStorage
        localStorage.setItem('wthack_current_user_id', String(found.id))
      }
    }
}

function switchUser(userId) {
  // Save to localStorage
  localStorage.setItem('wthack_current_user_id', String(userId))
  // Navigate to the new user's profile
  router.push(`/profile/${userId}`)
  // Reload the page data
  load()
}

function onFileSelected(file) {
  if (file) {
    const reader = new FileReader()
    reader.onload = (e) => {
      csvContent.value = e.target.result
    }
    reader.readAsText(file)
  }
}

async function uploadCsv() {
  if (!csvFile.value || !csvMeteringPoint.value) {
    return
  }

  uploading.value = true
  uploadSuccess.value = false
  uploadError.value = false
  uploadMessage.value = ''

  try {
    const response = await api.post(`/users/${profile.value.id}/load-curves/csv`, {
      csvContent: csvContent.value,
      meteringPointNumber: csvMeteringPoint.value
    })

    uploadSuccess.value = true
    uploadMessage.value = 'Load curve data uploaded successfully!'
    
    // Reload profile data to show updated charts
    setTimeout(() => {
      load()
      uploadSuccess.value = false
    }, 2000)

    // Clear form
    csvFile.value = null
    csvMeteringPoint.value = ''
    csvContent.value = ''

  } catch (error) {
    uploadError.value = true
    uploadMessage.value = error.response?.data?.message || 'Failed to upload CSV data'
    console.error('CSV upload error:', error)
  } finally {
    uploading.value = false
  }
}

async function uploadLeneda() {
  if (!lenedaEnergyId.value || !lenedaApiKey.value || 
      !lenedaProductionPoint.value || !lenedaConsumptionPoint.value) {
    return
  }

  uploading.value = true
  uploadSuccess.value = false
  uploadError.value = false
  uploadMessage.value = ''

  try {
    const response = await api.post(`/users/${profile.value.id}/load-curves/leneda`, {
      energyId: lenedaEnergyId.value,
      apiKey: lenedaApiKey.value,
      productionMeteringPoint: lenedaProductionPoint.value,
      consumptionMeteringPoint: lenedaConsumptionPoint.value
    })

    uploadSuccess.value = true
    uploadMessage.value = 'Load curve data imported from Leneda successfully!'
    
    // Reload profile data to show updated charts
    setTimeout(() => {
      load()
      uploadSuccess.value = false
    }, 2000)

    // Clear form
    lenedaEnergyId.value = ''
    lenedaApiKey.value = ''
    lenedaProductionPoint.value = ''
    lenedaConsumptionPoint.value = ''

  } catch (error) {
    uploadError.value = true
    uploadMessage.value = error.response?.data?.message || 'Failed to import data from Leneda'
    console.error('Leneda import error:', error)
  } finally {
    uploading.value = false
  }
}

async function savePricingSettings() {
  // Validate prices
  if (buyingPrice.value !== null && buyingPrice.value !== '' && buyingPrice.value <= 0) {
    saveError.value = true
    saveMessage.value = 'Buying price must be positive'
    setTimeout(() => {
      saveError.value = false
    }, 3000)
    return
  }

  if (sellingPrice.value !== null && sellingPrice.value !== '' && sellingPrice.value < 0) {
    saveError.value = true
    saveMessage.value = 'Selling price cannot be negative'
    setTimeout(() => {
      saveError.value = false
    }, 3000)
    return
  }

  if (sharingPrice.value !== null && sharingPrice.value !== '' && sharingPrice.value < 0) {
    saveError.value = true
    saveMessage.value = 'Sharing price cannot be negative'
    setTimeout(() => {
      saveError.value = false
    }, 3000)
    return
  }

  savingProfile.value = true
  saveSuccess.value = false
  saveError.value = false
  saveMessage.value = ''

  try {
    const response = await api.post(`/users/${profile.value.id}/profile`, {
      buyingPricePerKwh: buyingPrice.value === '' ? null : buyingPrice.value,
      sellingPricePerKwh: sellingPrice.value === '' ? null : sellingPrice.value,
      sharingPricePerKwh: sharingPrice.value === '' ? null : sharingPrice.value
    })

    saveSuccess.value = true
    saveMessage.value = 'Pricing settings saved successfully!'
    
    // Clear success message after 3 seconds
    setTimeout(() => {
      saveSuccess.value = false
    }, 3000)

  } catch (error) {
    saveError.value = true
    saveMessage.value = error.response?.data?.message || 'Failed to save pricing settings'
    console.error('Profile save error:', error)
  } finally {
    savingProfile.value = false
  }
}

async function saveGreenCoinSettings() {
  // Validate Green Coin rate is positive if provided
  if (greenCoinRate.value !== null && greenCoinRate.value !== '' && greenCoinRate.value <= 0) {
    saveError.value = true
    saveMessage.value = 'Green Coin rate must be a positive number'
    setTimeout(() => {
      saveError.value = false
    }, 3000)
    return
  }

  savingProfile.value = true
  saveSuccess.value = false
  saveError.value = false
  saveMessage.value = ''

  try {
    const response = await api.post(`/users/${profile.value.id}/profile`, {
      greenCoinRatePerKwh: greenCoinRate.value === '' ? null : greenCoinRate.value,
      greenCoinPromotionalText: greenCoinPromoText.value
    })

    saveSuccess.value = true
    saveMessage.value = 'Green Coin settings saved successfully!'
    
    // Clear success message after 3 seconds
    setTimeout(() => {
      saveSuccess.value = false
    }, 3000)

  } catch (error) {
    saveError.value = true
    saveMessage.value = error.response?.data?.message || 'Failed to save Green Coin settings'
    console.error('Profile save error:', error)
  } finally {
    savingProfile.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.detail-card { max-width:720px }
.upload-card { max-width:720px; width: 100% }

@media (max-width: 720px) {
  .detail-card { width: 94vw }
  .detail-card q-img { height: auto }
  .upload-card { width: 94vw }
}
</style>
