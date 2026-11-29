import { Link } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'

export function NotFoundPage() {
  return <section className="card not-found">
    <p className="eyebrow">404 · Page not found</p>
    <h1>This page wandered off.</h1>
    <p className="page-intro">The link may be old, or the page may have moved.</p>
    <Link className="button button-danger" to="/dashboard"><ArrowLeft size={16} />Back to dashboard</Link>
  </section>
}
