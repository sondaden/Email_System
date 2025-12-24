<template>
  <div class="p-6">
    <!-- Header -->
    <div class="flex items-center gap-4 mb-6">
      <button @click="goBack" class="text-gray-500 hover:text-gray-700">
        ← Back
      </button>
      <h2 class="text-xl font-bold text-gray-800">Email Detail</h2>
    </div>
    
    <!-- Loading State -->
    <div v-if="loading" class="flex justify-center py-12">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-primary-600"></div>
    </div>
    
    <!-- Error State -->
    <div v-else-if="error" class="bg-red-50 text-red-600 p-4 rounded-lg">
      {{ error }}
    </div>
    
    <!-- Mail Content -->
    <div v-else-if="mail" class="bg-white rounded-lg shadow overflow-hidden max-w-4xl">
      <!-- Header -->
      <div class="p-6 border-b">
        <!-- Subject -->
        <div class="flex items-center gap-2 mb-4">
          <h1 class="text-2xl font-bold text-gray-800">{{ mail.subject }}</h1>
          <span v-if="mail.isSpam" class="text-xs bg-red-100 text-red-600 px-2 py-1 rounded">
            ⚠️ SPAM ({{ (mail.spamScore * 100).toFixed(0) }}%)
          </span>
          <span v-if="mail.isEncrypted" class="text-xs bg-blue-100 text-blue-600 px-2 py-1 rounded">
            🔒 Encrypted
          </span>
        </div>
        
        <!-- From/To Info -->
        <div class="flex items-start gap-4">
          <div class="w-12 h-12 rounded-full bg-primary-100 flex items-center justify-center text-primary-600 font-bold text-lg">
            {{ getInitials(mail.externalSenderName || mail.sender.fullName) }}
          </div>
          <div class="flex-1">
            <div class="flex items-center gap-2">
              <span class="font-medium text-gray-800">
                {{ mail.externalSenderName || mail.sender.fullName }}
              </span>
              <span class="text-gray-500">&lt;{{ mail.sender.email }}&gt;</span>
              <span v-if="mail.externalAccountEmail" class="text-xs bg-blue-50 text-blue-600 px-2 py-0.5 rounded-full border border-blue-100">
                Synced from: {{ mail.externalAccountEmail }}
              </span>
            </div>
            <div class="text-sm text-gray-500">
              To: {{ mail.receiver.fullName }} &lt;{{ mail.receiver.email }}&gt;
            </div>
            <div class="text-xs text-gray-400 mt-1">
              {{ formatDate(mail.createdAt) }}
            </div>
          </div>
          
          <!-- Actions -->
          <div class="flex items-center gap-2">
            <button 
              @click="replyTo"
              class="px-3 py-1 text-sm bg-primary-100 text-primary-600 rounded hover:bg-primary-200"
            >
              ↩️ Reply
            </button>
            <button 
              @click="showDeleteConfirm"
              class="px-3 py-1 text-sm bg-red-100 text-red-600 rounded hover:bg-red-200"
            >
              🗑️ Delete
            </button>
          </div>
        </div>
      </div>
      
      <!-- Body -->
      <div class="p-6">
        <div v-if="mail.bodyHtml" class="email-html-content" v-html="mail.bodyHtml"></div>
        <div v-else class="prose max-w-none whitespace-pre-wrap text-gray-700">
          {{ mail.body }}
        </div>
      </div>
      
      <!-- Security Info -->
      <div class="p-4 bg-gray-50 border-t">
        <h3 class="text-sm font-medium text-gray-700 mb-2">🔐 Security Information</h3>
        <div class="grid grid-cols-2 gap-4 text-sm">
          <div>
            <span class="text-gray-500">Digital Signature:</span>
            <span :class="mail.signatureValid ? 'text-green-600' : 'text-red-600'" class="ml-2">
              {{ mail.signatureValid ? '✅ Valid' : '❌ Invalid' }}
            </span>
          </div>
          <div>
            <span class="text-gray-500">Encryption:</span>
            <span class="ml-2">
              {{ mail.isEncrypted ? '🔒 Encrypted' : '📄 Plain text' }}
            </span>
          </div>
          <div>
            <span class="text-gray-500">Spam Score:</span>
            <span class="ml-2" :class="mail.spamScore > 0.5 ? 'text-red-600' : 'text-green-600'">
              {{ (mail.spamScore * 100).toFixed(1) }}%
            </span>
          </div>
          <div>
            <span class="text-gray-500">Status:</span>
            <span class="ml-2">
              {{ mail.isRead ? '📖 Read' : '📬 Unread' }}
            </span>
          </div>
          <div>
            <span class="text-gray-500">Sentiment:</span>
            <span class="ml-2" :class="getSentimentClass(mail.sentiment)">
              {{ mail.sentimentEmoji || '😐' }} {{ mail.sentiment || 'NEUTRAL' }}
            </span>
          </div>
          <div v-if="mail.sentimentScore !== undefined">
            <span class="text-gray-500">Sentiment Score:</span>
            <span class="ml-2" :class="getSentimentClass(mail.sentiment)">
              {{ (mail.sentimentScore * 100).toFixed(0) }}%
            </span>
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
import { useRouter, useRoute } from 'vue-router'
import { useMailStore } from '../stores/mail'
import { useAuthStore } from '../stores/auth'
import ConfirmModal from '../components/ConfirmModal.vue'

const router = useRouter()
const route = useRoute()
const mailStore = useMailStore()
const authStore = useAuthStore()

const mail = computed(() => mailStore.currentMail)
const loading = computed(() => mailStore.loading)
const error = computed(() => mailStore.error)

const showModal = ref(false)

onMounted(async () => {
  const mailId = route.params.id
  await mailStore.fetchMailDetail(mailId)
  // Mark as read after fetching
  if (mail.value && !mail.value.isRead) {
    await mailStore.markAsRead(mailId)
  }
})

function goBack() {
  router.back()
}

function replyTo() {
  if (!mail.value) return
  
  // Navigate to compose with pre-filled data
  router.push({
    path: '/compose',
    query: {
      to: mail.value.sender.email,
      subject: mail.value.subject.startsWith('Re:') ? mail.value.subject : `Re: ${mail.value.subject}`
    }
  })
}

function showDeleteConfirm() {
  showModal.value = true
}

async function confirmDelete() {
  if (!mail.value) return
  
  const result = await mailStore.deleteMail(mail.value.id)
  showModal.value = false
  if (result.success) {
    router.push('/inbox')
  }
}

function cancelDelete() {
  showModal.value = false
}

function getInitials(name) {
  if (!name) return '?'
  return name.split(' ').map(n => n[0]).join('').toUpperCase().slice(0, 2)
}

function formatDate(dateString) {
  const date = new Date(dateString)
  // Format in Vietnam timezone (GMT+7) but display in English
  const options = {
    weekday: 'long',
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true,
    timeZone: 'Asia/Ho_Chi_Minh'
  }
  return date.toLocaleString('en-US', options)
}

function getSentimentClass(sentiment) {
  switch (sentiment) {
    case 'POSITIVE':
      return 'text-green-600'
    case 'NEGATIVE':
      return 'text-red-600'
    default:
      return 'text-gray-600'
  }
}
</script>

<style scoped>
.email-html-content {
  @apply overflow-x-auto max-w-full;
  line-height: 1.5;
}

.email-html-content :deep(img) {
  max-width: 100%;
  height: auto;
}

.email-html-content :deep(a) {
  @apply text-primary-600 underline;
}
</style>

