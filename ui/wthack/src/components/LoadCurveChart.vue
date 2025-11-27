<template>
  <div class="loadcurve-chart">
    <div class="chart-header row items-center justify-between q-mb-sm">
      <div class="text-subtitle2">{{ title }}</div>
      <div class="text-caption">Unit: {{ unit }}</div>
    </div>
    <div class="chart-wrapper">
      <Line v-if="chartData" :chart-data="chartData" :chart-options="chartOptions" />
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { Chart, registerables } from 'chart.js'
import { Line } from 'vue-chartjs'

Chart.register(...registerables)

const props = defineProps({
  entries: { type: Array, required: true },
  title: { type: String, default: 'Load curve' },
  unit: { type: String, default: 'kW' },
  color: { type: String, default: '#3b82f6' }
})

const chartData = ref(null)
const chartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: { legend: { display: false } },
  scales: {
    x: { display: true, ticks: { maxTicksLimit: 8 }, grid: { display: false } },
    y: { display: true }
  }
}

function formatLabel(dt) {
  if (!dt) return ''
  const d = new Date(dt)
  try { return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) } catch (e) { return String(dt) }
}

watch(() => props.entries, (val) => {
  if (!val) { chartData.value = null; return }
  const labels = val.map(e => formatLabel(e.startedAt))
  const data = val.map(e => Number(e.value || 0))
  chartData.value = {
    labels,
    datasets: [
      {
        label: props.title,
        data,
        borderColor: props.color,
        backgroundColor: props.color + '33',
        pointRadius: 0,
        fill: true,
        tension: 0.25
      }
    ]
  }
}, { immediate: true })
</script>

<style scoped>
.loadcurve-chart { height: 260px }
.chart-wrapper { height: calc(100% - 28px); min-height: 180px }
.chart-header { padding-bottom: 6px }
</style>
