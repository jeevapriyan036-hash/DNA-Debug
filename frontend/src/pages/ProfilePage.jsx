import { useState } from 'react';
import { Loader2, Save, Shield } from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function ProfilePage() {
  const { user, refreshProfile } = useAuth();
  const [name, setName] = useState(user?.name || '');
  const [skillLevel, setSkillLevel] = useState(user?.skillLevel || 'BEGINNER');
  const [preferredTopic, setPreferredTopic] = useState(user?.preferredTopic || 'Core Java & Loops');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const handleSave = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    setSaving(true);
    try {
      const updated = await api.updateProfile({ name, skillLevel, preferredTopic });
      refreshProfile(updated);
      setMessage('Learning profile saved successfully.');
    } catch (err) {
      setError(err.message || 'Failed to update profile.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div style={{ maxWidth: 680 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Profile &amp; Learning Settings</h1>
          <p className="page-subtitle">Personalize your Java debugging skill level and active focus topic.</p>
        </div>
      </div>

      {message && <div className="alert-success" style={{ marginBottom: 16 }}>{message}</div>}
      {error && <div className="alert-error" style={{ marginBottom: 16 }}>{error}</div>}

      <form className="card" onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div>
          <label style={{ display: 'block', fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 6 }}>
            Email Address
          </label>
          <input className="input" value={user?.email || ''} disabled />
        </div>

        <div>
          <label style={{ display: 'block', fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 6 }}>
            Full Name
          </label>
          <input className="input" required value={name} onChange={(e) => setName(e.target.value)} />
        </div>

        <div>
          <label style={{ display: 'block', fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 6 }}>
            Current Java Skill Level
          </label>
          <select className="select" value={skillLevel} onChange={(e) => setSkillLevel(e.target.value)}>
            <option value="BEGINNER">Beginner</option>
            <option value="INTERMEDIATE">Intermediate</option>
            <option value="ADVANCED">Advanced</option>
          </select>
        </div>

        <div>
          <label style={{ display: 'block', fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 6 }}>
            Current Learning Focus Topic
          </label>
          <input
            className="input"
            value={preferredTopic}
            onChange={(e) => setPreferredTopic(e.target.value)}
            placeholder="e.g., Loops, Arrays & String Equality"
          />
        </div>

        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 6, flexWrap: 'wrap', gap: 12 }}>
          <span style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.82rem', color: 'var(--text-muted)' }}>
            <Shield size={15} color="#10b981" /> Static compiler diagnostics active (safe mode)
          </span>
          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving ? <Loader2 size={16} className="spin" /> : <Save size={16} />}
            Save Changes
          </button>
        </div>
      </form>
    </div>
  );
}
