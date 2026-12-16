import { useAuth } from '../../context/AuthContext'

export default function Topbar() {
  const { user, logout } = useAuth()
  return (
    <header className="topbar">
      <div />
      <div className="topbar-user">
        <div className="avatar" aria-hidden="true">
          {user?.fullName?.[0]?.toUpperCase() ?? '?'}
        </div>
        <div className="topbar-user-info">
          <strong>{user?.fullName}</strong>
          <small>{user?.email}</small>
        </div>
        <button className="btn btn-secondary btn-sm" onClick={logout}>
          Log out
        </button>
      </div>
    </header>
  )
}
