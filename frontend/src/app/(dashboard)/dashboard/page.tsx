'use client'

import { useState, useEffect } from 'react'
import { paymentService } from '@/services/payment.service'
import type { PlanInfo, SubscriptionPlan } from '@/types/payment.types'

const PLANS: PlanInfo[] = [
  {
    id: 'FREE',
    title: 'Gratuito',
    price: 0,
    priceLabel: 'Gratis',
    features: [
      '1 proyecto',
      'Hasta 2 usuarios',
      'Soporte por email',
      '1 GB de almacenamiento',
    ],
    highlighted: false,
  },
  {
    id: 'BASIC',
    title: 'Básico',
    price: 9999,
    priceLabel: '$9.999 ARS/mes',
    features: [
      '5 proyectos',
      'Hasta 10 usuarios',
      'Soporte prioritario',
      '10 GB de almacenamiento',
    ],
    highlighted: false,
  },
  {
    id: 'PRO',
    title: 'Pro',
    price: 24999,
    priceLabel: '$24.999 ARS/mes',
    features: [
      'Proyectos ilimitados',
      'Usuarios ilimitados',
      'Soporte 24/7',
      '100 GB de almacenamiento',
    ],
    highlighted: true,
  },
]

type PaymentStatus = 'success' | 'failure' | 'pending' | null

export default function DashboardPage() {
  const [paymentStatus, setPaymentStatus] = useState<PaymentStatus>(null)
  const [loadingPlan, setLoadingPlan] = useState<SubscriptionPlan | null>(null)

  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const payment = params.get('payment') as PaymentStatus
    if (payment) setPaymentStatus(payment)
  }, [])

  const handleSubscribe = async (plan: SubscriptionPlan) => {
    if (plan === 'FREE') return
    try {
      setLoadingPlan(plan)
      const checkoutUrl = await paymentService.createPreference(plan)
      window.location.href = checkoutUrl
    } catch {
      alert('Error al generar el link de pago. Intentá de nuevo.')
    } finally {
      setLoadingPlan(null)
    }
  }

  return (
    <div className="p-8">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-gray-900">Planes y suscripciones</h1>
        <p className="mt-2 text-gray-500">
          Elegí el plan que mejor se adapte a tu proyecto.
        </p>
      </div>

      {paymentStatus === 'success' && (
        <div className="mb-6 rounded-lg bg-green-50 px-4 py-3 text-sm text-green-700 ring-1 ring-green-200">
          ¡Pago realizado con éxito! Tu suscripción fue activada.
        </div>
      )}
      {paymentStatus === 'failure' && (
        <div className="mb-6 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700 ring-1 ring-red-200">
          El pago no pudo procesarse. Podés intentarlo de nuevo.
        </div>
      )}
      {paymentStatus === 'pending' && (
        <div className="mb-6 rounded-lg bg-yellow-50 px-4 py-3 text-sm text-yellow-700 ring-1 ring-yellow-200">
          Tu pago está pendiente de acreditación. Te notificaremos cuando se confirme.
        </div>
      )}

      <div className="grid grid-cols-1 gap-6 md:grid-cols-3">
        {PLANS.map((plan) => (
          <div
            key={plan.id}
            className={`relative rounded-2xl bg-white p-6 shadow-sm ring-1 ${
              plan.highlighted ? 'ring-brand-600' : 'ring-gray-900/5'
            }`}
          >
            {plan.highlighted && (
              <div className="absolute -top-3 left-1/2 -translate-x-1/2">
                <span className="rounded-full bg-brand-600 px-3 py-1 text-xs font-semibold text-white">
                  Más popular
                </span>
              </div>
            )}

            <div className="mb-4">
              <h2 className="text-lg font-semibold text-gray-900">{plan.title}</h2>
              <p className="mt-1 text-2xl font-bold text-gray-900">{plan.priceLabel}</p>
            </div>

            <ul className="mb-6 space-y-2">
              {plan.features.map((feature) => (
                <li key={feature} className="flex items-center gap-2 text-sm text-gray-600">
                  <svg
                    className="h-4 w-4 flex-shrink-0 text-brand-600"
                    fill="none"
                    viewBox="0 0 24 24"
                    stroke="currentColor"
                    strokeWidth={2}
                  >
                    <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
                  </svg>
                  {feature}
                </li>
              ))}
            </ul>

            <button
              onClick={() => handleSubscribe(plan.id)}
              disabled={plan.id === 'FREE' || loadingPlan === plan.id}
              className={`w-full rounded-lg px-4 py-2.5 text-sm font-semibold transition-colors disabled:cursor-not-allowed ${
                plan.id === 'FREE'
                  ? 'bg-gray-100 text-gray-400 cursor-default'
                  : plan.highlighted
                  ? 'bg-brand-600 text-white hover:bg-brand-700 disabled:opacity-60'
                  : 'bg-gray-900 text-white hover:bg-gray-700 disabled:opacity-60'
              }`}
            >
              {loadingPlan === plan.id
                ? 'Redirigiendo...'
                : plan.id === 'FREE'
                ? 'Plan actual'
                : 'Suscribirse'}
            </button>
          </div>
        ))}
      </div>
    </div>
  )
}
