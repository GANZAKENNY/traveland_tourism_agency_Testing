import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <div className="not-found">
      <h1>Page not found</h1>
      <Link to="/dashboard">Back to the dashboard</Link>
    </div>
  )
}
