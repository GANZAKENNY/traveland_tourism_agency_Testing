import { bookingApi } from '../api/bookingApi'
import { dashboardApi } from '../api/dashboardApi'
import Alert from '../components/common/Alert'
import Card from '../components/common/Card'
import PageHeader from '../components/common/PageHeader'
import StatCard from '../components/dashboard/StatCard'
import StatusChart from '../components/dashboard/StatusChart'
import { useAuth } from '../context/AuthContext'
import { useAsync } from '../hooks/useAsync'
import { formatRwf } from '../utils/format'

export default function DashboardPage() {
  const { user } = useAuth()
  const { data, loading, error, reload } = useAsync(
    () => Promise.all([dashboardApi.summary(), bookingApi.statsByStatus()]),
    [],
  )
  const [summary, stats] = data ?? [{}, {}]
  const v = (n) => (loading ? '…' : (n ?? 0))

  return (
    <>
      <PageHeader
        title={`Hello, ${user?.fullName?.split(' ')[0] ?? 'there'}`}
        subtitle="Here is today's overview of the agency."
        actions={
          <button className="btn btn-secondary" onClick={reload}>
            Refresh
          </button>
        }
      />
      <Alert type="error" message={error?.message} />
      <div className="stat-grid">
        <StatCard label="Tours today" value={v(summary.toursToday)} />
        <StatCard label="Total bookings" value={v(summary.totalBookings)} />
        <StatCard label="Awaiting payment" value={v(summary.booked)} hint="Status BOOKED" />
        <StatCard label="Tourists" value={v(summary.tourists)} />
        <StatCard label="Tour guides" value={v(summary.tourGuides)} />
        <StatCard label="Free vehicles" value={v(summary.freeVehicles)} />
        <StatCard label="Expense records" value={v(summary.tourExpenses)} />
        <StatCard label="Total expenses" value={loading ? '…' : formatRwf(summary.totalExpensesRwf)} />
      </div>
      <Card title="Bookings by status">
        <StatusChart counts={stats} />
      </Card>
    </>
  )
}
