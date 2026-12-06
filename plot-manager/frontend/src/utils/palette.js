// 统一的设定配色盘：人文、世界观共用。
// 新条目按“用得最少的颜色”自动分配，旧的默认蓝（#3b82f6）会被识别为“未设置”，
// 用名称 + id 做稳定哈希重新上色，因此同一条设定每次刷新颜色不变。

export const PALETTE = [
  '#c65f4a', '#c98a3e', '#b09a3c', '#6f9f5e', '#4f9d8f',
  '#4f86c6', '#7a6fc9', '#b06fa0', '#8a8f9c', '#9a6b4f',
  '#d07a8a', '#5c9ea8'
]

export const LEGACY_DEFAULT = '#3b82f6'

export function isLegacyColor(color) {
  return !color || String(color).trim().toLowerCase() === LEGACY_DEFAULT
}

export function hashColor(seed) {
  const s = String(seed == null ? '' : seed)
  let h = 0
  for (let i = 0; i < s.length; i++) {
    h = (h * 31 + s.charCodeAt(i)) >>> 0
  }
  return PALETTE[h % PALETTE.length]
}

export function nextColor(used = []) {
  const counts = new Map()
  for (const c of used) {
    const k = String(c || '').toLowerCase()
    if (!k) continue
    counts.set(k, (counts.get(k) || 0) + 1)
  }
  let best = PALETTE[0]
  let bestCount = Number.POSITIVE_INFINITY
  for (const c of PALETTE) {
    const n = counts.get(c.toLowerCase()) || 0
    if (n < bestCount) {
      best = c
      bestCount = n
    }
  }
  return best
}

export function normalizeColor(item) {
  if (!item) return item
  const color = isLegacyColor(item.color)
    ? hashColor(`${item.name || ''}|${item.id == null ? '' : item.id}`)
    : item.color
  return { ...item, color }
}
