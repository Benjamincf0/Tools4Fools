import { onMounted, ref } from 'vue'
import { getRental } from '../services/rentals'

// Loads one rental for the details, checkout and return pages.
export function useRental(rentalId) {
  const rental = ref(null)
  const loading = ref(true)
  const loadErrors = ref([])

  async function load() {
    loading.value = true
    loadErrors.value = []
    try {
      rental.value = await getRental(rentalId)
    } catch (error) {
      loadErrors.value = error.messages ?? [error.message]
    } finally {
      loading.value = false
    }
  }

  onMounted(load)

  return { rental, loading, loadErrors, load }
}
