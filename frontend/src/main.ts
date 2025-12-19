import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { createI18n } from 'vue-i18n'
import './style.css'
import App from './App.vue'
import router from './router'
import en from './i18n/en'
import de from './i18n/de'

const i18n = createI18n({
  legacy: false, // Use Composition API
  locale: navigator.language.split('-')[0], // 'en', 'de', etc.
  fallbackLocale: 'en',
  messages: {
    en,
    de
  }
})

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(i18n)
app.mount('#app')