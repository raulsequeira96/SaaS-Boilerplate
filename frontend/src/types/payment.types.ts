export type SubscriptionPlan = 'FREE' | 'BASIC' | 'PRO'

export interface PlanInfo {
  id: SubscriptionPlan
  title: string
  price: number
  priceLabel: string
  features: string[]
  highlighted: boolean
}

export interface CreatePreferenceResponse {
  success: boolean
  message: string
  data: string
}
