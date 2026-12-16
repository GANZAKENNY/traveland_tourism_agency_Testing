import { Link, useLocation, useNavigate } from 'react-router-dom'
import AuthLayout from '../components/auth/AuthLayout'
import LoginForm from '../components/auth/LoginForm'
import Alert from '../components/common/Alert'
import { useAuth } from '../context/AuthContext'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const notice = location.state?.notice

  const handleLogin = async (credentials) => {
    await login(credentials)
    navigate(location.state?.from?.pathname ?? '/dashboard', { replace: true })
  }

  return (
    <AuthLayout
      title="Welcome back"
      subtitle="Log in to manage tours, guides and bookings."
      footer={
        <>
          Don&apos;t have an account? <Link to="/signup">Sign up</Link>
        </>
      }
    >
      <Alert type="success" message={notice} />
      <LoginForm onSubmit={handleLogin} />
    </AuthLayout>
  )
}
