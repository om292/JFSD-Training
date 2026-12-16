/** Coloured label for a request status, e.g. <StatusBadge status="PENDING" />. */
export default function StatusBadge({ status }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{status}</span>;
}
