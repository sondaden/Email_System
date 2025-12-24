<template>
  <div class="p-6">
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-bold text-gray-800">⚙️ Settings</h2>
    </div>
    
    <!-- External Email Accounts -->
    <div class="bg-white rounded-lg shadow overflow-hidden max-w-2xl">
      <div class="p-6 border-b">
        <h3 class="text-lg font-semibold text-gray-800 mb-2">📧 External Email Accounts</h3>
        <p class="text-gray-500 text-sm">Connect your Gmail, Yahoo, or Outlook account to send and receive external emails.</p>
      </div>
      
      <!-- Add Account Form -->
      <div class="p-6 border-b bg-gray-50">
        <h4 class="text-sm font-medium text-gray-700 mb-4">Add New Account</h4>
        
        <div v-if="error" class="bg-red-50 text-red-600 p-3 rounded-lg text-sm mb-4">
          {{ error }}
        </div>
        
        <div v-if="success" class="bg-green-50 text-green-600 p-3 rounded-lg text-sm mb-4">
          {{ success }}
        </div>
        
        <form @submit.prevent="addAccount" class="space-y-4">
          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">Provider</label>
              <select v-model="form.provider" class="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-primary-500">
                <option value="GMAIL">Gmail</option>
                <option value="YAHOO">Yahoo Mail</option>
                <option value="OUTLOOK">Outlook/Hotmail</option>
                <option value="CUSTOM">Custom SMTP/IMAP</option>
              </select>
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">External Email</label>
              <input 
                v-model="form.externalEmail"
                type="email"
                required
                class="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-primary-500"
                placeholder="your.email@gmail.com"
              />
            </div>
          </div>
          
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">
              App Password
              <span class="text-gray-400 font-normal">(Not your regular password)</span>
            </label>
            <input 
              v-model="form.password"
              type="password"
              required
              class="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-primary-500"
              placeholder="xxxx xxxx xxxx xxxx"
            />
            <p class="text-xs text-gray-500 mt-1">
              For Gmail: Go to Google Account → Security → 2-Step Verification → App Passwords
            </p>
          </div>
          
          <!-- Custom SMTP/IMAP fields -->
          <div v-if="form.provider === 'CUSTOM'" class="grid grid-cols-2 gap-4">
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">SMTP Host</label>
              <input v-model="form.smtpHost" type="text" class="w-full px-3 py-2 border rounded-lg" placeholder="smtp.example.com" />
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">SMTP Port</label>
              <input v-model.number="form.smtpPort" type="number" class="w-full px-3 py-2 border rounded-lg" placeholder="587" />
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">IMAP Host</label>
              <input v-model="form.imapHost" type="text" class="w-full px-3 py-2 border rounded-lg" placeholder="imap.example.com" />
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">IMAP Port</label>
              <input v-model.number="form.imapPort" type="number" class="w-full px-3 py-2 border rounded-lg" placeholder="993" />
            </div>
          </div>
          
          <button 
            type="submit"
            :disabled="loading"
            class="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 disabled:opacity-50"
          >
            {{ loading ? 'Adding...' : '➕ Add Account' }}
          </button>
        </form>
      </div>
      
      <!-- Connected Accounts -->
      <div class="p-6">
        <div class="flex items-center justify-between mb-4">
          <h4 class="text-sm font-medium text-gray-700">Connected Accounts</h4>
          <button 
            v-if="accounts.length > 0"
            @click="clearAllExternalMails"
            class="text-xs bg-red-50 text-red-600 px-2 py-1 rounded hover:bg-red-100 border border-red-100"
          >
            🗑️ Clear All External Mails
          </button>
        </div>
        
        <div v-if="accounts.length === 0" class="text-gray-500 text-sm">
          No external accounts connected yet.
        </div>
        
        <div v-else class="space-y-3">
          <div 
            v-for="account in accounts" 
            :key="account.id"
            class="flex items-center justify-between p-4 border rounded-lg"
          >
            <div class="flex items-center gap-3">
              <div class="w-10 h-10 rounded-full bg-blue-100 flex items-center justify-center">
                <span v-if="account.provider === 'GMAIL'">📧</span>
                <span v-else-if="account.provider === 'YAHOO'">📨</span>
                <span v-else-if="account.provider === 'OUTLOOK'">📩</span>
                <span v-else>✉️</span>
              </div>
              <div>
                <p class="font-medium text-gray-800">{{ account.externalEmail }}</p>
                <p class="text-xs text-gray-500">{{ account.provider }} • Last sync: {{ formatDate(account.lastSyncAt) }}</p>
              </div>
            </div>
            <div class="flex items-center gap-2">
              <span v-if="account.testStatus === 'success'" class="text-xs text-green-600">✅ Connect</span>
              <span v-if="account.testStatus === 'error'" class="text-xs text-red-600">❌ Failed</span>
              <button 
                @click="testConnection(account)"
                class="px-3 py-1 text-sm bg-gray-100 text-gray-700 rounded hover:bg-gray-200"
                :disabled="testingId === account.id"
              >
                {{ testingId === account.id ? 'Testing...' : '🔌 Test' }}
              </button>
              <button 
                @click="syncEmails(account)"
                class="px-3 py-1 text-sm bg-blue-100 text-blue-700 rounded hover:bg-blue-200"
                :disabled="syncingId === account.id"
              >
                {{ syncingId === account.id ? 'Syncing...' : '🔄 Sync' }}
              </button>
              <button 
                @click="deleteAccount(account.id)"
                class="px-3 py-1 text-sm bg-red-100 text-red-600 rounded hover:bg-red-200"
              >
                🗑️
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <!-- Send External Email -->
    <div class="bg-white rounded-lg shadow overflow-hidden max-w-2xl mt-6">
      <div class="p-6 border-b">
        <h3 class="text-lg font-semibold text-gray-800 mb-2">📤 Send External Email</h3>
        <p class="text-gray-500 text-sm">Send an email to any external address via your connected account.</p>
      </div>
      
      <div class="p-6">
        <form @submit.prevent="sendExternalEmail" class="space-y-4">
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">To</label>
            <input 
              v-model="sendForm.to"
              type="email"
              required
              class="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-primary-500"
              placeholder="recipient@example.com"
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">Subject</label>
            <input 
              v-model="sendForm.subject"
              type="text"
              required
              class="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-primary-500"
              placeholder="Email subject"
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">Message</label>
            <textarea 
              v-model="sendForm.body"
              required
              rows="5"
              class="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-primary-500"
              placeholder="Write your message..."
            ></textarea>
          </div>
          <button 
            type="submit"
            :disabled="sending || accounts.length === 0"
            class="px-4 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50"
          >
            {{ sending ? 'Sending...' : '📤 Send External Email' }}
          </button>
          <p v-if="accounts.length === 0" class="text-xs text-red-500">
            Please add an external account first.
          </p>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../api'

