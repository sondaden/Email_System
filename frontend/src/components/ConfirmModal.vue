<template>
  <Teleport to="body">
    <div 
      v-if="show" 
      class="fixed inset-0 z-50 flex items-center justify-center"
    >
      <!-- Backdrop -->
      <div 
        class="absolute inset-0 bg-black bg-opacity-50 transition-opacity"
        @click="handleCancel"
      ></div>
      
      <!-- Modal -->
      <div class="relative bg-white rounded-lg shadow-xl max-w-md w-full mx-4 transform transition-all">
        <!-- Header -->
        <div class="p-6 pb-4">
          <div class="flex items-center gap-3">
            <div 
              class="w-10 h-10 rounded-full flex items-center justify-center"
              :class="iconBgClass"
            >
              <span class="text-xl">{{ icon }}</span>
            </div>
            <h3 class="text-lg font-semibold text-gray-900">{{ title }}</h3>
          </div>
        </div>
        
        <!-- Content -->
        <div class="px-6 pb-4">
          <p class="text-gray-600">{{ message }}</p>
        </div>
        
        <!-- Actions -->
        <div class="flex justify-end gap-3 px-6 py-4 bg-gray-50 rounded-b-lg">
          <button
            @click="handleCancel"
            class="px-4 py-2 text-gray-700 bg-white border border-gray-300 rounded-lg hover:bg-gray-50 transition font-medium"
          >
            {{ cancelText }}
          </button>
          <button
            @click="handleConfirm"
            class="px-4 py-2 text-white rounded-lg transition font-medium"
            :class="confirmBtnClass"
          >
            {{ confirmText }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  show: {
    type: Boolean,
    default: false
  },
  title: {
    type: String,
    default: 'Confirm'
  },
  message: {
    type: String,
    default: 'Are you sure you want to proceed?'
  },
  type: {
    type: String,
    default: 'warning', // warning, danger, info
    validator: (value) => ['warning', 'danger', 'info'].includes(value)
  },
  confirmText: {
    type: String,
    default: 'Confirm'
  },
  cancelText: {
    type: String,
    default: 'Cancel'
  }
})

const emit = defineEmits(['confirm', 'cancel'])

const icon = computed(() => {
  switch (props.type) {
    case 'danger': return '🗑️'
    case 'info': return 'ℹ️'
    default: return '⚠️'
  }
})

const iconBgClass = computed(() => {
  switch (props.type) {
    case 'danger': return 'bg-red-100'
    case 'info': return 'bg-blue-100'
    default: return 'bg-yellow-100'
  }
})

const confirmBtnClass = computed(() => {
  switch (props.type) {
    case 'danger': return 'bg-red-600 hover:bg-red-700'
    case 'info': return 'bg-blue-600 hover:bg-blue-700'
    default: return 'bg-yellow-600 hover:bg-yellow-700'
  }
})

function handleConfirm() {
  emit('confirm')
}

function handleCancel() {
  emit('cancel')
}
</script>
