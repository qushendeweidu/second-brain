<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import {
  ElButton,
  ElCard,
  ElForm,
  ElFormItem,
  ElInput,
  ElMessageBox,
  ElOption,
  ElPagination,
  ElSelect,
  ElTable,
  ElTableColumn,
  ElTag,
  vLoading,
} from 'element-plus'
import { Delete, Refresh, Search } from '@element-plus/icons-vue'
import { deleteOrder, deleteUserOrders, listUserOrders } from '@/api'
import type { OrderStatus, OrderVO } from '@/types'
import { formatTime } from '@/utils/format'
import { fileUrl } from '@/utils/request'
import { notify } from '@/utils/notify'
import OrderEditDialog from './components/OrderEditDialog.vue'

const route = useRoute()

/** 筛选表单：管理员必须指定买家用户 id */
const filters = reactive({
  userId: '',
  goodsStatus: undefined as OrderStatus | undefined,
})
const page = reactive({ pageNum: 1, pageSize: 10, total: 0 })
const rows = ref<OrderVO[]>([])
const loading = ref(false)

const STATUS_OPTIONS: { label: string; value: OrderStatus; tag: 'warning' | 'success' | 'info' }[] = [
  { label: '待付款', value: 0, tag: 'warning' },
  { label: '已完成', value: 1, tag: 'success' },
  { label: '已取消', value: 2, tag: 'info' },
]

const current = ref<OrderVO | null>(null)
const editOpen = ref(false)

/**
 * 获取状态文案与标签色。
 * @param status 交易状态
 * @returns 文案与标签类型
 */
function statusMeta(status: OrderStatus): { label: string; tag: 'warning' | 'success' | 'info' } {
  return STATUS_OPTIONS.find((o) => o.value === status) ?? { label: '未知', tag: 'info' }
}

/** 拉取当前筛选用户的订单列表 */
async function load(): Promise<void> {
  if (!filters.userId.trim()) {
    rows.value = []
    page.total = 0
    return
  }
  loading.value = true
  try {
    const res = await listUserOrders({
      userId: filters.userId.trim(),
      goodsStatus: filters.goodsStatus,
      pageDTO: { pageNum: page.pageNum, pageSize: page.pageSize },
    })
    rows.value = res.records
    page.total = res.total
  } finally {
    loading.value = false
  }
}

/** 查询（回到第一页） */
function onSearch(): void {
  if (!filters.userId.trim()) {
    notify('请先输入买家用户 ID', 'error')
    return
  }
  page.pageNum = 1
  load()
}

/** 重置筛选 */
function onReset(): void {
  filters.userId = ''
  filters.goodsStatus = undefined
  onSearch()
}

/**
 * 打开编辑弹窗。
 * @param row 目标订单
 */
function openEdit(row: OrderVO): void {
  current.value = row
  editOpen.value = true
}

/**
 * 删除单笔订单（逻辑删除，二次确认）。
 * @param row 目标订单
 */
async function onDelete(row: OrderVO): Promise<void> {
  const ok = await ElMessageBox.confirm(`将逻辑删除订单 #${row.id}，删除后不再展示。`, '删除订单', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    confirmButtonClass: 'el-button--danger',
  }).catch(() => false)
  if (!ok) return
  await deleteOrder(row.id)
  notify('订单已删除', 'success')
  if (rows.value.length === 1 && page.pageNum > 1) page.pageNum--
  load()
}

/** 批量删除当前用户作为买家的全部订单（二次确认） */
async function onDeleteAllOfUser(): Promise<void> {
  const userId = filters.userId.trim()
  if (!userId) {
    notify('请先输入买家用户 ID', 'error')
    return
  }
  const ok = await ElMessageBox.confirm(
    `将逻辑删除用户 #${userId} 作为买家的全部订单，删除后不再展示。`,
    '删除该用户全部订单',
    { type: 'warning', confirmButtonText: '全部删除', cancelButtonText: '取消', confirmButtonClass: 'el-button--danger' },
  ).catch(() => false)
  if (!ok) return
  const count = await deleteUserOrders(userId)
  notify(count > 0 ? `已删除 ${count} 笔订单` : '该用户暂无可删除的订单', count > 0 ? 'success' : 'info')
  page.pageNum = 1
  load()
}

onMounted(() => {
  const queryId = String(route.query.userId ?? '').trim()
  if (queryId) filters.userId = queryId
  load()
})

// 从用户管理跳转过来时同步买家过滤条件
watch(
  () => route.query.userId,
  (value) => {
    const queryId = String(value ?? '').trim()
    if (queryId && queryId !== filters.userId) {
      filters.userId = queryId
      page.pageNum = 1
      load()
    }
  },
)
</script>

