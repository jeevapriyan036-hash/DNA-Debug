import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { History, Loader2, Search, Trash2 } from 'lucide-react';
import { api } from '../api/client';

export default function HistoryPage() {
  const [items, setItems] = useState([]);
  const [category, setCategory] = useState('ALL');
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadHistory = (cat) => {
    setLoading(true);
    api
      .getSubmissions(cat)
      .then(setItems)
      .catch((err) => setError(err.message || 'Failed to load mistake history'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadHistory(category);
  }, [category]);

  const categories = useMemo(() => {
    const unique = new Set(items.map((i) => i.primaryCategory));
    return ['ALL', ...Array.from(unique)];
  }, [items]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return items;
    return items.filter(
      (i) => i.title.toLowerCase().includes(q) || i.primaryCategory.toLowerCase().includes(q)
    );
  }, [items, query]);

  const handleDelete = async (id) => {
    try {
      await api.deleteSubmission(id);
      setItems((prev) => prev.filter((item) => item.id !== id));
    } catch (err) {
      setError(err.message || 'Could not delete submission.');
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Mistake History</h1>
          <p className="page-subtitle">Review past Java submissions, recurring error categories, and health scores.</p>
        </div>
        <Link to="/workspace" className="btn btn-primary">New Analysis</Link>
      </div>

      {error && <div className="alert-error" style={{ marginBottom: 16 }}>{error}</div>}

      <div className="card" style={{ marginBottom: 18, display: 'flex', gap: 12, flexWrap: 'wrap', alignItems: 'center' }}>
        <div style={{ position: 'relative', flex: '1 1 240px' }}>
          <Search size={16} style={{ position: 'absolute', left: 12, top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }} />
          <input
            className="input"
            style={{ paddingLeft: 36 }}
            placeholder="Search by program title or category..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
        </div>
        <select className="select" style={{ width: 220 }} value={category} onChange={(e) => setCategory(e.target.value)}>
          {categories.map((c) => (
            <option key={c} value={c}>{c === 'ALL' ? 'All Categories' : c}</option>
          ))}
        </select>
      </div>

      <div className="card">
        {loading ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: 18 }}>
            <Loader2 size={18} className="spin" /> Loading mistake history...
          </div>
        ) : filtered.length === 0 ? (
          <div style={{ textAlign: 'center', padding: '40px 16px', color: 'var(--text-secondary)' }}>
            <History size={30} style={{ marginBottom: 10, opacity: 0.7 }} />
            <p>No matching submissions found.</p>
          </div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Program Title</th>
                  <th>Status</th>
                  <th>Error Category</th>
                  <th>Issues</th>
                  <th>Health Score</th>
                  <th>Analyzed On</th>
                  <th style={{ textAlign: 'right' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((item) => (
                  <tr key={item.id}>
                    <td style={{ fontWeight: 600 }}>{item.title}</td>
                    <td>
                      <span className={`badge badge-${item.status.toLowerCase()}`}>{item.status}</span>
                    </td>
                    <td>{item.primaryCategory}</td>
                    <td>{item.errorCount}</td>
                    <td>{item.healthScore}%</td>
                    <td style={{ color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
                      {new Date(item.createdAt).toLocaleDateString()}
                    </td>
                    <td style={{ textAlign: 'right', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
                      <Link to={`/workspace/${item.id}`} className="btn btn-secondary" style={{ padding: '5px 11px', fontSize: '0.8rem' }}>
                        Review
                      </Link>
                      <button
                        type="button"
                        className="btn btn-danger"
                        style={{ padding: '5px 9px' }}
                        onClick={() => handleDelete(item.id)}
                        aria-label={`Delete ${item.title}`}
                      >
                        <Trash2 size={14} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
