import { createI18n } from 'vue-i18n'
import en from './en'
import de from './de'

const i18n = createI18n({
  legacy: false, // Use Composition API
  locale: navigator.language.split('-')[0], // 'en', 'de', etc.
  fallbackLocale: 'en',
  messages: {
    en,
    de
  }
})

export default i18n