const accounts = ref([])
const loading = ref(false)
const error = ref('')
const success = ref('')
const testingId = ref(null)
const syncingId = ref(null)
const sending = ref(false)

const form = ref({
  provider: 'GMAIL',
  externalEmail: '',
  password: '',
  smtpHost: '',
  smtpPort: 587,
  imapHost: '',
  imapPort: 993
})

const sendForm = ref({
  to: '',
  subject: '',
  body: ''
})

onMounted(() => {
  fetchAccounts()
})

async function fetchAccounts() {
  try {
    const response = await api.get('/external-email/accounts')
    accounts.value = response.data.data || []
  } catch (e) {
    console.error('Failed to fetch accounts:', e)
  }
}

async function addAccount() {
  error.value = ''
  success.value = ''
  loading.value = true
  
  try {
    await api.post('/external-email/accounts', form.value)
    success.value = 'Account added successfully!'
    form.value = { provider: 'GMAIL', externalEmail: '', password: '', smtpHost: '', smtpPort: 587, imapHost: '', imapPort: 993 }
    fetchAccounts()
  } catch (e) {
    error.value = e.response?.data?.message || 'Failed to add account'
  } finally {
    loading.value = false
  }
}

async function testConnection(account) {
  error.value = ''
  success.value = ''
  testingId.value = account.id
  account.testStatus = null
  
  try {
    const response = await api.post(`/external-email/accounts/${account.id}/test`)
    const result = response.data.data
    if (result.success) {
      account.testStatus = 'success'
      success.value = 'Connection test successful!'
    } else {
      account.testStatus = 'error'
      error.value = 'Connection failed. Check your credentials.'
    }
  } catch (e) {
    account.testStatus = 'error'
    error.value = e.response?.data?.message || 'Connection test failed'
  } finally {
    testingId.value = null
  }
}

async function syncEmails(account) {
  syncingId.value = account.id
  error.value = ''
  success.value = ''
  try {
    const response = await api.post(`/external-email/accounts/${account.id}/sync`)
    const result = response.data.data
    success.value = `Imported ${result.importedCount} emails from ${account.externalEmail}!`
    fetchAccounts()
  } catch (e) {
    error.value = e.response?.data?.message || 'Sync failed'
  } finally {
    syncingId.value = null
  }
}

async function clearAllExternalMails() {
  if (confirm('Are you sure you want to delete ALL synced external emails from your local inbox? This will NOT delete them from Gmail/Yahoo.')) {
    const result = await mailStore.clearExternalMails()
    if (result.success) {
      alert('All external emails cleared from local inbox.')
    } else {
      alert('Failed to clear: ' + result.message)
    }
  }
}

async function deleteAccount(id) {
  if (!confirm('Are you sure you want to remove this account?')) return
  
  try {
    await api.delete(`/external-email/accounts/${id}`)
    fetchAccounts()
  } catch (e) {
    error.value = e.response?.data?.message || 'Failed to delete account'
  }
}

async function sendExternalEmail() {
  error.value = ''
  success.value = ''
  sending.value = true
  
  try {
    await api.post('/external-email/send', sendForm.value)
    success.value = 'Email sent successfully!'
    sendForm.value = { to: '', subject: '', body: '' }
  } catch (e) {
    error.value = e.response?.data?.message || 'Failed to send email'
  } finally {
    sending.value = false
  }
}

function formatDate(dateStr) {
  if (!dateStr) return 'Never'
  return new Date(dateStr).toLocaleString('en-US', {
    timeZone: 'Asia/Ho_Chi_Minh',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}
</script>
