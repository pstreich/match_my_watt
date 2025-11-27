<template>
  <q-page class="q-pa-md column items-center">
    <div class="text-h4 q-mt-md">Energy Sharing — Luxembourg</div>

    <div class="row q-mt-xl" style="gap:12px">
      <q-btn to="/swipe" color="primary" label="Find Groups (Swipe)" icon="favorite" />
      <q-btn to="/matches" color="secondary" label="Your Matches" icon="people" />
    </div>

    <div class="q-mt-lg text-caption" style="max-width:640px; text-align:center">
      Match with local people to create small energy-sharing groups in Luxembourg. Swipe through profiles
      and like those you'd like to connect with.
    </div>
  </q-page>
</template>

<script setup>
// Intentionally minimal; routing handled by Quasar router links above
</script>
