import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, ArrowRight, CheckCircle2, Code2, Flame, Loader2, TrendingUp } from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function DashboardPage() {
  const { user } = useAuth();
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api
      .getAnalytics()
      .then(setAnalytics)
      .catch((err) => setError(err.message || 'Failed to load dashboard data'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        <Loader2 size={18} className="spin" /> Loading your Java learning dashboard...
      </div>
    );
  }

  if (error) {
    return <div className="alert-error">{error}</div>;
  }

  const cleanRate = analytics.totalSubmissions
    ? Math.round((analytics.cleanSubmissions / analytics.totalSubmissions) * 100)
    : 0;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Welcome back, {user?.name?.split(' ')[0]}</h1>
          <p className="page-subtitle">
            Focus topic: {user?.preferredTopic || 'Core Java & Loops'} • Level: {user?.skillLevel}
          </p>
        </div>
        <Link to="/workspace" className="btn btn-primary">
          <Code2 size={17} /> Open Java Editor
        </Link>
      </div>

      <div className="stats-grid" style={{ marginBottom: 22 }}>
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
            <span>Programs Analyzed</span>
            <Activity size={17} color="#38bdf8" />
          </div>
          <div style={{ fontSize: '1.8rem', fontWeight: 800, marginTop: 8 }}>{analytics.totalSubmissions}</div>
        </div>

        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
            <span>Average Health Score</span>
            <TrendingUp size={17} color="#8b5cf6" />
          </div>
          <div style={{ fontSize: '1.8rem', fontWeight: 800, marginTop: 8 }}>{analytics.averageHealthScore}%</div>
        </div>

        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
            <span>Clean Compile Rate</span>
            <CheckCircle2 size={17} color="#10b981" />
          </div>
          <div style={{ fontSize: '1.8rem', fontWeight: 800, marginTop: 8 }}>{cleanRate}%</div>
        </div>

        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--text-secondary)', fontSize: '0.84rem' }}>
            <span>Top Mistake Pattern</span>
            <Flame size={17} color="#f59e0b" />
          </div>
          <div style={{ fontSize: '1.1rem', fontWeight: 700, marginTop: 12 }}>{analytics.mostCommonCategory}</div>
        </div>
      </div>

      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <h2 style={{ fontSize: '1.08rem', fontWeight: 700 }}>Recent Java Submissions</h2>
          <Link to="/history" className="btn btn-ghost" style={{ padding: '6px 10px', fontSize: '0.84rem' }}>
            View all <ArrowRight size={15} />
          </Link>
        </div>

        {analytics.recentSubmissions.length === 0 ? (
          <div style={{ textAlign: 'center', padding: '28px 12px', color: 'var(--text-secondary)' }}>
            No Java programs analyzed yet. Open the Java Workspace to submit your first snippet!
          </div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Program</th>
                  <th>Status</th>
                  <th>Primary Category</th>
                  <th>Issues</th>
                  <th>Health</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {analytics.recentSubmissions.map((sub) => (
                  <tr key={sub.id}>
                    <td style={{ fontWeight: 600 }}>{sub.title}</td>
                    <td>
                      <span className={`badge badge-${sub.status.toLowerCase()}`}>{sub.status}</span>
                    </td>
                    <td style={{ color: 'var(--text-secondary)' }}>{sub.primaryCategory}</td>
                    <td>{sub.errorCount}</td>
                    <td>{sub.healthScore}%</td>
                    <td style={{ textAlign: 'right' }}>
                      <Link to={`/workspace/${sub.id}`} className="btn btn-secondary" style={{ padding: '5px 11px', fontSize: '0.8rem' }}>
                        Inspect
                      </Link>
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
