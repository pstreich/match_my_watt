<template>
  <q-card class="profile-card" flat bordered>
    <q-img :src="profile.photo" ratio="4/5" class="profile-img">
      <div class="card-footer absolute-bottom text-white q-pa-md">
        <div class="row items-center justify-between">
          <div>
            <div class="text-h6 ellipsis">
              {{ profile.name }} <span class="text-subtitle2">{{ profile.age }}</span>
              <q-badge v-if="profile.userType === 'COMPANY'" color="blue-grey-8" class="q-ml-xs">
                <q-icon name="business" size="xs" class="q-mr-xs" />
                Company
              </q-badge>
            </div>
            <div class="text-caption ellipsis">Energy: {{ profile.energy }} kWh/mo • {{ profile.district }} • <span v-if="profile.pricePerKwh">€{{ Number(profile.pricePerKwh).toFixed(3) }}/kWh</span></div>
          </div>
          <div class="chip">
            <q-avatar size="36px" class="bg-white text-primary">⚡</q-avatar>
          </div>
        </div>
      </div>
    </q-img>
  </q-card>
</template>

<script setup>
defineProps({ profile: { type: Object, required: true } })
</script>

<style scoped>
.profile-card {
  width: 340px;
  max-width: 94vw;
  margin: 0 auto;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 10px 30px rgba(13, 38, 59, 0.12);
  transition: transform 220ms cubic-bezier(.2,.8,.2,1), box-shadow 220ms;
}
.profile-card:hover { transform: translateY(-6px); box-shadow: 0 18px 40px rgba(13,38,59,0.16); }
.profile-img img { object-fit: cover; }
.card-footer {
  background: linear-gradient(180deg, rgba(0,0,0,0) 0%, rgba(0,0,0,0.55) 60%);
}
.ellipsis { max-width: 220px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.chip { display:flex; align-items:center }

@media (max-width: 700px) {
  .profile-card { width: 90vw }
  .ellipsis { max-width: 60vw }
  .card-footer { padding: 12px }
}
</style>
