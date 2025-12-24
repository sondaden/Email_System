<template>
  <div class="p-6">
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-bold text-gray-800">📤 Sent</h2>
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
      <p class="text-gray-500 text-lg">No sent emails</p>
      <router-link to="/compose" class="text-primary-600 hover:underline mt-2 inline-block">
        Compose a new email
      </router-link>
    </div>
    
    <!-- Mail List -->
    <div v-else class="bg-white rounded-lg shadow overflow-hidden">
      <div 
        v-for="mail in mails" 
        :key="mail.id"
        @click="openMail(mail.id)"
        class="p-4 border-b cursor-pointer hover:bg-gray-50 transition group"
      >
        <div class="flex items-center gap-4">
          <div class="w-10 h-10 rounded-full bg-green-100 flex items-center justify-center text-green-600 font-medium">
            {{ getInitials(mail.receiver.fullName) }}
          </div>
          
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2">
              <span class="font-medium text-gray-800">
                To: {{ mail.receiver.fullName }}
              </span>
              <span v-if="mail.isEncrypted" class="text-xs" title="Encrypted">🔒</span>
            </div>
            <p class="text-sm text-gray-800">{{ mail.subject }}</p>
            <p class="text-sm text-gray-500 truncate">{{ mail.preview }}</p>
          </div>
          
          <div class="flex items-center gap-2">
            <!-- Delete button (show on hover) -->
            <button 
              @click.stop="showDeleteConfirm(mail.id)"
              class="hidden group-hover:block p-2 rounded hover:bg-red-100 text-red-500 transition"
              title="Delete"
            >
              🗑️
            </button>
            
            <!-- Date (hide on hover) -->
            <div class="group-hover:hidden text-right">
              <p class="text-xs text-gray-400">{{ formatDate(mail.createdAt) }}</p>
            </div>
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
  mailStore.fetchSent()
})

function refresh() {
  mailStore.fetchSent()
}

function openMail(id) {
  router.push(`/mail/${id}`)
}

function showDeleteConfirm(id) {
  mailToDelete.value = id
  showModal.value = true
}

async function confirmDelete() {
  if (mailToDelete.value) {
    await mailStore.deleteMail(mailToDelete.value)
    mailStore.fetchSent() // Refresh the list after delete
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
    day: 'numeric', 
    hour: '2-digit', 
    minute: '2-digit' 
  })
}
</script>
