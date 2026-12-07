import ScheduleEditor from '../../components/ScheduleEditor'

export default function MySchedule() {
  return (
    <div className="p-4 md:p-6 max-w-3xl mx-auto">
      <h1 className="text-2xl font-semibold text-foreground mb-2" style={{ fontFamily: 'var(--font-display)' }}>
        Meu expediente
      </h1>
      <ScheduleEditor url="/me/schedule" />
    </div>
  )
}
