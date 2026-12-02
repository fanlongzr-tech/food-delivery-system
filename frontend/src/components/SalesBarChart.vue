<template>
  <div ref="chartEl" class="sales-chart" :style="{ height: `${height}px` }"></div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { useSystemTheme } from '@/composables/useSystemTheme'
import { money } from '@/utils/format'

echarts.use([BarChart, GridComponent, TooltipComponent, CanvasRenderer])

const props = defineProps({
  rows: { type: Array, default: () => [] },
  metric: { type: String, default: 'quantity' },
  height: { type: Number, default: 300 },
  limit: { type: Number, default: 10 }
})

const { isDark } = useSystemTheme()
const chartEl = ref(null)
let chart = null
let observer = null

const metricKey = computed(() => (props.metric === 'revenue' ? 'totalRevenue' : 'totalQuantity'))

const data = computed(() => {
  return [...props.rows]
    .sort((a, b) => Number(b[metricKey.value] || 0) - Number(a[metricKey.value] || 0))
    .slice(0, props.limit)
    .reverse()
})

function cssVar(name, fallback) {
  const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
  return value || fallback
}

function render() {
  if (!chart) return
  const ink = cssVar('--ink', '#241a11')
  const muted = cssVar('--muted', '#8a7766')
  const line = cssVar('--line', '#f0e4d7')
  const brand = cssVar('--brand', '#e85d04')
  const card = cssVar('--card', '#ffffff')
  const isRevenue = props.metric === 'revenue'

  chart.setOption(
    {
      animationDuration: 420,
      grid: { left: 4, right: 28, top: 8, bottom: 4, containLabel: true },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        backgroundColor: card,
        borderColor: line,
        textStyle: { color: ink },
        formatter: (params) => {
          const point = params[0]
          const value = isRevenue ? money(point.value) : `${point.value} units`
          return `${point.name}<br/><strong>${value}</strong>`
        }
      },
      xAxis: {
        type: 'value',
        axisLabel: { color: muted, fontSize: 11 },
        splitLine: { lineStyle: { color: line } }
      },
      yAxis: {
        type: 'category',
        data: data.value.map((row) => row.dishName),
        axisLabel: { color: ink, fontSize: 11, width: 118, overflow: 'truncate' },
        axisLine: { show: false },
        axisTick: { show: false }
      },
      series: [
        {
          type: 'bar',
          data: data.value.map((row) => Number(row[metricKey.value] || 0)),
          barMaxWidth: 18,
          itemStyle: {
            color: brand,
            borderRadius: [0, 6, 6, 0]
          },
          emphasis: { itemStyle: { color: cssVar('--brand-dark', '#b94700') } }
        }
      ]
    },
    true
  )
}

onMounted(() => {
  chart = echarts.init(chartEl.value)
  render()
  observer = new ResizeObserver(() => chart?.resize())
  observer.observe(chartEl.value)
})

watch([data, isDark], render, { deep: true })

onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
  chart = null
})
</script>
