<template>
  <div class="art-panel">
    <!-- 设定稿：三视图 -->
    <div class="art-block">
      <div class="art-head">
        <span class="art-title">设定稿（三视图）</span>
        <span class="art-hint">点击卡片上传图片，可粘贴图片地址</span>
      </div>
      <div class="sheet-row">
        <div
          v-for="s in sheets"
          :key="s.id"
          class="sheet-card"
          :class="{ empty: !s.image }"
          @click="!isGuest && openEditor(s)"
        >
          <img v-if="s.image" :src="imgSrc(s.image)" :alt="s.name" class="sheet-img" @click.stop="preview(s)" />
          <div v-else class="sheet-placeholder">
            <span class="ph-icon">＋</span>
            <span class="ph-text">{{ s.name }}</span>
          </div>
          <div class="sheet-name">{{ s.name }}</div>
        </div>
      </div>
    </div>

    <!-- 情绪图 -->
    <div class="art-block">
      <div class="art-head">
        <span class="art-title">情绪图</span>
        <div class="art-actions">
          <el-button size="small" @click="previewAll" :disabled="!emotions.length">总览</el-button>
          <el-button size="small" type="primary" plain :icon="Plus" :disabled="isGuest" @click="addEmotion">添加情绪</el-button>
        </div>
      </div>
      <div class="emotion-grid">
        <div
          v-for="e in emotions"
          :key="e.id"
          class="emotion-card"
        >
          <div class="emotion-img-wrap" @click="e.image ? preview(e) : (!isGuest && openEditor(e))">
            <img v-if="e.image" :src="imgSrc(e.image)" :alt="e.name" class="emotion-img" />
            <div v-else class="emotion-placeholder">
              <span class="ph-icon">＋</span>
            </div>
          </div>
          <div class="emotion-caption">
            <span class="emotion-name">{{ e.name }}</span>
            <span class="emotion-note">{{ e.caption || '（未填写状态说明）' }}</span>
          </div>
          <div class="emotion-ops">
            <el-button size="small" text :disabled="isGuest" @click="openEditor(e)">编辑</el-button>
            <el-button size="small" text type="danger" :disabled="isGuest" @click="removeArt(e)">删除</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 编辑条目 -->
    <el-dialog v-model="editorVisible" :title="editorTitle" width="620px" @closed="resetEditor">
      <el-form label-width="90px" size="small">
        <el-form-item label="名称">
          <el-input v-model="form.name" :placeholder="form.category === 'SHEET' ? '正面 / 侧面 / 背面' : '说话 / 微笑 / 惊讶…'" />
        </el-form-item>
        <el-form-item v-if="form.category === 'EMOTION'" label="状态说明">
          <el-input v-model="form.caption" type="textarea" :rows="3" placeholder="这张图对应什么状态、什么时候用" />
        </el-form-item>
        <el-form-item label="图片">
          <div class="upload-row">
            <el-button size="small" :disabled="isGuest" @click="pickFile">选择本地图片</el-button>
            <span class="upload-hint">{{ uploadState || '自动压缩后上传到服务器，或直接粘贴地址' }}</span>
          </div>
          <el-input v-model="form.image" placeholder="https://… 或 data:image/…" class="url-input" :disabled="isGuest" />
          <input ref="fileRef" type="file" accept="image/*" style="display:none" @change="onFile" />
          <div v-if="form.image" class="upload-preview">
            <img :src="imgSrc(form.image)" alt="预览" />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="isGuest" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 大图预览 -->
    <el-dialog v-model="previewVisible" :title="previewTitle" width="760px">
      <div class="preview-wrap">
        <img v-if="previewImage" :src="imgSrc(previewImage)" alt="预览" />
      </div>
      <div v-if="previewCaption" class="preview-caption">{{ previewCaption }}</div>
    </el-dialog>

    <!-- 情绪总览 -->
    <el-dialog v-model="allVisible" title="情绪总览" width="860px">
      <div class="all-grid">
        <div v-for="e in emotionsWithImage" :key="e.id" class="all-card">
          <img :src="imgSrc(e.image)" :alt="e.name" />
          <div class="all-name">{{ e.name }}</div>
          <div class="all-note">{{ e.caption || '' }}</div>
        </div>
      </div>
      <el-empty v-if="!emotionsWithImage.length" description="还没有上传情绪图" :image-size="70" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api'
