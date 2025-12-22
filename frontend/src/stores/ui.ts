import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUiStore = defineStore('ui', () => {
  const alertVisible = ref(false)
  const alertTitle = ref('')
  const alertMessage = ref('')
  const alertType = ref('info')
  const alertCallback = ref<(() => void) | null>(null)

  const loadingVisible = ref(false)
  const loadingMessage = ref('')

  function showAlert(message: string, title: string = 'Alert', type: string = 'info', callback?: () => void) {
    alertMessage.value = message
    alertTitle.value = title
    alertType.value = type
    alertCallback.value = callback || null
    alertVisible.value = true
  }

  function hideAlert() {
    alertVisible.value = false
    if (alertCallback.value) {
      alertCallback.value()
      alertCallback.value = null
    }
  }

  function showLoading(message: string = 'Loading...') {
    loadingMessage.value = message
    loadingVisible.value = true
  }

  function hideLoading() {
    loadingVisible.value = false
  }

  return {
    alertVisible,
    alertTitle,
    alertMessage,
    alertType,
    showAlert,
    hideAlert,
    loadingVisible,
    loadingMessage,
    showLoading,
    hideLoading
  }
})
