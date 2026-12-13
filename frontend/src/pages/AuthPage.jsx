import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Dna, Loader2, Sparkles } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function AuthPage({ initialMode = 'login' }) {
  const [mode, setMode] = useState(initialMode);
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [skillLevel, setSkillLevel] = useState('BEGINNER');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const { login, register } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      if (mode === 'login') {
        await login({ email, password });
      } else {
        await register({ name, email, password, skillLevel });
      }
      navigate('/workspace');
    } catch (err) {
      setError(err.message || 'Authentication failed. Please check your details.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDemoLogin = async () => {
    setError('');
    setSubmitting(true);
    try {
      await login({ email: 'demo@debugdna.dev', password: 'DemoUser@2026' });
      navigate('/dashboard');
    } catch (err) {
      setError(err.message || 'Demo login failed.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 20, background: 'radial-gradient(circle at top, rgba(59,130,246,0.14), transparent 50%), var(--bg-base)' }}>
      <div className="card" style={{ width: '100%', maxWidth: 440, padding: 28 }}>
        <Link to="/" style={{ display: 'flex', alignItems: 'center', gap: 10, fontWeight: 800, fontSize: '1.15rem', marginBottom: 22 }}>
          <div className="brand-mark">
            <Dna size={18} />
          </div>
          <span>DebugDNA</span>
        </Link>

        <div className="tabs" style={{ marginBottom: 20 }}>
          <button
            type="button"
            className={`tab-btn ${mode === 'login' ? 'active' : ''}`}
            onClick={() => { setMode('login'); setError(''); }}
          >
            Sign In
          </button>
          <button
            type="button"
            className={`tab-btn ${mode === 'register' ? 'active' : ''}`}
            onClick={() => { setMode('register'); setError(''); }}
          >
            Create Account
          </button>
        </div>

        {error && <div className="alert-error" style={{ marginBottom: 16 }}>{error}</div>}

        <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          {mode === 'register' && (
            <div>
              <label style={{ display: 'block', fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 6 }}>
                Full Name
              </label>
              <input
                className="input"
                type="text"
                required
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Aarav Sharma"
              />
            </div>
          )}

          <div>
            <label style={{ display: 'block', fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 6 }}>
              Email Address
            </label>
            <input
              className="input"
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="student@university.edu"
            />
          </div>

          <div>
            <label style={{ display: 'block', fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 6 }}>
              Password
            </label>
            <input
              className="input"
              type="password"
              required
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Minimum 8 characters"
            />
          </div>

          {mode === 'register' && (
            <div>
              <label style={{ display: 'block', fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 6 }}>
                Java Experience Level
              </label>
              <select className="select" value={skillLevel} onChange={(e) => setSkillLevel(e.target.value)}>
                <option value="BEGINNER">Beginner (Syntax, Loops, OOP basics)</option>
                <option value="INTERMEDIATE">Intermediate (Collections, Exceptions)</option>
                <option value="ADVANCED">Advanced (Algorithms &amp; Architecture)</option>
              </select>
            </div>
          )}

          <button type="submit" className="btn btn-primary" disabled={submitting} style={{ marginTop: 4 }}>
            {submitting && <Loader2 size={16} className="spin" />}
            {mode === 'login' ? 'Sign In to Workspace' : 'Create Student Account'}
          </button>
        </form>

        <div style={{ borderTop: '1px solid var(--border-subtle)', marginTop: 20, paddingTop: 16 }}>
          <button
            type="button"
            className="btn btn-secondary"
            style={{ width: '100%' }}
            disabled={submitting}
            onClick={handleDemoLogin}
          >
            <Sparkles size={16} />
            Explore with Demo Student Account
          </button>
          <p style={{ fontSize: '0.76rem', color: 'var(--text-muted)', textAlign: 'center', marginTop: 8 }}>
            Seeded with 5 sample Java debugging analyses
          </p>
        </div>
      </div>
    </div>
  );
}
