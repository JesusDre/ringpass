import { dateParts } from '../utils/format.js'

/** Fecha estilo calendario (día grande y mes) para las tarjetas de evento. */
export default function EventDate({ value }) {
  const { day, month } = dateParts(value)
  return (
    <div className="event-date" aria-hidden="true">
      <span className="event-date-day">{day}</span>
      <span className="event-date-month">{month}</span>
    </div>
  )
}
