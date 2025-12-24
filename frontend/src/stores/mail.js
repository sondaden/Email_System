import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '../api'

export const useMailStore = defineStore('mail', () => {
  const mails = ref([])
  const currentMail = ref(null)
  const loading = ref(false)
  const error = ref(null)
  const pagination = ref({
    page: 0,
    size: 20,
    totalElements: 0,
    totalPages: 0
  })
  const unreadCount = ref(0)

  async function fetchInbox(page = 0, size = 20) {
    loading.value = true
    error.value = null
    try {
      const response = await api.get('/mails/inbox', { params: { page, size } })
      const data = response.data.data
      mails.value = data.content
      pagination.value = {
        page: data.page,
        size: data.size,
        totalElements: data.totalElements,
        totalPages: data.totalPages
      }
    } catch (err) {
      error.value = err.response?.data?.message || 'Failed to fetch inbox'
    } finally {
      loading.value = false
    }
  }

  async function fetchSent(page = 0, size = 20) {
    loading.value = true
    error.value = null
    try {
      const response = await api.get('/mails/sent', { params: { page, size } })
      const data = response.data.data
      mails.value = data.content
      pagination.value = {
        page: data.page,
        size: data.size,
        totalElements: data.totalElements,
        totalPages: data.totalPages
      }
    } catch (err) {
      error.value = err.response?.data?.message || 'Failed to fetch sent mails'
    } finally {
      loading.value = false
    }
  }

  async function fetchSpam(page = 0, size = 20) {
    loading.value = true
    error.value = null
    try {
      const response = await api.get('/mails/spam', { params: { page, size } })
      const data = response.data.data
      mails.value = data.content
      pagination.value = {
        page: data.page,
        size: data.size,
        totalElements: data.totalElements,
        totalPages: data.totalPages
      }
    } catch (err) {
      error.value = err.response?.data?.message || 'Failed to fetch spam mails'
    } finally {
      loading.value = false
    }
  }

  async function fetchMailDetail(id) {
    loading.value = true
    error.value = null
    try {
      const response = await api.get(`/mails/${id}`)
      currentMail.value = response.data.data
      return currentMail.value
    } catch (err) {
      error.value = err.response?.data?.message || 'Failed to fetch mail'
      return null
    } finally {
      loading.value = false
    }
  }

  async function sendMail(to, subject, body, encrypt = false, replyToId = null) {
    loading.value = true
    error.value = null
    try {
      const payload = { to, subject, body, encrypt }
      if (replyToId) {
        payload.replyToId = replyToId
      }
      const response = await api.post('/mails/send', payload)
      return { success: true, data: response.data.data }
    } catch (err) {
      error.value = err.response?.data?.message || 'Failed to send mail'
      return { success: false, message: error.value }
    } finally {
      loading.value = false
    }
  }

  async function markAsRead(id) {
    try {
      await api.put(`/mails/${id}/read`)
      // Update local state
      const mail = mails.value.find(m => m.id === id)
      if (mail && !mail.isRead) {
        mail.isRead = true
        // Decrease unread count
        if (unreadCount.value > 0) {
          unreadCount.value--
        }
      }
      // Also update currentMail if viewing
      if (currentMail.value && currentMail.value.id === id) {
        currentMail.value.isRead = true
      }
      return { success: true }
    } catch (err) {
      console.error('Failed to mark as read:', err)
      return { success: false }
    }
  }

  async function markAsUnread(id) {
    try {
      await api.put(`/mails/${id}/unread`)
      // Update local state
      const mail = mails.value.find(m => m.id === id)
      if (mail && mail.isRead) {
        mail.isRead = false
        // Increase unread count
        unreadCount.value++
      }
      if (currentMail.value && currentMail.value.id === id) {
        currentMail.value.isRead = false
      }
      return { success: true }
    } catch (err) {
      console.error('Failed to mark as unread:', err)
      return { success: false }
    }
  }

  async function deleteMail(id) {
    try {
      // Check if mail was unread before deleting
      const mail = mails.value.find(m => m.id === id)
      const wasUnread = mail && !mail.isRead

      await api.delete(`/mails/${id}`)
      mails.value = mails.value.filter(m => m.id !== id)

      // Decrease unread count if the deleted mail was unread
      if (wasUnread && unreadCount.value > 0) {
        unreadCount.value--
      }

      return { success: true }
    } catch (err) {
      return { success: false, message: err.response?.data?.message || 'Failed to delete mail' }
    }
  }

  async function fetchUnreadCount() {
    try {
      const response = await api.get('/mails/unread-count')
      unreadCount.value = response.data.data.count
    } catch (err) {
      console.error('Failed to fetch unread count:', err)
    }
  }

  async function clearSpam() {
    loading.value = true
    try {
      await api.delete('/mails/spam/clear')
      mails.value = [] // Since we are on the spam page, just clear local list
      return { success: true }
    } catch (err) {
      return { success: false, message: err.response?.data?.message || 'Failed to clear spam' }
    } finally {
      loading.value = false
    }
  }

  async function clearExternalMails() {
    loading.value = true
    try {
      await api.delete('/mails/external/clear')
      // If we are currently showing a list that might contain external mails, we might need to refresh
      return { success: true }
    } catch (err) {
      return { success: false, message: err.response?.data?.message || 'Failed to clear external mails' }
    } finally {
      loading.value = false
    }
  }

  return {
    mails,
    currentMail,
    loading,
    error,
    pagination,
    unreadCount,
    fetchInbox,
    fetchSent,
    fetchSpam,
    fetchMailDetail,
    sendMail,
    markAsRead,
    markAsUnread,
    deleteMail,
    fetchUnreadCount,
    clearSpam,
    clearExternalMails
  }
})
