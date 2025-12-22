<template>
  <RouterView />
  
  <Alert v-if="ui.alertVisible" 
         :title="ui.alertTitle" 
         :message="ui.alertMessage" 
         :type="ui.alertType" 
         @close="ui.hideAlert" />
         
  <Loading v-if="ui.loadingVisible" 
           :message="ui.loadingMessage" />
</template>

<script setup lang="ts">
import { RouterView } from 'vue-router'
import { useUiStore } from './stores/ui'
import Alert from './components/Alert.vue' // Need to update Alert.vue to accept props/emit events cleaner or just bind
import Loading from './components/Loading.vue'

const ui = useUiStore()
</script>