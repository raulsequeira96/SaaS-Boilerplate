import Link from 'next/link'

export default function HomePage() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center bg-gray-50">
      <div className="text-center px-4">
        <h1 className="text-5xl font-bold tracking-tight text-gray-900">
          SaaS Boilerplate
        </h1>
        <p className="mt-4 text-lg text-gray-500">
          Tu plataforma SaaS lista para lanzar en minutos.
        </p>
        <div className="mt-10 flex items-center justify-center gap-4">
          <Link
            href="/login"
            className="rounded-lg bg-brand-600 px-6 py-3 text-sm font-semibold text-white shadow-sm hover:bg-brand-700 transition-colors"
          >
            Iniciar sesión
          </Link>
          <Link
            href="/register"
            className="rounded-lg border border-gray-300 bg-white px-6 py-3 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 transition-colors"
          >
            Registrarse
          </Link>
        </div>
      </div>
    </main>
  )
}
