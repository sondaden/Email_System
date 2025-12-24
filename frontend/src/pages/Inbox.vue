<template>
  <div class="p-6">
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-bold text-gray-800">📥 Inbox</h2>
      <button 
        @click="refresh"
        class="text-gray-500 hover:text-primary-600"
        title="Refresh"
      >
        🔄
      </button>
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
      <p class="text-gray-500 text-lg">Your inbox is empty</p>
      <router-link to="/compose" class="text-primary-600 hover:underline mt-2 inline-block">
        Send your first email
      </router-link>
    </div>
    
    <!-- Mail List -->
    <div v-else class="bg-white rounded-lg shadow overflow-hidden">
      <div 
        v-for="mail in mails" 
        :key="mail.id"
        @click="openMail(mail.id)"
        class="mail-item group"
        :class="{ 'unread': !mail.isRead, 'spam': mail.isSpam }"
      >
        <div class="flex items-center gap-4">
          <!-- Avatar -->
          <div class="w-10 h-10 rounded-full bg-primary-100 flex items-center justify-center text-primary-600 font-medium">
            {{ getInitials(mail.externalSenderName || mail.sender.fullName) }}
          </div>
          
          <!-- Content -->
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2">
              <span class="font-medium text-gray-800" :class="{ 'font-bold': !mail.isRead }">
                {{ mail.externalSenderName || mail.sender.fullName }}
              </span>
              <span v-if="mail.isSpam" class="text-xs bg-red-100 text-red-600 px-2 py-0.5 rounded">
                SPAM
              </span>
              <span v-if="mail.isEncrypted" class="text-xs" title="Encrypted">
                🔒
              </span>
            </div>
            <p class="text-sm text-gray-800" :class="{ 'font-semibold': !mail.isRead }">
              {{ mail.subject }}
            </p>
            <p class="text-sm text-gray-500 truncate">
              {{ mail.preview }}
            </p>
          </div>
          
          <!-- Date & Actions -->
          <div class="flex items-center gap-2">
            <!-- Hover Actions -->
            <div class="hidden group-hover:flex items-center gap-1">
              <button 
                @click.stop="toggleRead(mail)"
                class="p-2 rounded hover:bg-gray-200 transition"
                :title="mail.isRead ? 'Mark as unread' : 'Mark as read'"
              >
                {{ mail.isRead ? '📩' : '📖' }}
              </button>
              <button 
                @click.stop="showDeleteConfirm(mail.id)"
                class="p-2 rounded hover:bg-red-100 text-red-500 transition"
                title="Delete"
              >
                🗑️
              </button>
            </div>
            
            <!-- Date (hide on hover) -->
            <div class="group-hover:hidden text-right min-w-[60px]">
              <p class="text-xs text-gray-400">
                {{ formatDate(mail.createdAt) }}
              </p>
              <div v-if="mail.isSpam" class="mt-1">
                <span class="text-xs text-red-500">
                  {{ (mail.spamScore * 100).toFixed(0) }}% spam
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <!-- Pagination -->
    <div v-if="pagination.totalPages > 1" class="flex justify-center gap-2 mt-6">
      <button 
        @click="goToPage(pagination.page - 1)"
        :disabled="pagination.page === 0"
        class="px-4 py-2 border rounded-lg disabled:opacity-50"
      >
        Previous
      </button>
      <span class="px-4 py-2">
        Page {{ pagination.page + 1 }} of {{ pagination.totalPages }}
      </span>
      <button 
        @click="goToPage(pagination.page + 1)"
        :disabled="pagination.page >= pagination.totalPages - 1"
        class="px-4 py-2 border rounded-lg disabled:opacity-50"
      >
        Next
      </button>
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
const pagination = computed(() => mailStore.pagination)

const showModal = ref(false)
const mailToDelete = ref(null)

onMounted(() => {
  mailStore.fetchInbox()
  mailStore.fetchUnreadCount()
})

function refresh() {
  mailStore.fetchInbox(pagination.value.page)
  mailStore.fetchUnreadCount()
}

function openMail(id) {
  router.push(`/mail/${id}`)
}

function goToPage(page) {
  mailStore.fetchInbox(page)
}

async function toggleRead(mail) {
  if (mail.isRead) {
    await mailStore.markAsUnread(mail.id)
  } else {
    await mailStore.markAsRead(mail.id)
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
  const now = new Date()
  const diff = now - date
  const options = { timeZone: 'Asia/Ho_Chi_Minh' }
  
  if (diff < 86400000) { // Less than 24 hours
    return date.toLocaleTimeString('en-US', { ...options, hour: '2-digit', minute: '2-digit' })
  } else if (diff < 604800000) { // Less than 7 days
    return date.toLocaleDateString('en-US', { ...options, weekday: 'short' })
  } else {
    return date.toLocaleDateString('en-US', { ...options, month: 'short', day: 'numeric' })
  }
}
</script>

<style scoped>
.mail-item {
  @apply p-4 border-b cursor-pointer hover:bg-gray-50 transition;
}

.mail-item.unread {
  @apply bg-blue-50 border-l-4 border-blue-500;
}

.mail-item.spam {
  @apply bg-red-50 border-l-4 border-red-400;
}
</style>
