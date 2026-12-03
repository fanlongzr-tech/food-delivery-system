<template>
  <div ref="chartEl" class="sales-chart" :style="{ height: `${height}px` }"></div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { money } from '@/utils/format'

echarts.use([BarChart, GridComponent, TooltipComponent, CanvasRenderer])

const props = defineProps({
  rows: { type: Array, default: () => [] },
  metric: { type: String, default: 'quantity' },
  height: { type: Number, default: 300 },
  limit: { type: Number, default: 10 }
})

const chartEl = ref(null)
let chart = null
let observer = null

const metricKey = computed(() => (props.metric === 'revenue' ? 'totalRevenue' : 'totalQuantity'))

const data = computed(() =>
  [...props.rows]
    .sort((a, b) => Number(b[metricKey.value] || 0) - Number(a[metricKey.value] || 0))
    .slice(0, props.limit)
    .reverse()
)

function cssVar(name, fallback) {
  const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
  return value || fallback
}

function render() {
  if (!chart) return
  const ink = cssVar('--ink', '#17130e')
  const muted = cssVar('--muted', '#786d5e')
  const line = cssVar('--line', '#d9cfbd')
  const lacquer = cssVar('--lacquer', '#a32b22')
  const card = cssVar('--card', '#fbf8f1')
  const isRevenue = props.metric === 'revenue'

  chart.setOption(
    {
      animationDuration: 420,
      grid: { left: 2, right: 56, top: 6, bottom: 2, containLabel: true },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        backgroundColor: card,
        borderColor: line,
        textStyle: { color: ink, fontSize: 12 },
        formatter: (params) => {
          const point = params[0]
          const value = isRevenue ? money(point.value) : `${point.value} units`
          return `${point.name}<br/><strong>${value}</strong>`
        }
      },
      xAxis: {
        type: 'value',
        axisLabel: { color: muted, fontSize: 10 },
        splitLine: { lineStyle: { color: line, type: 'dashed' } },
        axisLine: { show: false },
        axisTick: { show: false }
      },
      yAxis: {
        type: 'category',
        data: data.value.map((row) => row.dishName),
        axisLabel: { color: ink, fontSize: 11, width: 122, overflow: 'truncate' },
        axisLine: { show: false },
        axisTick: { show: false }
      },
      series: [
        {
          type: 'bar',
          data: data.value.map((row) => Number(row[metricKey.value] || 0)),
          barMaxWidth: 14,
          itemStyle: { color: lacquer, borderRadius: [0, 2, 2, 0] },
          label: {
            show: true,
            position: 'right',
            distance: 8,
            color: muted,
            fontSize: 10.5,
            formatter: ({ value }) => (isRevenue ? money(value) : String(value))
          },
          emphasis: { itemStyle: { color: cssVar('--lacquer-deep', '#7c1f17') } }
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

watch(data, render, { deep: true })

onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.sales-chart {
  width: 100%;
  min-height: 180px;
}
</style>
