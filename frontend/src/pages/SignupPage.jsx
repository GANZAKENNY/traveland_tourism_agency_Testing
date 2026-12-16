import { Link, useNavigate } from 'react-router-dom'
import { authApi } from '../api/authApi'
import AuthLayout from '../components/auth/AuthLayout'
import SignupForm from '../components/auth/SignupForm'

export default function SignupPage() {
  const navigate = useNavigate()

  const handleSignup = async (data) => {
    await authApi.register(data)
    navigate('/login', { replace: true, state: { notice: 'Account created successfully. You can now log in.' } })
  }

  return (
    <AuthLayout
      title="Create your account"
      subtitle="Sign up to start using the agency dashboard."
      footer={
        <>
          Already have an account? <Link to="/login">Log in</Link>
        </>
      }
    >
      <SignupForm onSubmit={handleSignup} />
    </AuthLayout>
  )
}
