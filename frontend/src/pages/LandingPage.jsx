import { Link } from 'react-router-dom';
import { ArrowRight, Bug, Code2, Dna, Lightbulb, ShieldCheck, Sparkles, TestTube2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function LandingPage() {
  const { user } = useAuth();

  return (
    <div style={{ minHeight: '100vh', background: 'radial-gradient(circle at top right, rgba(56,189,248,0.12), transparent 45%), radial-gradient(circle at top left, rgba(139,92,246,0.12), transparent 45%), var(--bg-base)' }}>
      <header style={{ maxWidth: 1180, margin: '0 auto', padding: '22px 24px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontWeight: 800, fontSize: '1.2rem' }}>
          <div className="brand-mark">
            <Dna size={18} />
          </div>
          <span>DebugDNA</span>
        </div>
        <div style={{ display: 'flex', gap: 10 }}>
          {user ? (
            <Link to="/workspace" className="btn btn-primary">
              Open Workspace <ArrowRight size={16} />
            </Link>
          ) : (
            <>
              <Link to="/login" className="btn btn-secondary">Sign in</Link>
              <Link to="/register" className="btn btn-primary">Get Started</Link>
            </>
          )}
        </div>
      </header>

      <main style={{ maxWidth: 1180, margin: '0 auto', padding: '44px 24px 72px' }}>
        <section style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 36, alignItems: 'center' }}>
          <div>
            <span className="badge badge-accent" style={{ marginBottom: 14 }}>
              <Sparkles size={13} /> Safe Static Analysis + Compiler Diagnostics
            </span>
            <h1 style={{ fontSize: 'clamp(2.1rem, 4vw, 3.2rem)', lineHeight: 1.12, fontWeight: 800, letterSpacing: '-0.03em', marginBottom: 16 }}>
              Stop guessing why your Java code fails. Learn the <span style={{ color: 'var(--accent-blue)' }}>root cause</span>.
            </h1>
            <p style={{ color: 'var(--text-secondary)', fontSize: '1.05rem', maxWidth: 560, marginBottom: 26 }}>
              DebugDNA combines real Java compiler diagnostics (`javac`), beginner-focused static bug rules, progressive learning hints, and test case coaching—without executing untrusted code.
            </p>
            <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
              <Link to={user ? '/workspace' : '/register'} className="btn btn-primary" style={{ padding: '12px 22px' }}>
                Launch Java Workspace <ArrowRight size={17} />
              </Link>
              <Link to={user ? '/dashboard' : '/login'} className="btn btn-secondary" style={{ padding: '12px 20px' }}>
                {user ? 'Go to Dashboard' : 'Try Demo Account'}
              </Link>
            </div>
          </div>

          <div className="card" style={{ background: 'var(--bg-code)', borderColor: 'rgba(56,189,248,0.25)', padding: 0, overflow: 'hidden' }}>
            <div className="editor-toolbar">
              <span style={{ fontSize: '0.82rem', color: 'var(--text-secondary)', fontFamily: 'var(--font-mono)' }}>Main.java — Diagnostic Preview</span>
              <span className="badge badge-warning">String Equality</span>
            </div>
            <pre style={{ padding: 18, fontFamily: 'var(--font-mono)', fontSize: '0.84rem', color: '#cbd5e1', overflowX: 'auto' }}>
{`1  public class Main {
2      public static void main(String[] args) {
3          String role = new String("admin");
4          if (role == "admin") {
5              System.out.println("Access granted");
6          }
7      }
8  }`}
            </pre>
            <div style={{ padding: '14px 18px', borderTop: '1px solid var(--border-subtle)', background: 'rgba(245, 158, 11, 0.08)' }}>
              <div style={{ fontSize: '0.82rem', fontWeight: 700, color: '#fbbf24', marginBottom: 4 }}>
                Line 4 • Beginner Explanation
              </div>
              <p style={{ fontSize: '0.86rem', color: 'var(--text-secondary)' }}>
                <code>==</code> checks whether two variables point to the same object in memory, not whether their text matches. Use <code>"admin".equals(role)</code> instead.
              </p>
            </div>
          </div>
        </section>

        <section style={{ marginTop: 64, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 16 }}>
          {[
            { icon: Bug, title: 'Intelligent Error Detective', desc: 'Translates cryptic javac messages and catches off-by-one loops, == on Strings, and null pitfalls.' },
            { icon: Lightbulb, title: '3-Level Progressive Hints', desc: 'Step-by-step guidance from subtle nudge to core Java concept before revealing the solution.' },
            { icon: TestTube2, title: 'Normal, Boundary & Edge Tests', desc: 'Suggests targeted test inputs tailored to your arrays, loops, Strings, and conditions.' },
            { icon: ShieldCheck, title: 'Zero-Execution Security', desc: 'Compiles strictly in-memory with zero code execution on the server, protecting host resources.' }
          ].map(({ icon: Icon, title, desc }) => (
            <div key={title} className="card">
              <div style={{ width: 38, height: 38, borderRadius: 10, background: 'rgba(56,189,248,0.12)', color: 'var(--accent-blue)', display: 'grid', placeItems: 'center', marginBottom: 12 }}>
                <Icon size={20} />
              </div>
              <h3 style={{ fontSize: '1rem', fontWeight: 700, marginBottom: 6 }}>{title}</h3>
              <p style={{ fontSize: '0.88rem', color: 'var(--text-secondary)' }}>{desc}</p>
            </div>
          ))}
        </section>
      </main>
    </div>
  );
}
