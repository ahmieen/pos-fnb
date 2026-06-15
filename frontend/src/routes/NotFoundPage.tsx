import { Link } from 'react-router-dom'

export function NotFoundPage() {
  return (
    <section className="notfound">
      <h1>404 — Not found</h1>
      <p>That page doesn&rsquo;t exist.</p>
      <Link to="/">Back to home</Link>
    </section>
  )
}
