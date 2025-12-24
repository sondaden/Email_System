<template>
  <div class="p-6">
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-bold text-gray-800">⚠️ Spam</h2>
      <div class="flex items-center gap-4">
        <button 
          v-if="mails.length > 0"
          @click="clearAllSpam"
          class="text-sm bg-red-100 text-red-600 px-3 py-1.5 rounded hover:bg-red-200"
        >
          🗑️ Clear All Spam
        </button>
        <button 
          @click="refresh"
          class="text-gray-500 hover:text-primary-600"
          title="Refresh"
        >
          🔄
        </button>
      </div>
    </div>
    
    <div class="bg-yellow-50 border-l-4 border-yellow-400 p-4 mb-6">
      <p class="text-yellow-800 text-sm">
        ⚠️ These emails have been identified as spam by our AI system. Be cautious with any links or attachments.
      </p>
    </div>
    
    <!-- Loading State -->
    <div v-if="loading" class="flex justify-center py-12">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-primary-600"></div>
    </div>
    
    <!-- Error State -->
    <div v-else-if="error" class="bg-red-50 text-red-600 p-4 rounded-lg">
      {{ error }}
    </div>
    
    <!-- Empty State -->
    <div v-else-if="mails.length === 0" class="text-center py-12">
      <p class="text-gray-500 text-lg">🎉 No spam emails</p>
      <p class="text-gray-400 text-sm mt-2">Your inbox is clean!</p>
    </div>
    
    <!-- Mail List -->
    <div v-else class="bg-white rounded-lg shadow overflow-hidden">
      <div 
        v-for="mail in mails" 
        :key="mail.id"
        @click="openMail(mail.id)"
        class="p-4 border-b cursor-pointer hover:bg-red-50 transition bg-red-25 border-l-4 border-red-400"
      >
        <div class="flex items-center gap-4">
          <div class="w-10 h-10 rounded-full bg-red-100 flex items-center justify-center text-red-600 font-medium">
            {{ getInitials(mail.externalSenderName || mail.sender.fullName) }}
          </div>
          
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2">
              <span class="font-medium text-gray-800">{{ mail.externalSenderName || mail.sender.fullName }}</span>
              <span class="text-xs bg-red-100 text-red-600 px-2 py-0.5 rounded">
                {{ (mail.spamScore * 100).toFixed(0) }}% spam
              </span>
            </div>
            <p class="text-sm text-gray-800">{{ mail.subject }}</p>
            <p class="text-sm text-gray-500 truncate">{{ mail.preview }}</p>
          </div>
          
          <div class="text-right">
            <p class="text-xs text-gray-400">{{ formatDate(mail.createdAt) }}</p>
            <button 
              @click.stop="showDeleteConfirm(mail.id)"
              class="mt-1 text-xs text-red-500 hover:text-red-700"
            >
              🗑️ Delete
            </button>
          </div>
        </div>
      </div>
    </div>
    
    <!-- Confirm Modal -->
    <ConfirmModal
      :show="showModal"
      type="danger"
      title="Delete Email"
      message="Are you sure you want to delete this email? This action cannot be undone."
      confirmText="Delete"
      cancelText="Cancel"
      @confirm="confirmDelete"
      @cancel="cancelDelete"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useMailStore } from '../stores/mail'
import ConfirmModal from '../components/ConfirmModal.vue'

const router = useRouter()
const mailStore = useMailStore()

const mails = computed(() => mailStore.mails)
const loading = computed(() => mailStore.loading)
const error = computed(() => mailStore.error)

const showModal = ref(false)
const mailToDelete = ref(null)

onMounted(() => {
  mailStore.fetchSpam()
})

function refresh() {
  mailStore.fetchSpam()
}

function openMail(id) {
  router.push(`/mail/${id}`)
}

async function clearAllSpam() {
  if (confirm('Are you sure you want to delete ALL spam emails?')) {
    const result = await mailStore.clearSpam()
    if (result.success) {
      alert('All spam emails cleared!')
    } else {
      alert('Failed to clear spam: ' + result.message)
    }
  }
}

function showDeleteConfirm(id) {
  mailToDelete.value = id
  showModal.value = true
}

async function confirmDelete() {
  if (mailToDelete.value) {
    await mailStore.deleteMail(mailToDelete.value)
  }
  showModal.value = false
  mailToDelete.value = null
}

function cancelDelete() {
  showModal.value = false
  mailToDelete.value = null
}

function getInitials(name) {
  if (!name) return '?'
  return name.split(' ').map(n => n[0]).join('').toUpperCase().slice(0, 2)
}

function formatDate(dateString) {
  const date = new Date(dateString)
  return date.toLocaleDateString('en-US', { 
    timeZone: 'Asia/Ho_Chi_Minh',
    month: 'short', 
    day: 'numeric' 
  })
}
</script>