<template>
  <div class="order-list">
    <ElCard shadow="never" class="filter-card">
      <ElForm :model="filters" inline label-width="84px" class="filter-form" @submit.prevent="onSearch">
        <ElFormItem label="买家用户">
          <ElInput v-model="filters.userId" clearable placeholder="请输入用户 ID" style="width: 180px" />
        </ElFormItem>
        <ElFormItem label="交易状态">
          <ElSelect v-model="filters.goodsStatus" clearable placeholder="全部">
            <ElOption v-for="o in STATUS_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem class="action-item">
          <div class="btn-row">
            <ElButton type="primary" :icon="Search" native-type="submit">查询</ElButton>
            <ElButton :icon="Refresh" @click="onReset">重置</ElButton>
          </div>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card">
      <div class="toolbar">
        <span class="toolbar-title">共 {{ page.total }} 笔订单</span>
        <div class="btn-row">
          <ElButton type="danger" plain :icon="Delete" :disabled="!filters.userId.trim()" @click="onDeleteAllOfUser">
            删除该用户全部订单
          </ElButton>
        </div>
      </div>

      <div class="paginated-table">
        <ElTable v-loading="loading" :data="rows" row-key="id" stripe>
          <ElTableColumn prop="id" label="订单ID" width="90" />
          <ElTableColumn label="商品" min-width="220">
            <template #default="{ row }">
              <div class="goods-cell">
                <div class="thumb">
                  <img v-if="row.goodsImage" :src="fileUrl(row.goodsImage)" :alt="row.goodsName ?? '商品'" />
                </div>
                <div class="goods-cell-text">
                  <div class="name">{{ row.goodsName ?? `商品 #${row.goodsId}` }}</div>
                  <div class="sub">商品 ID {{ row.goodsId }}</div>
                </div>
              </div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="买卖双方" min-width="140">
            <template #default="{ row }">
              <div class="sub">买家 #{{ row.purchaserUserId }}</div>
              <div class="sub">卖家 #{{ row.sellerUserId }}</div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="数量 / 单价" width="140">
            <template #default="{ row }">
              <div class="mono">× {{ row.quantity }}</div>
              <div class="mono sub">¥{{ Number(row.unitPrice).toFixed(2) }}</div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="交易状态" width="96">
            <template #default="{ row }">
              <ElTag :type="statusMeta(row.goodsStatus).tag" size="small">{{ statusMeta(row.goodsStatus).label }}</ElTag>
            </template>
          </ElTableColumn>
          <ElTableColumn label="收货 / 发货地址" min-width="240">
            <template #default="{ row }">
              <div class="addr">{{ row.purchaserAddress || '—' }}</div>
              <div class="addr sub">{{ row.sellerAddress || '—' }}</div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="创建时间" width="170">
            <template #default="{ row }"><span class="mono">{{ formatTime(row.createTime) }}</span></template>
          </ElTableColumn>
          <ElTableColumn label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <div class="op-cell">
                <ElButton link type="primary" @click="openEdit(row as OrderVO)">编辑</ElButton>
                <ElButton link type="danger" @click="onDelete(row as OrderVO)">删除</ElButton>
              </div>
            </template>
          </ElTableColumn>
        </ElTable>
      </div>

      <div class="paginated-footer">
        <ElPagination
          v-model:current-page="page.pageNum"
          v-model:page-size="page.pageSize"
          :total="page.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="load"
          @size-change="onSearch"
        />
      </div>
    </ElCard>

    <OrderEditDialog v-model="editOpen" :order="current" @saved="load" />
  </div>
</template>

<style scoped>
.order-list { display: flex; flex-direction: column; gap: 16px; }
.filter-card, .table-card { border-color: #dbe3ef; background: #fbfcff; }
.filter-form :deep(.el-form-item) { margin-right: 16px; margin-bottom: 14px; }
.filter-form :deep(.el-select) { width: 180px; }
.toolbar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; gap: 12px; }
.toolbar-title { font-size: 14px; color: #4a5670; }
.goods-cell { display: flex; align-items: center; gap: 10px; }
.thumb { width: 44px; height: 44px; flex-shrink: 0; overflow: hidden; border-radius: 8px; background: #e7eef9; }
.thumb img { width: 100%; height: 100%; object-fit: cover; }
.goods-cell-text { min-width: 0; }
.name { color: #14213d; font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.sub { color: #7d8aa3; font-size: 12px; }
.mono { font-family: var(--font-mono); font-size: 12px; }
.addr { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 240px; }
.op-cell { display: flex; align-items: center; gap: 12px; }
.op-cell .el-button { margin: 0 !important; }
.paginated-footer { display: flex; justify-content: flex-end; margin-top: 16px; }

@media (max-width: 767px) {
  .filter-form :deep(.el-form-item) { width: 100%; margin-right: 0; }
  .filter-form :deep(.el-select) { width: 100%; }
  .toolbar { flex-direction: column; align-items: stretch; }
  .paginated-table :deep(.el-table__header),
  .paginated-table :deep(.el-table__body) { min-width: 1000px !important; width: auto !important; }
  .paginated-table :deep(.el-table__body-wrapper) { overflow-x: auto !important; }
  .paginated-table :deep(.cell) { white-space: nowrap !important; }
  .paginated-footer { flex-wrap: wrap; justify-content: flex-start; overflow-x: auto; }
}
</style>
