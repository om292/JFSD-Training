/** Previous / next buttons for a PageResponseDto: { page, totalPages, totalElements }. */
export default function Pagination({ page, totalPages, totalElements, onPage }) {
  if (totalElements === 0) return null;
  return (
    <div className="pagination">
      <button type="button" disabled={page === 0} onClick={() => onPage(page - 1)}>‹ Previous</button>
      <span>Page {page + 1} of {totalPages} · {totalElements} requests</span>
      <button type="button" disabled={page + 1 >= totalPages} onClick={() => onPage(page + 1)}>Next ›</button>
    </div>
  );
}
