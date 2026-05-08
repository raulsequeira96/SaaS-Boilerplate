import api from '@/lib/api'
import type { CreatePreferenceResponse, SubscriptionPlan } from '@/types/payment.types'

export const paymentService = {
  createPreference: async (plan: SubscriptionPlan): Promise<string> => {
    const { data } = await api.post<CreatePreferenceResponse>('/payments/preference', { plan })
    return data.data
  },
}
