import { Link } from 'react-router'

export function NotFoundPage() {
  return <main className="not-found"><span className="eyebrow">404 · Page not found</span><h1>That page has moved.</h1>
    <p>We could not find the page you were looking for.</p><Link className="button button--primary" to="/">Return to home</Link></main>
}
