<template>
  <div
    class="graph-wrap"
    @dragover.prevent
    @drop="onDrop"
  >
    <svg ref="svgRef" :viewBox="`0 0 ${W} ${H}`" class="graph-svg">
      <!-- 关系连线 -->
      <g v-for="rel in relations" :key="'line-' + rel.id">
        <line
          :x1="center.x" :y1="center.y"
          :x2="nodePos(relatedId(rel)).x"
          :y2="nodePos(relatedId(rel)).y"
          stroke="#94a3b8" stroke-width="2"
        />
        <text
          :x="(center.x + nodePos(relatedId(rel)).x) / 2"
          :y="(center.y + nodePos(relatedId(rel)).y) / 2 - 6"
          text-anchor="middle"
          class="rel-label"
          @click="emit('deleteRelation', rel)"
        >{{ rel.relationType }} ✕</text>
      </g>

      <!-- 中心人物 -->
      <g class="node" @mousedown="startDrag($event, current.id)">
        <circle :cx="center.x" :cy="center.y" :r="34" :fill="current.color" stroke="#fff" stroke-width="3" />
        <text :x="center.x" :y="center.y + 5" text-anchor="middle" fill="#fff" font-size="13" font-weight="600">
          {{ current.name }}
        </text>
      </g>

      <!-- 关联人物节点 -->
      <g
        v-for="rel in relations"
        :key="'n-' + relatedId(rel)"
        class="node"
        @mousedown="startDrag($event, relatedId(rel))"
      >
        <circle
          :cx="nodePos(relatedId(rel)).x"
          :cy="nodePos(relatedId(rel)).y"
          :r="28"
          :fill="relatedChar(relatedId(rel))?.color || '#64748b'"
          stroke="#fff" stroke-width="2"
        />
        <text
          :x="nodePos(relatedId(rel)).x"
          :y="nodePos(relatedId(rel)).y + 5"
          text-anchor="middle" fill="#fff" font-size="12"
        >{{ relatedChar(relatedId(rel))?.name || '?' }}</text>
      </g>
    </svg>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'

const props = defineProps({
  current: { type: Object, required: true },
  allChars: { type: Array, default: () => [] },
  relations: { type: Array, default: () => [] }
})
const emit = defineEmits(['addRelation', 'deleteRelation'])

const W = 800
const H = 560
const svgRef = ref(null)
const center = reactive({ x: W / 2, y: H / 2 })
const positions = reactive({})

function relatedChar(id) {
  return props.allChars.find(c => c.id === id)
}

// 双向关系：判断关系中哪个是关联人物（不是当前人物的那个）
function relatedId(rel) {
  if (String(rel.characterId) === String(props.current.id)) {
    return rel.relatedCharacterId
  }
  return rel.characterId
}

function nodePos(id) {
  if (id === props.current.id) return center
  if (!positions[id]) {
    // 默认环形布局
    const n = props.relations.length
    const idx = props.relations.findIndex(r => relatedId(r) === id)
    const angle = (idx / Math.max(n, 1)) * Math.PI * 2 - Math.PI / 2
    const radius = 200
    positions[id] = {
      x: W / 2 + Math.cos(angle) * radius,
      y: H / 2 + Math.sin(angle) * radius
    }
  }
  return positions[id]
}

watch(() => props.current?.id, () => {
  Object.keys(positions).forEach(k => delete positions[k])
})

// 拖拽
let dragging = null
function startDrag(ev, id) {
  dragging = { id, offX: 0, offY: 0 }
  const pt = toSvgPoint(ev)
  const p = id === props.current.id ? center : positions[id]
  dragging.offX = pt.x - p.x
  dragging.offY = pt.y - p.y
  window.addEventListener('mousemove', onDragMove)
  window.addEventListener('mouseup', onDragEnd)
}
function onDragMove(ev) {
  if (!dragging) return
  const pt = toSvgPoint(ev)
  const p = dragging.id === props.current.id ? center : positions[dragging.id]
  p.x = Math.max(30, Math.min(W - 30, pt.x - dragging.offX))
  p.y = Math.max(30, Math.min(H - 30, pt.y - dragging.offY))
}
function onDragEnd() {
  dragging = null
  window.removeEventListener('mousemove', onDragMove)
  window.removeEventListener('mouseup', onDragEnd)
}
function toSvgPoint(ev) {
  const svg = svgRef.value
  const rect = svg.getBoundingClientRect()
  return {
    x: ((ev.clientX - rect.left) / rect.width) * W,
    y: ((ev.clientY - rect.top) / rect.height) * H
  }
}

function onDrop(ev) {
  ev.preventDefault()
  const id = parseInt(ev.dataTransfer.getData('text/character-id'), 10)
  if (!id) return
  emit('addRelation', id)
}

onMounted(() => {})
</script>

<style scoped>
.graph-wrap {
  border: 2px dashed #cbd5e1; border-radius: 8px; background: #fafafa;
  min-height: 420px; flex: 1; overflow: hidden;
}
.graph-svg { width: 100%; height: 100%; min-height: 420px; }
.node { cursor: grab; }
.node:active { cursor: grabbing; }
.rel-label { cursor: pointer; font-size: 12px; fill: #475569; }
.rel-label:hover { fill: #dc2626; }
</style>
