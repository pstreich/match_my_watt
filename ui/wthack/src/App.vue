<template>
  <q-layout view="lHh Lpr lFf">
    <q-header elevated class="app-header bg-primary text-white">
      <q-toolbar>
        <q-toolbar-title class="text-white">EnergyGroups LU</q-toolbar-title>

        <div class="nav-buttons">
          <q-btn flat dense to="/" label="Home" icon="home" class="text-white" />
          <q-btn flat dense to="/browse" label="Browse" icon="search" class="text-white" />
          <q-btn flat dense to="/swipe" label="Find Groups" icon="favorite" class="text-white" />
          <q-btn flat dense to="/matches" label="Matches" icon="people" class="text-white" />
          <q-btn flat dense to="/profile/me" label="My Profile" icon="person" class="text-white" />
        </div>
      </q-toolbar>
    </q-header>

    <q-page-container>
      <router-view />
    </q-page-container>
  </q-layout>
</template>

<script setup>
// Keep header here so navigation is always visible even on pages that render full-bleed content
</script>

<style>
.app-header { z-index: 9999 }
.app-header .q-toolbar { gap: 8px }
.app-header .q-btn.text-white { color: #ffffff !important }
.app-header .q-btn.text-white:hover { background: rgba(255,255,255,0.06) }
.q-toolbar-title.text-white { font-weight: 700 }

/* make sure header content is readable on white pages */
.app-header.bg-primary { background: linear-gradient(90deg, #0b67a3, #006bb3); }

/* Responsive: hide button labels on small screens and show icons only */
@media (max-width: 640px) {
  .nav-buttons .q-btn .q-btn__label { display: none !important }
  .nav-buttons .q-btn { min-width: 40px; padding-left: 6px; padding-right: 6px }
  .q-toolbar-title.text-white { font-size: 1rem }
}
</style>
