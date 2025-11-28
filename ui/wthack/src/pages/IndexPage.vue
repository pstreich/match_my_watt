<template>
  <q-page class="q-pa-md column items-center">
    <div class="text-h4 q-mt-md">Energy Sharing — Luxembourg</div>

    <div class="row q-mt-xl" style="gap:12px">
      <q-btn to="/partners" color="primary" label="Find Partners" icon="bolt" />
      <q-btn to="/swipe" color="secondary" label="Swipe Mode" icon="favorite" />
      <q-btn to="/matches" color="accent" label="Your Matches" icon="people" />
    </div>

    <div class="q-mt-lg text-caption" style="max-width:640px; text-align:center">
      Find energy sharing partners in your district and save money on your electricity bills. 
      Upload your load curve data and discover people with complementary energy patterns.
      See exactly how much you can save by sharing energy!
    </div>
  </q-page>
</template>

<script setup>
// Intentionally minimal; routing handled by Quasar router links above
</script>
