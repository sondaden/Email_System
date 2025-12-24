<template>
  <div class="min-h-screen flex items-center justify-center bg-gradient-to-br from-primary-500 to-primary-700">
    <div class="bg-white p-8 rounded-xl shadow-2xl w-full max-w-md">
      <div class="text-center mb-8">
        <h1 class="text-3xl font-bold text-gray-800">📧 Email System</h1>
        <p class="text-gray-500 mt-2">Sign in to your account</p>
      </div>
      
      <form @submit.prevent="handleLogin" class="space-y-6">
        <div v-if="error" class="bg-red-50 text-red-600 p-3 rounded-lg text-sm">
          {{ error }}
        </div>
        
        <div>
          <label class="block text-sm font-medium text-gray-700 mb-1">Email</label>
          <input 
            v-model="email"
            type="email"
            required
            class="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            placeholder="Enter your email"
          />
        </div>
        
        <div>
          <label class="block text-sm font-medium text-gray-700 mb-1">Password</label>
          <input 
            v-model="password"
            type="password"
            required
            class="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            placeholder="Enter your password"
          />
        </div>
        
        <button 
          type="submit"
          :disabled="loading"
          class="w-full bg-primary-600 text-white py-3 rounded-lg hover:bg-primary-700 transition disabled:opacity-50"
        >
          {{ loading ? 'Signing in...' : 'Sign In' }}
        </button>
      </form>
      
      <!-- Divider -->
      <div class="flex items-center my-6">
        <div class="flex-1 border-t border-gray-300"></div>
        <span class="px-4 text-gray-500 text-sm">or</span>
        <div class="flex-1 border-t border-gray-300"></div>
      </div>
      
      <!-- Google Sign-In Button -->
      <div id="google-signin-btn" class="flex justify-center"></div>
      
      <div v-if="googleLoading" class="text-center text-gray-500 text-sm mt-2">
        Signing in with Google...
      </div>
      
      <div class="mt-6 text-center">
        <p class="text-gray-600">
          Don't have an account? 
          <router-link to="/register" class="text-primary-600 hover:underline">
            Sign up
          </router-link>
        </p>
      </div>
      
      <div class="mt-6 p-4 bg-gray-50 rounded-lg">
        <p class="text-xs text-gray-500 text-center mb-2">Demo accounts:</p>
        <p class="text-xs text-gray-600 text-center">john@example.com / password123</p>
        <p class="text-xs text-gray-600 text-center">jane@example.com / password123</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const email = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)
const googleLoading = ref(false)

// Google Client ID - Replace with your actual Client ID
const GOOGLE_CLIENT_ID = '998453636004-ovgrba1u8o7f0ldbhm3nkkaipdvge8ie.apps.googleusercontent.com'

onMounted(() => {
  // Load Google Identity Services script
  const script = document.createElement('script')
  script.src = 'https://accounts.google.com/gsi/client'
  script.async = true
  script.defer = true
  script.onload = initializeGoogle
  document.head.appendChild(script)
})

function initializeGoogle() {
  if (window.google) {
    window.google.accounts.id.initialize({
      client_id: GOOGLE_CLIENT_ID,
      callback: handleGoogleCallback,
      auto_select: false,
      cancel_on_tap_outside: true
    })
    
    window.google.accounts.id.renderButton(
      document.getElementById('google-signin-btn'),
      { 
        theme: 'outline', 
        size: 'large',
        width: '100%',
        text: 'signin_with',
        shape: 'rectangular'
      }
    )
  }
}

async function handleGoogleCallback(response) {
  error.value = ''
  googleLoading.value = true
  
  const result = await authStore.googleLogin(response.credential)
  
  googleLoading.value = false
  
  if (result.success) {
    router.push('/inbox')
  } else {
    error.value = result.message
  }
}

async function handleLogin() {
  error.value = ''
  loading.value = true
  
  const result = await authStore.login(email.value, password.value)
  
  loading.value = false
  
  if (result.success) {
    router.push('/inbox')
  } else {
    error.value = result.message
  }
}
</script>
