/**
 * Counts as labelled horizontal bars. One colour, each bar named and numbered in text, so the
 * numbers never depend on colour alone; screen readers get a plain list.
 */
export default function BarList({
  title,
  items,
  format = (label) => label,
  empty = "No data yet.",
}) {
  const max = Math.max(1, ...items.map((i) => i.count));
  const total = items.reduce((sum, i) => sum + i.count, 0);
  return (
    <section className="panel bar-list">
      <h2>{title}</h2>
      {total === 0 ? (
        <p className="subcopy">{empty}</p>
      ) : (
        <ul>
          {items.map((item) => (
            <li key={item.label}>
              <span className="bar-label">{format(item.label)}</span>
              <span className="bar-track" aria-hidden="true">
                <span style={{ width: `${(item.count / max) * 100}%` }} />
              </span>
              <span className="bar-value">
                {item.count.toLocaleString("en-IN")}
                <small> · {Math.round((item.count / total) * 100)}%</small>
              </span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
