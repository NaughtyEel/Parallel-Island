<template>
  <div class="page">
    <!-- 左：人物列表 -->
    <div class="char-list">
      <div class="list-header">
        <span>人物列表</span>
        <el-button size="small" type="primary" :icon="Plus" @click="openDialog()">新增</el-button>
      </div>
      <div
        v-for="c in chars"
        :key="c.id"
        class="char-item"
        :class="{ active: selected && selected.id === c.id }"
        draggable="true"
        @dragstart="onDragStart($event, c)"
        @click="selectChar(c)"
      >
        <span class="swatch" :style="{ background: c.color }"></span>
        <span class="name">{{ c.name }}</span>
        <el-popconfirm title="删除该人物？" @confirm="doDelete(c)">
          <template #reference>
            <el-button size="small" text type="danger" @click.stop>删除</el-button>
          </template>
        </el-popconfirm>
      </div>
    </div>

    <!-- 右：详情 + 图谱 -->
    <div class="char-detail" v-if="selected">
      <div class="detail-head">
        <el-color-picker v-model="selected.color" @change="saveDetail" />
        <el-input v-model="selected.name" class="name-input" @change="saveDetail" />
        <el-button size="small" @click="openDialog(selected)">编辑</el-button>
      </div>
      <el-input
        v-model="selected.backgroundStory"
        type="textarea"
        :rows="4"
        placeholder="背景故事"
        @change="saveDetail"
      />

      <CharacterArtPanel :character-id="selected.id" />

      <div class="graph-title">人物关联图谱（可从左侧列表拖拽人物到图谱中建立关系）</div>
      <CharacterGraph
        :current="selected"
        :all-chars="chars"
        :relations="relations"
        @add-relation="onAddRelation"
        @delete-relation="onDeleteRelation"
      />
    </div>
    <div class="char-detail empty" v-else>
      <el-empty description="选择左侧人物查看详情，或新增人物" />
    </div>

    <el-dialog v-model="dialogVisible" title="人物信息" width="500px">
      <el-form :model="editing" label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="editing.name" />
        </el-form-item>
        <el-form-item label="背景故事">
          <el-input v-model="editing.backgroundStory" type="textarea" :rows="5" />
        </el-form-item>
        <el-form-item label="颜色">
          <el-color-picker v-model="editing.color" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="doSave">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="relDialogVisible" title="新建关系" width="460px">
      <el-form :model="relForm" label-width="90px">
        <el-form-item label="关系对象">
          <el-input :model-value="relTargetName" disabled />
        </el-form-item>
        <el-form-item label="关系类型">
          <el-input v-model="relForm.relationType" placeholder="如：兄弟 / 师徒 / 仇敌" />
        </el-form-item>
        <el-form-item label="关系描述">
          <el-input v-model="relForm.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="relDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRelation">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api'
import { hashColor, nextColor, normalizeColor } from '../utils/palette'
import CharacterGraph from '../components/CharacterGraph.vue'
import CharacterArtPanel from '../components/CharacterArtPanel.vue'

const chars = ref([])
const selected = ref(null)
const relations = ref([])
const dialogVisible = ref(false)
const editing = ref({ id: null, name: '', backgroundStory: '', color: '' })

const relDialogVisible = ref(false)
const relForm = ref({ characterId: null, relatedCharacterId: null, relationType: '', description: '' })
const relTargetName = ref('')

async function load() {
  const rows = await http.get('/character') || []
  chars.value = rows.map(normalizeColor)
}

async function selectChar(c) {
  selected.value = c
  await loadRelations(c.id)
}

async function loadRelations(id) {
  relations.value = await http.get(`/character/${id}/relations`) || []
}

function onDragStart(ev, c) {
  ev.dataTransfer.setData('text/character-id', String(c.id))
}

function onAddRelation(targetId) {
  const target = chars.value.find(c => c.id === targetId)
  if (!target || !selected.value) return
  if (target.id === selected.value.id) {
    ElMessage.warning("不能与自己建立关系")
    return
  }
  relTargetName.value = target.name
  relForm.value = {
    characterId: selected.value.id,
    relatedCharacterId: targetId,
    relationType: '',
    description: ''
  }
  relDialogVisible.value = true
}

async function saveRelation() {
  await http.post('/character/relation', relForm.value)
  ElMessage.success('关系已建立')
  relDialogVisible.value = false
  await loadRelations(selected.value.id)
}

async function onDeleteRelation(rel) {
  await http.delete(`/character/relation/${rel.id}`)
  ElMessage.success('关系已删除')
  await loadRelations(selected.value.id)
}

function openDialog(row) {
  if (row) {
    editing.value = { ...row }
  } else {
    editing.value = { id: null, name: '', backgroundStory: '', color: nextColor(chars.value.map(c => c.color)) }
  }
  dialogVisible.value = true
}

async function doSave() {
  if (!editing.value.name.trim()) {
    ElMessage.warning('请输入名称')
    return
  }
  if (editing.value.id) {
    await http.put(`/character/${editing.value.id}`, editing.value)
  } else {
    if (!editing.value.color) editing.value.color = hashColor(editing.value.name)
    await http.post('/character', editing.value)
  }
  ElMessage.success('保存成功')
  dialogVisible.value = false
  await load()
  if (selected.value) {
    const fresh = chars.value.find(c => c.id === editing.value.id)
    if (fresh) selected.value = { ...fresh }
  }
}

async function saveDetail() {
  if (!selected.value) return
  await http.put(`/character/${selected.value.id}`, { ...selected.value })
  await load()
}

async function doDelete(c) {
  await http.delete(`/character/${c.id}`)
  ElMessage.success('已删除')
  if (selected.value && selected.value.id === c.id) selected.value = null
  await load()
}

onMounted(load)
</script>

<style scoped>
.page { display: flex; height: 100%; overflow: hidden; }
.char-list {
  width: 260px; flex-shrink: 0; background: #fff; border-right: 1px solid #e5e7eb;
  overflow-y: auto; padding: 10px;
}
.list-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; font-weight: 600; }
.char-item {
  display: flex; align-items: center; gap: 8px; padding: 8px; border-radius: 6px;
  cursor: move; margin-bottom: 4px; border: 1px solid transparent;
}
.char-item:hover { background: #f3f4f6; }
.char-item.active { background: #eef2ff; border-color: #c7d2fe; }
.swatch { width: 16px; height: 16px; border-radius: 3px; flex-shrink: 0; }
.name { flex: 1; font-size: 14px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.char-detail { flex: 1; padding: 16px; overflow: auto; display: flex; flex-direction: column; gap: 12px; }
.detail-head { display: flex; gap: 10px; align-items: center; }
.name-input { flex: 1; }
.graph-title { font-size: 13px; color: #6b7280; margin-top: 8px; }
.empty { align-items: center; justify-content: center; }
</style>
