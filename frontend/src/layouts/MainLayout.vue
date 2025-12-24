<template>
  <div class="flex h-screen bg-gray-100">
    <!-- Sidebar -->
    <aside class="w-64 bg-white shadow-md flex flex-col h-full">
      <!-- Header -->
      <div class="p-4 border-b flex-shrink-0">
        <h1 class="text-xl font-bold text-primary-600">📧 Email System</h1>
      </div>
      
      <!-- Compose Button -->
      <div class="p-4 flex-shrink-0">
        <router-link 
          to="/compose"
          class="w-full flex items-center justify-center gap-2 bg-primary-600 text-white px-4 py-3 rounded-lg hover:bg-primary-700 transition"
        >
          <span>✏️</span>
          <span>Compose</span>
        </router-link>
      </div>
      
      <!-- Navigation - flex-grow để chiếm không gian còn lại -->
      <nav class="flex-grow overflow-y-auto">
        <router-link 
          to="/inbox" 
          class="nav-link"
          :class="{ 'active': $route.path === '/inbox' }"
        >
          <span>📥</span>
          <span>Inbox</span>
          <span v-if="unreadCount > 0" class="ml-auto bg-red-500 text-white text-xs px-2 py-1 rounded-full">
            {{ unreadCount }}
          </span>
        </router-link>
        
        <router-link 
          to="/sent" 
          class="nav-link"
          :class="{ 'active': $route.path === '/sent' }"
        >
          <span>📤</span>
          <span>Sent</span>
        </router-link>
        
        <router-link 
          to="/spam" 
          class="nav-link"
          :class="{ 'active': $route.path === '/spam' }"
        >
          <span>⚠️</span>
          <span>Spam</span>
        </router-link>

        <router-link 
          to="/settings" 
          class="nav-link"
          :class="{ 'active': $route.path === '/settings' }"
        >
          <span>⚙️</span>
          <span>Settings</span>
        </router-link>
      </nav>
      
      <!-- User Info - cố định ở dưới cùng -->
      <div class="p-4 border-t bg-gray-50 flex-shrink-0">
        <div class="flex items-center justify-between">
          <div class="flex items-center gap-2">
            <div class="w-8 h-8 bg-primary-500 rounded-full flex items-center justify-center text-white text-sm">
              {{ userInitials }}
            </div>
            <div class="text-sm">
              <p class="font-medium">{{ user?.fullName }}</p>
              <p class="text-gray-500 text-xs">{{ user?.email }}</p>
            </div>
          </div>
          <button 
            @click="handleLogout"
            class="text-gray-500 hover:text-red-500"
            title="Logout"
          >
            🚪
          </button>
        </div>
      </div>
    </aside>
    
    <!-- Main Content -->
    <main class="flex-1 overflow-auto">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useMailStore } from '../stores/mail'

const router = useRouter()
const authStore = useAuthStore()
const mailStore = useMailStore()

const user = computed(() => authStore.user)
const unreadCount = computed(() => mailStore.unreadCount)

const userInitials = computed(() => {
  if (!user.value?.fullName) return '?'
  return user.value.fullName
    .split(' ')
    .map(n => n[0])
    .join('')
    .toUpperCase()
    .slice(0, 2)
})

onMounted(() => {
  mailStore.fetchUnreadCount()
})

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.nav-link {
  @apply flex items-center gap-3 px-4 py-3 text-gray-700 hover:bg-gray-100 transition;
}

.nav-link.active {
  @apply bg-primary-50 text-primary-600 border-r-4 border-primary-600;
}
</style>
