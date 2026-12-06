/** Mensaje para listas vacías, con acción opcional. */
export default function EmptyState({ icon = '🎟️', title, children, action }) {
  return (
    <div className="state">
      <div className="state-icon" aria-hidden="true">{icon}</div>
      <h2>{title}</h2>
      {children && <p>{children}</p>}
      {action}
    </div>
  )
}