import { isGuest } from '../store/auth'

const props = defineProps({
  characterId: { type: Number, default: null }
})
const emit = defineEmits(['changed'])

const arts = ref([])
const editorVisible = ref(false)
const previewVisible = ref(false)
const allVisible = ref(false)
const saving = ref(false)
const fileRef = ref(null)
const form = reactive({ id: null, category: 'EMOTION', name: '', caption: '', image: '' })
const uploadState = ref('')

/** 后端返回的是 /api/files/xxx，部署在子路径时需补上 BASE_URL 前缀 */
function imgSrc(src) {
  if (!src) return ''
  if (src.startsWith('/api/')) {
    const base = import.meta.env.BASE_URL.replace(/\/$/, '')
    return base + src
  }
  return src
}

const previewImage = ref('')
const previewTitle = ref('')
const previewCaption = ref('')

const sheets = computed(() => arts.value.filter(a => a.category === 'SHEET'))
const emotions = computed(() => arts.value.filter(a => a.category === 'EMOTION'))
const emotionsWithImage = computed(() => emotions.value.filter(e => e.image))
const editorTitle = computed(() => (form.id ? '编辑图片' : '添加图片'))

async function load() {
  if (!props.characterId) { arts.value = []; return }
  arts.value = await http.get(`/character/${props.characterId}/arts`) || []
}

watch(() => props.characterId, load, { immediate: true })

function openEditor(art) {
  form.id = art.id
  form.category = art.category
  form.name = art.name || ''
  form.caption = art.caption || ''
  form.image = art.image || ''
  editorVisible.value = true
}

function resetEditor() {
  form.id = null
  form.name = ''
  form.caption = ''
  form.image = ''
}

async function addEmotion() {
  const body = { category: 'EMOTION', name: '新情绪', caption: '', image: '' }
  try {
    const created = await http.post(`/character/${props.characterId}/art`, body)
    await load()
    const art = arts.value.find(a => a.id === created.id) || created
    openEditor(art)
  } catch (e) {
    ElMessage.error('添加失败：' + (e?.message || e))
  }
}

async function save() {
  if (!form.name || !form.name.trim()) {
    ElMessage.warning('请填写名称')
    return
  }
  saving.value = true
  try {
    await http.put(`/character/art/${form.id}`, {
      name: form.name.trim(),
      caption: form.caption || '',
      image: form.image || ''
    })
    editorVisible.value = false
    await load()
    emit('changed')
    ElMessage.success('已保存')
  } catch (e) {
    ElMessage.error('保存失败：' + (e?.message || e))
  } finally {
    saving.value = false
  }
}

async function removeArt(art) {
  if (isGuest.value) return
  try {
    await http.delete(`/character/art/${art.id}`)
    await load()
    emit('changed')
    ElMessage.success('已删除')
  } catch (e) {
    ElMessage.error('删除失败：' + (e?.message || e))
  }
}

function preview(art) {
  previewImage.value = art.image
  previewTitle.value = art.name
  previewCaption.value = art.caption || ''
  previewVisible.value = true
}

function previewAll() {
  allVisible.value = true
}

function pickFile() {
  fileRef.value?.click()
}

/** 本地图片 → canvas 压缩 → data URL（避免把几 MB 的原图写进数据库） */
async function onFile(ev) {
  const file = ev.target.files?.[0]
  if (!file) return

  // 先压到 1600px 内，再上传到服务器，数据库里只存地址
  const compressed = await compress(file)
  uploadState.value = '上传中…'
  try {
    const fd = new FormData()
    fd.append('file', compressed, (file.name || 'image').replace(/\.[^.]+$/, '') + '.webp')
    const res = await http.post('/files', fd)
    form.image = res.url
    ElMessage.success('已上传')
  } catch (e) {
    ElMessage.error('上传失败：' + (e?.message || e))
  } finally {
    uploadState.value = ''
    ev.target.value = ''
  }
}

/** 本地图片 → canvas 压缩 → Blob（webp） */
function compress(file) {
  return new Promise((resolve) => {
    const reader = new FileReader()
    reader.onload = () => {
      const img = new Image()
      img.onload = () => {
        const max = 1600
        const scale = Math.min(1, max / Math.max(img.width, img.height))
        const w = Math.round(img.width * scale)
        const h = Math.round(img.height * scale)
        const canvas = document.createElement('canvas')
        canvas.width = w
        canvas.height = h
        canvas.getContext('2d').drawImage(img, 0, 0, w, h)
        canvas.toBlob((blob) => resolve(blob), 'image/webp', 0.9)
      }
      img.src = reader.result
    }
    reader.readAsDataURL(file)
  })
}

