import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BarChart3, Loader2, TrendingUp } from 'lucide-react';
import { api } from '../api/client';

export default function AnalyticsPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api
      .getAnalytics()
      .then(setData)
      .catch((err) => setError(err.message || 'Failed to load learning analytics'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        <Loader2 size={18} className="spin" /> Loading learning analytics...
      </div>
    );
  }

  if (error) return <div className="alert-error">{error}</div>;

  const trend = data.improvementTrend || [];
  const width = 560;
  const height = 180;
  const pad = 24;
  const points = trend.map((pt, idx) => {
    const x = trend.length === 1 ? width / 2 : pad + (idx * (width - pad * 2)) / (trend.length - 1);
    const y = height - pad - ((pt.healthScore / 100) * (height - pad * 2));
    return { ...pt, x, y };
  });
  const polylinePoints = points.map((p) => `${p.x},${p.y}`).join(' ');

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Learning Analytics</h1>
          <p className="page-subtitle">Track recurring Java error patterns and your code health progression over time.</p>
        </div>
        <Link to="/workspace" className="btn btn-primary">Analyze Another Program</Link>
      </div>

      <div className="stats-grid" style={{ marginBottom: 20 }}>
        <div className="card">
          <div style={{ color: 'var(--text-secondary)', fontSize: '0.84rem' }}>Total Submissions</div>
          <div style={{ fontSize: '1.75rem', fontWeight: 800, marginTop: 6 }}>{data.totalSubmissions}</div>
        </div>
        <div className="card">
          <div style={{ color: 'var(--text-secondary)', fontSize: '0.84rem' }}>Clean Programs</div>
          <div style={{ fontSize: '1.75rem', fontWeight: 800, marginTop: 6, color: '#34d399' }}>{data.cleanSubmissions}</div>
        </div>
        <div className="card">
          <div style={{ color: 'var(--text-secondary)', fontSize: '0.84rem' }}>Avg Health Score</div>
          <div style={{ fontSize: '1.75rem', fontWeight: 800, marginTop: 6, color: '#38bdf8' }}>{data.averageHealthScore}%</div>
        </div>
        <div className="card">
          <div style={{ color: 'var(--text-secondary)', fontSize: '0.84rem' }}>Most Frequent Mistake</div>
          <div style={{ fontSize: '1.08rem', fontWeight: 700, marginTop: 10, color: '#fbbf24' }}>{data.mostCommonCategory}</div>
        </div>
      </div>

      <div className="workspace-grid">
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 14 }}>
            <TrendingUp size={18} color="#38bdf8" />
            <h2 style={{ fontSize: '1.05rem', fontWeight: 700 }}>Health Score Improvement Trend</h2>
          </div>

          {points.length === 0 ? (
            <p style={{ color: 'var(--text-secondary)', padding: '24px 0' }}>Submit at least one Java program to visualize your progress trend.</p>
          ) : (
            <div>
              <svg viewBox={`0 0 ${width} ${height}`} style={{ width: '100%', height: 210, background: 'var(--bg-code)', borderRadius: 10, border: '1px solid var(--border-subtle)' }}>
                {[25, 50, 75, 100].map((v) => {
                  const y = height - pad - ((v / 100) * (height - pad * 2));
                  return (
                    <g key={v}>
                      <line x1={pad} y1={y} x2={width - pad} y2={y} stroke="rgba(148,163,184,0.12)" strokeDasharray="4 4" />
                      <text x={6} y={y + 4} fill="#64748b" fontSize="10">{v}</text>
                    </g>
                  );
                })}
                {points.length > 1 && (
                  <polyline fill="none" stroke="#38bdf8" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" points={polylinePoints} />
                )}
                {points.map((p, idx) => (
                  <g key={idx}>
                    <circle cx={p.x} cy={p.y} r="5" fill="#8b5cf6" stroke="#f8fafc" strokeWidth="2" />
                    <title>{`${p.label}: ${p.healthScore}% (${p.status})`}</title>
                  </g>
                ))}
              </svg>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 8, fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                <span>Earliest ({points[0]?.label})</span>
                <span>Latest ({points[points.length - 1]?.label})</span>
              </div>
            </div>
          )}
        </div>

        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 14 }}>
            <BarChart3 size={18} color="#8b5cf6" />
            <h2 style={{ fontSize: '1.05rem', fontWeight: 700 }}>Common Error Categories</h2>
          </div>

          {data.categoryBreakdown.length === 0 ? (
            <p style={{ color: 'var(--text-secondary)', padding: '24px 0' }}>No recurring error categories recorded yet.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              {data.categoryBreakdown.map((cat) => (
                <div key={cat.category}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.88rem', marginBottom: 5 }}>
                    <span style={{ fontWeight: 600 }}>{cat.category}</span>
                    <span style={{ color: 'var(--text-secondary)' }}>{cat.count} ({cat.percentage}%)</span>
                  </div>
                  <div style={{ height: 8, borderRadius: 999, background: 'var(--bg-code)', overflow: 'hidden' }}>
                    <div
                      style={{
                        width: `${Math.max(6, cat.percentage)}%`,
                        height: '100%',
                        background: 'linear-gradient(90deg, #38bdf8, #8b5cf6)'
                      }}
                    />
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
