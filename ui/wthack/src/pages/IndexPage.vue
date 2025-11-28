<template>
  <q-page class="q-pa-md column items-center">
    <div class="text-h4 q-mt-md">Energy Sharing — Luxembourg</div>

    <div class="q-mt-lg text-caption" style="max-width:640px; text-align:center">
      Find energy sharing partners in your district and save money on your electricity bills. 
      Upload your load curve data and discover people with complementary energy patterns.
      See exactly how much you can save by sharing energy!
    </div>

    <div class="q-mt-xl" style="max-width:640px">
      <q-card flat bordered>
        <q-card-section>
          <div class="text-h6 q-mb-md">How it works</div>
          <q-list>
            <q-item>
              <q-item-section avatar>
                <q-avatar color="primary" text-color="white" icon="upload" />
              </q-item-section>
              <q-item-section>
                <q-item-label>Upload your load curve data</q-item-label>
                <q-item-label caption>Import from CSV or connect to Leneda API</q-item-label>
              </q-item-section>
            </q-item>
            
            <q-item>
              <q-item-section avatar>
                <q-avatar color="primary" text-color="white" icon="search" />
              </q-item-section>
              <q-item-section>
                <q-item-label>Find compatible partners</q-item-label>
                <q-item-label caption>We match you with users who have complementary energy patterns</q-item-label>
              </q-item-section>
            </q-item>
            
            <q-item>
              <q-item-section avatar>
                <q-avatar color="primary" text-color="white" icon="handshake" />
              </q-item-section>
              <q-item-section>
                <q-item-label>Connect and save</q-item-label>
                <q-item-label caption>Send requests, accept matches, and start saving on energy costs</q-item-label>
              </q-item-section>
            </q-item>
          </q-list>
        </q-card-section>
      </q-card>
    </div>
  </q-page>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

// Automatically redirect to partners page on mount
onMounted(() => {
  router.push('/partners')
})
</script>
