<template>
  <div ref="chartContainer" class="load-curve-chart" style="width: 100%; height: 400px;"></div>
</template>

<script setup>
import { ref, onMounted, watch, onBeforeUnmount } from 'vue';
import * as echarts from 'echarts';

const props = defineProps({
  consumptionEntries: {
    type: Array,
    default: () => []
  },
  productionEntries: {
    type: Array,
    default: () => []
  }
});

const chartContainer = ref(null);
let chartInstance = null;

const processDataByMonth = (entries) => {
  const monthlyData = {};

  entries.forEach(entry => {
    if (entry.startedAt) {
      const date = new Date(entry.startedAt);
      const monthKey = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;

      if (!monthlyData[monthKey]) {
        monthlyData[monthKey] = 0;
      }
      monthlyData[monthKey] += entry.value;
    }
  });

  return monthlyData;
};

const getMonthName = (monthKey) => {
  const [year, month] = monthKey.split('-');
  const date = new Date(year, parseInt(month) - 1);
  return date.toLocaleDateString('en-US', { month: 'short', year: 'numeric' });
};

const initChart = () => {
  if (!chartContainer.value) return;

  console.log('Consumption entries:', props.consumptionEntries);
  console.log('Production entries:', props.productionEntries);

  // Process data by month
  const consumptionByMonth = processDataByMonth(props.consumptionEntries);
  const productionByMonth = processDataByMonth(props.productionEntries);

  console.log('Consumption by month:', consumptionByMonth);
  console.log('Production by month:', productionByMonth);

  // Get all unique months and sort them
  const allMonths = new Set([
    ...Object.keys(consumptionByMonth),
    ...Object.keys(productionByMonth)
  ]);
  const sortedMonths = Array.from(allMonths).sort();

  // Prepare data arrays
  const months = sortedMonths.map(getMonthName);
  const consumptionData = sortedMonths.map(month => consumptionByMonth[month] || 0);
  const productionData = sortedMonths.map(month => productionByMonth[month] || 0);

  // Initialize chart
  chartInstance = echarts.init(chartContainer.value);

  const option = {
    title: {
      text: 'Energy Consumption & Production by Month',
      left: 'center',
      textStyle: {
        fontSize: 16,
        fontWeight: 'bold'
      }
    },
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      },
      formatter: function(params) {
        let result = '<strong>' + params[0].axisValue + '</strong><br/>';
        params.forEach(function(param) {
          result += param.marker + ' ' + param.seriesName + ': ' + param.value.toFixed(2) + ' kWh<br/>';
        });
        return result;
      }
    },
    legend: {
      data: ['Consumption', 'Production'],
      top: 30,
      left: 'center'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: months,
      axisLabel: {
        rotate: 45,
        interval: 0
      }
    },
    yAxis: {
      type: 'value',
      name: 'Energy (kWh)',
      axisLabel: {
        formatter: '{value}'
      }
    },
    series: [
      {
        name: 'Consumption',
        type: 'bar',
        data: consumptionData,
        itemStyle: {
          color: '#ef4444'
        },
        emphasis: {
          itemStyle: {
            color: '#dc2626'
          }
        }
      },
      {
        name: 'Production',
        type: 'bar',
        data: productionData,
        itemStyle: {
          color: '#22c55e'
        },
        emphasis: {
          itemStyle: {
            color: '#16a34a'
          }
        }
      }
    ]
  };

  chartInstance.setOption(option);
};

const resizeChart = () => {
  if (chartInstance) {
    chartInstance.resize();
  }
};

onMounted(() => {
  initChart();
  window.addEventListener('resize', resizeChart);
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeChart);
  if (chartInstance) {
    chartInstance.dispose();
  }
});

watch(
  () => [props.consumptionEntries, props.productionEntries],
  () => {
    if (chartInstance) {
      chartInstance.dispose();
    }
    initChart();
  },
  { deep: true }
);
</script>

<style scoped>
.load-curve-chart {
  min-height: 400px;
}
</style>
