<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { ElButton, ElDialog, ElForm, ElFormItem, ElInput, ElOption, ElSelect } from 'element-plus'
import { updateOrder } from '@/api'
import type { OrderStatus, OrderVO } from '@/types'
import { notify } from '@/utils/notify'

/** 管理员编辑订单弹窗：可修改收货地址与交易状态 */
const props = defineProps<{ order: OrderVO | null }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

const form = reactive({ purchaserAddress: '', goodsStatus: 0 as OrderStatus })
const saving = ref(false)

watch(visible, (v) => {
  if (!v || !props.order) return
  form.purchaserAddress = props.order.purchaserAddress ?? ''
  form.goodsStatus = props.order.goodsStatus
})

/** 保存订单修改 */
async function onSave(): Promise<void> {
  if (!props.order) return
  saving.value = true
  try {
    await updateOrder({
      id: props.order.id,
      purchaserAddress: form.purchaserAddress.trim() || undefined,
      goodsStatus: form.goodsStatus,
    })
    notify('订单已更新', 'success')
    visible.value = false
    emit('saved')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <ElDialog v-model="visible" title="编辑订单" width="460px" :close-on-click-modal="false">
    <ElForm label-width="84px">
      <ElFormItem label="订单 ID">
        <span class="mono">{{ order?.id ?? '—' }}</span>
      </ElFormItem>
      <ElFormItem label="收货地址">
        <ElInput v-model="form.purchaserAddress" maxlength="255" clearable placeholder="留空则不修改" />
      </ElFormItem>
      <ElFormItem label="交易状态">
        <ElSelect v-model="form.goodsStatus" :disabled="order?.goodsStatus === 2" style="width: 100%">
          <ElOption label="待付款" :value="0" />
          <ElOption label="已完成" :value="1" />
          <ElOption label="已取消" :value="2" />
        </ElSelect>
        <p class="hint">
          {{ order?.goodsStatus === 2 ? '已取消的订单不可恢复' : '改为已取消时后端会回补商品库存' }}
        </p>
      </ElFormItem>
    </ElForm>
    <template #footer>
      <ElButton @click="visible = false">取消</ElButton>
      <ElButton type="primary" :loading="saving" @click="onSave">保存</ElButton>
    </template>
  </ElDialog>
</template>

<style scoped>
.mono { font-family: var(--font-mono); font-size: 12px; color: #4a5670; }
.hint { margin-top: 4px; font-size: 12px; color: #7d8aa3; line-height: 1.5; }
</style>
