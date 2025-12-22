<template>
  <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm transition-opacity">
    <div class="bg-gray-800 border border-gray-600 rounded-xl shadow-2xl p-6 max-w-sm w-full mx-4 transform transition-all scale-100">
      <h3 class="text-xl font-bold text-white mb-2" :class="type === 'error' ? 'text-red-400' : 'text-blue-400'">
        {{ title }}
      </h3>
      <p class="text-gray-300 mb-6">{{ message }}</p>
      <button @click="$emit('close')" class="w-full py-2 bg-gray-700 hover:bg-gray-600 rounded-lg text-white font-bold transition">
        OK
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title: string
  message: string
  type: string
}>()

defineEmits(['close'])
</script>