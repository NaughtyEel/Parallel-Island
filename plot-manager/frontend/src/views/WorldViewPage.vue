<template>
  <div class="page">
    <div class="page-header">
      <h2>{{ title }}</h2>
      <el-button type="primary" :icon="Plus" @click="openDialog()">新增</el-button>
    </div>

    <el-table :data="list" v-loading="loading" stripe class="wv-table">
      <el-table-column label="颜色" width="80">
        <template #default="{ row }">
          <span class="color-dot" :style="{ background: row.color }"></span>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="名称" width="220" />
      <el-table-column prop="description" label="详细描述" show-overflow-tooltip />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openDialog(row)">编辑</el-button>
          <el-popconfirm title="确认删除？" @confirm="doDelete(row)">
            <template #reference>
              <el-button size="small" type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editing.id ? '编辑' : '新增'" width="520px">
      <el-form :model="editing" label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="editing.name" placeholder="请输入名称" />
        </el-form-item>
        <el-form-item label="详细描述">
          <el-input v-model="editing.description" type="textarea" :rows="5" placeholder="请输入详细描述" />
        </el-form-item>
        <el-form-item label="颜色标识">
          <el-color-picker v-model="editing.color" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="doSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api'
import { hashColor, nextColor, normalizeColor } from '../utils/palette'

const props = defineProps({
  type: { type: String, required: true },
  title: { type: String, required: true }
})

const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const editing = ref({ id: null, name: '', description: '', color: '' })

async function load() {
  loading.value = true
  try {
    const rows = await http.get('/world-view', { params: { type: props.type } }) || []
    list.value = rows.map(normalizeColor)
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    editing.value = { ...row }
  } else {
    editing.value = { id: null, name: '', description: '', color: nextColor(list.value.map(r => r.color)) }
  }
  dialogVisible.value = true
}

async function doSave() {
  if (!editing.value.name.trim()) {
    ElMessage.warning('请输入名称')
    return
  }
  const body = {
    type: props.type,
    name: editing.value.name,
    description: editing.value.description || '',
    color: editing.value.color || hashColor(editing.value.name)
  }
  if (editing.value.id) {
    await http.put(`/world-view/${editing.value.id}`, body)
  } else {
    await http.post('/world-view', body)
  }
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function doDelete(row) {
  await http.delete(`/world-view/${row.id}`)
  ElMessage.success('已删除')
  load()
}

watch(() => props.type, load)
onMounted(load)
</script>

<style scoped>
.page { padding: 20px; overflow: auto; height: 100%; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.page-header h2 { margin: 0; font-size: 20px; }
.color-dot {
  display: inline-block; width: 22px; height: 22px; border-radius: 4px;
  border: 1px solid #e5e7eb; vertical-align: middle;
}
</style>
