<template>
  <div class="p-6">
    <div class="flex items-center gap-4 mb-6">
      <button @click="goBack" class="text-gray-500 hover:text-gray-700">
        ← Back
      </button>
      <h2 class="text-2xl font-bold text-gray-800">✏️ Compose Email</h2>
    </div>
    
    <div class="bg-white rounded-lg shadow p-6 max-w-3xl">
      <form @submit.prevent="handleSend" class="space-y-4">
        <div v-if="error" class="bg-red-50 text-red-600 p-3 rounded-lg text-sm">
          {{ error }}
        </div>
        
        <div v-if="success" class="bg-green-50 text-green-600 p-3 rounded-lg text-sm">
          ✅ Email sent successfully!
        </div>
        
        <!-- To -->
        <div>
          <label class="block text-sm font-medium text-gray-700 mb-1">To</label>
          <input 
            v-model="to"
            type="email"
            required
            class="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            placeholder="recipient@example.com"
          />
        </div>
        
        <!-- Subject -->
        <div>
          <label class="block text-sm font-medium text-gray-700 mb-1">Subject</label>
          <input 
            v-model="subject"
            type="text"
            required
            class="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            placeholder="Enter subject"
          />
        </div>
        
        <!-- Body -->
        <div>
          <label class="block text-sm font-medium text-gray-700 mb-1">Message</label>
          <textarea 
            v-model="body"
            required
            rows="10"
            class="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent resize-none"
            placeholder="Write your message..."
          ></textarea>
        </div>
        
        <!-- Options -->
        <div class="flex items-center gap-4">
          <label class="flex items-center gap-2 cursor-pointer">
            <input 
              v-model="encrypt"
              type="checkbox"
              class="w-4 h-4 text-primary-600 rounded focus:ring-primary-500"
            />
            <span class="text-sm text-gray-700">🔒 Encrypt message</span>
          </label>
        </div>
        
        <!-- Actions -->
        <div class="flex items-center gap-4 pt-4 border-t">
          <button 
            type="submit"
            :disabled="loading"
            class="bg-primary-600 text-white px-6 py-2 rounded-lg hover:bg-primary-700 transition disabled:opacity-50"
          >
            {{ loading ? 'Sending...' : '📤 Send' }}
          </button>
          <button 
            type="button"
            @click="clearForm"
            class="text-gray-500 hover:text-gray-700"
          >
            Clear
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useMailStore } from '../stores/mail'

const router = useRouter()
const route = useRoute()
const mailStore = useMailStore()

const to = ref('')
const subject = ref('')
const body = ref('')
const replyToId = ref(null)

// Load query params for reply
onMounted(() => {
  if (route.query.to) {
    to.value = route.query.to
  }
  if (route.query.subject) {
    subject.value = route.query.subject
  }
  if (route.query.replyToId) {
    replyToId.value = parseInt(route.query.replyToId)
  }
})
const encrypt = ref(false)
const loading = ref(false)
const error = ref('')
const success = ref(false)

function goBack() {
  router.back()
}

async function handleSend() {
  error.value = ''
  success.value = false
  loading.value = true
  
  const result = await mailStore.sendMail(to.value, subject.value, body.value, encrypt.value, replyToId.value)
  
  loading.value = false
  
  if (result.success) {
    success.value = true
    setTimeout(() => {
      router.push('/sent')
    }, 1500)
  } else {
    error.value = result.message
  }
}

function clearForm() {
  to.value = ''
  subject.value = ''
  body.value = ''
  encrypt.value = false
  error.value = ''
  success.value = false
  replyToId.value = null
}
</script>