function legacyOnFile(ev) {
  const file = ev.target.files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    const img = new Image()
    img.onload = () => {
      const max = 1200
      const scale = Math.min(1, max / Math.max(img.width, img.height))
      const w = Math.round(img.width * scale)
      const h = Math.round(img.height * scale)
      const canvas = document.createElement('canvas')
      canvas.width = w
      canvas.height = h
      canvas.getContext('2d').drawImage(img, 0, 0, w, h)
      let dataUrl = canvas.toDataURL('image/webp', 0.86)
      if (!dataUrl.startsWith('data:image/webp')) {
        dataUrl = canvas.toDataURL('image/jpeg', 0.86)
      }
      form.image = dataUrl
      ElMessage.success(`已载入图片 ${w}×${h}`)
    }
    img.src = reader.result
  }
  reader.readAsDataURL(file)
  ev.target.value = ''
}
</script>

<style scoped>
.art-panel { display: flex; flex-direction: column; gap: 16px; }
.art-block { border-top: 1px dashed rgba(180, 195, 215, 0.6); padding-top: 12px; }
.art-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.art-title { font-size: 13px; font-weight: 700; color: #3d4f63; }
.art-hint { font-size: 12px; color: #9ca3af; }
.art-actions { display: flex; gap: 8px; }

.sheet-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.sheet-card {
  border: 1px solid #d7e0ec; border-radius: 10px; overflow: hidden;
  background: #fbfdff; cursor: pointer; transition: all 0.15s;
}
.sheet-card:hover { border-color: #5b8def; box-shadow: 0 2px 10px rgba(91, 141, 239, 0.15); }
.sheet-card.empty { border-style: dashed; }
.sheet-img { width: 100%; height: 190px; object-fit: contain; background: #f4f7fb; display: block; }
.sheet-placeholder {
  height: 190px; display: flex; flex-direction: column; align-items: center;
  justify-content: center; gap: 6px; color: #9ca3af; background: #f7fafd;
}
.ph-icon { font-size: 22px; }
.ph-text { font-size: 12px; }
.sheet-name { text-align: center; font-size: 12px; color: #5a6a7e; padding: 6px 0; border-top: 1px solid #eef2f7; }

.emotion-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 12px; }
.emotion-card {
  border: 1px solid #d7e0ec; border-radius: 10px; overflow: hidden;
  background: #fff; display: flex; flex-direction: column;
}
.emotion-img-wrap { height: 170px; cursor: pointer; background: #f7fafd; }
.emotion-img { width: 100%; height: 100%; object-fit: contain; display: block; }
.emotion-placeholder { height: 100%; display: flex; align-items: center; justify-content: center; color: #b6c2d2; }
.emotion-caption {
  padding: 6px 8px; border-top: 1px solid #eef2f7;
  display: flex; flex-direction: column; gap: 2px; flex: 1;
}
.emotion-name { font-size: 12px; font-weight: 700; color: #3d4f63; }
.emotion-note {
  font-size: 11.5px; color: #7a8aa0; line-height: 1.5;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.emotion-ops { display: flex; justify-content: space-between; padding: 0 4px 4px; }

.upload-row { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.upload-hint { font-size: 12px; color: #9ca3af; }
.url-input { margin-bottom: 8px; }
.upload-preview img { max-width: 100%; max-height: 260px; border: 1px solid #e5e7eb; border-radius: 8px; }

.preview-wrap { text-align: center; }
.preview-wrap img { max-width: 100%; max-height: 70vh; border-radius: 8px; }
.preview-caption { margin-top: 10px; font-size: 13px; color: #5a6a7e; text-align: center; }

.all-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(170px, 1fr)); gap: 14px; }
.all-card { border: 1px solid #e5e7eb; border-radius: 10px; overflow: hidden; }
.all-card img { width: 100%; height: 190px; object-fit: contain; background: #f7fafd; display: block; }
.all-name { font-size: 12px; font-weight: 700; color: #3d4f63; padding: 6px 8px 0; }
.all-note { font-size: 11.5px; color: #7a8aa0; padding: 2px 8px 8px; }
</style>
