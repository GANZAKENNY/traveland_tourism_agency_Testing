import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'

// Login and sign up pages redirect to the app when already signed in.
export default function PublicOnlyRoute() {
  const { isAuthenticated } = useAuth()
  const location = useLocation()
  if (isAuthenticated) return <Navigate to={location.state?.from?.pathname ?? '/dashboard'} replace />
  return <Outlet />
}
