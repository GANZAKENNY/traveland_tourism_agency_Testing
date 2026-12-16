import { NavLink } from 'react-router-dom'

const LINKS = [
  { to: '/dashboard', label: 'Dashboard', icon: '▦' },
  { to: '/bookings', label: 'Tour Bookings', icon: '🗓' },
  { to: '/tourists', label: 'Tourists', icon: '👤' },
  { to: '/guides', label: 'Tour Guides', icon: '🧭' },
  { to: '/vehicles', label: 'Vehicles', icon: '🚐' },
  { to: '/languages', label: 'Languages', icon: '🗣' },
  { to: '/expenses', label: 'Tour Expenses', icon: '💳' },
]

export default function Sidebar() {
  return (
    <aside className="sidebar">
      <div className="brand">
        <span className="brand-mark">T</span>
        <div>
          <strong>Traveland</strong>
          <small>Tourism Agency</small>
        </div>
      </div>
      <nav>
        {LINKS.map((l) => (
          <NavLink key={l.to} to={l.to} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <span className="nav-icon" aria-hidden="true">
              {l.icon}
            </span>
            {l.label}
          </NavLink>
        ))}
      </nav>
    </aside>
  )
}
