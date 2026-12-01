import { onMounted, ref } from 'vue'
import { getTool, getToolNotes } from '../services/tools'

// Loads a tool and its notes (newest first) for the verify and history pages.
export function useToolWithNotes(toolId) {
  const tool = ref(null)
  const notes = ref([])
  const loading = ref(true)
  const loadErrors = ref([])

  async function load() {
    loading.value = true
    loadErrors.value = []
    try {
      const [loadedTool, loadedNotes] = await Promise.all([getTool(toolId), getToolNotes(toolId)])
      tool.value = loadedTool
      notes.value = loadedNotes
    } catch (error) {
      loadErrors.value = error.messages ?? [error.message]
    } finally {
      loading.value = false
    }
  }

  onMounted(load)

  return { tool, notes, loading, loadErrors, load }
}
