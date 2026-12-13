import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import {
  AlertTriangle,
  CheckCircle2,
  Eye,
  Lightbulb,
  Loader2,
  Play,
  RotateCcw,
  ShieldCheck,
  TestTube2,
  XCircle
} from 'lucide-react';
import { api } from '../api/client';
import JavaCodeEditor from '../components/JavaCodeEditor';

const SAMPLE_PRESETS = [
  {
    label: 'Missing Semicolon',
    title: 'Greeting Syntax Bug',
    code: `public class Main {\n    public static void main(String[] args) {\n        String name = "DebugDNA"\n        System.out.println("Hello " + name);\n    }\n}`
  },
  {
    label: 'String == Trap',
    title: 'String Equality Mistake',
    code: `public class Main {\n    public static void main(String[] args) {\n        String role = new String("admin");\n        if (role == "admin") {\n            System.out.println("Access granted");\n        }\n    }\n}`
  },
  {
    label: 'Off-By-One Loop',
    title: 'Array Index Bounds Bug',
    code: `public class Main {\n    public static void main(String[] args) {\n        int[] nums = {10, 20, 30};\n        for (int i = 0; i <= nums.length; i++) {\n            System.out.println(nums[i]);\n        }\n    }\n}`
  },
  {
    label: 'Missing Return',
    title: 'Incomplete Return Path',
    code: `public class Main {\n    public static String grade(int score) {\n        if (score >= 90) {\n            return "A";\n        } else if (score >= 75) {\n            return "B";\n        }\n    }\n    public static void main(String[] args) {\n        System.out.println(grade(80));\n    }\n}`
  }
];

export default function WorkspacePage() {
  const { id } = useParams();
  const [title, setTitle] = useState(SAMPLE_PRESETS[1].title);
  const [sourceCode, setSourceCode] = useState(SAMPLE_PRESETS[1].code);
  const [analysis, setAnalysis] = useState(null);
  const [activeTab, setActiveTab] = useState('diagnostics');
  const [revealedHints, setRevealedHints] = useState(1);
  const [showSolution, setShowSolution] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadingExisting, setLoadingExisting] = useState(Boolean(id));
  const [error, setError] = useState('');

  useEffect(() => {
    if (!id) {
      setLoadingExisting(false);
      return;
    }
    setLoadingExisting(true);
    api
      .getSubmission(id)
      .then((res) => {
        setTitle(res.title);
        setSourceCode(res.sourceCode);
        setAnalysis(res);
        setRevealedHints(1);
        setShowSolution(false);
      })
      .catch((err) => setError(err.message || 'Could not load submission'))
      .finally(() => setLoadingExisting(false));
  }, [id]);

  const handleAnalyze = async () => {
    setError('');
    if (!title.trim() || !sourceCode.trim()) {
      setError('Please enter both a program title and Java source code.');
      return;
    }
    setLoading(true);
    try {
      const res = await api.analyzeCode({ title, sourceCode });
      setAnalysis(res);
      setActiveTab('diagnostics');
      setRevealedHints(1);
      setShowSolution(false);
    } catch (err) {
      setError(err.message || 'Failed to analyze Java code.');
    } finally {
      setLoading(false);
    }
  };

  const loadPreset = (preset) => {
    setTitle(preset.title);
    setSourceCode(preset.code);
    setError('');
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Java Code Analysis Workspace</h1>
          <p className="page-subtitle">
            Submit Java code for safe in-memory compiler diagnostics, beginner explanations, hints, and test ideas.
          </p>
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {SAMPLE_PRESETS.map((p) => (
            <button key={p.label} type="button" className="btn btn-secondary" style={{ fontSize: '0.8rem', padding: '6px 11px' }} onClick={() => loadPreset(p)}>
              {p.label}
            </button>
          ))}
        </div>
      </div>

      {error && <div className="alert-error" style={{ marginBottom: 16 }}>{error}</div>}

      <div className="workspace-grid">
        {/* Left: Java Code Editor */}
        <section className="editor-shell">
          <div className="editor-toolbar">
            <input
              className="input"
              style={{ maxWidth: 290, padding: '7px 11px', fontSize: '0.86rem' }}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Program title..."
              aria-label="Program Title"
            />
            <div style={{ display: 'flex', gap: 8 }}>
              <button
                type="button"
                className="btn btn-ghost"
                style={{ padding: '7px 10px', fontSize: '0.82rem' }}
                onClick={() => { setSourceCode(''); setAnalysis(null); }}
              >
                <RotateCcw size={14} /> Clear
              </button>
              <button
                type="button"
                className="btn btn-primary"
                disabled={loading || loadingExisting}
                onClick={handleAnalyze}
              >
                {loading ? <Loader2 size={16} className="spin" /> : <Play size={15} />}
                {loading ? 'Analyzing...' : 'Analyze Java Code'}
              </button>
            </div>
          </div>

          {loadingExisting ? (
            <div style={{ padding: 36, display: 'flex', alignItems: 'center', gap: 10, color: 'var(--text-secondary)' }}>
              <Loader2 size={18} className="spin" /> Loading saved submission...
            </div>
          ) : (
            <JavaCodeEditor
              value={sourceCode}
              onChange={setSourceCode}
              diagnostics={analysis?.diagnostics || []}
            />
          )}

          <div style={{ padding: '9px 14px', borderTop: '1px solid var(--border-subtle)', display: 'flex', justifyContent: 'space-between', fontSize: '0.78rem', color: 'var(--text-muted)' }}>
            <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <ShieldCheck size={14} color="#10b981" /> Safe static analysis only (no untrusted code execution)
            </span>
            <span>{sourceCode.length} chars</span>
          </div>
        </section>

        {/* Right: Analysis Results Panel */}
        <section className="card" style={{ minHeight: 500 }}>
          {!analysis ? (
            <div style={{ padding: '60px 20px', textAlign: 'center', color: 'var(--text-secondary)' }}>
              <Lightbulb size={34} color="#38bdf8" style={{ marginBottom: 12 }} />
              <h2 style={{ fontSize: '1.1rem', fontWeight: 700, color: 'var(--text-primary)', marginBottom: 8 }}>
                Ready to inspect your Java DNA
              </h2>
              <p style={{ fontSize: '0.9rem', maxWidth: 380, margin: '0 auto' }}>
                Click <strong>Analyze Java Code</strong> to inspect compiler diagnostics, root-cause explanations, progressive hints, and suggested test cases.
              </p>
            </div>
          ) : (
            <div>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 12, marginBottom: 14, flexWrap: 'wrap' }}>
                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                    <span className={`badge badge-${analysis.status.toLowerCase()}`}>
                      {analysis.status === 'CLEAN' && <CheckCircle2 size={12} />}
                      {analysis.status === 'WARNING' && <AlertTriangle size={12} />}
                      {analysis.status === 'ERROR' && <XCircle size={12} />}
                      {analysis.status}
                    </span>
                    <span className="badge badge-violet">{analysis.primaryCategory}</span>
                    <span className="badge badge-accent">{analysis.analysisMode}</span>
                  </div>
                  <p style={{ fontSize: '0.9rem', color: 'var(--text-secondary)', marginTop: 10 }}>
                    {analysis.summary}
                  </p>
                </div>
                <div style={{ textAlign: 'right' }}>
                  <div style={{ fontSize: '0.74rem', color: 'var(--text-muted)', textTransform: 'uppercase' }}>Health Score</div>
                  <div style={{ fontSize: '1.5rem', fontWeight: 800, color: analysis.healthScore >= 80 ? '#34d399' : analysis.healthScore >= 55 ? '#fbbf24' : '#fb7185' }}>
                    {analysis.healthScore}%
                  </div>
                </div>
              </div>

              <div className="tabs">
                <button type="button" className={`tab-btn ${activeTab === 'diagnostics' ? 'active' : ''}`} onClick={() => setActiveTab('diagnostics')}>
                  Diagnostics ({analysis.diagnostics.length})
                </button>
                <button type="button" className={`tab-btn ${activeTab === 'hints' ? 'active' : ''}`} onClick={() => setActiveTab('hints')}>
                  Smart Hints &amp; Solution
                </button>
                <button type="button" className={`tab-btn ${activeTab === 'tests' ? 'active' : ''}`} onClick={() => setActiveTab('tests')}>
                  Test Cases ({analysis.testCases.length})
                </button>
              </div>

              {activeTab === 'diagnostics' && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  {analysis.diagnostics.length === 0 ? (
                    <div className="alert-success">
                      Zero compiler errors or static bug patterns found! Review the Test Cases tab to verify edge cases.
                    </div>
                  ) : (
                    analysis.diagnostics.map((d, i) => (
                      <div key={i} style={{ background: 'var(--bg-code)', border: '1px solid var(--border-subtle)', borderRadius: 10, padding: 14 }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8, gap: 8, flexWrap: 'wrap' }}>
                          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                            <span className={`badge badge-${d.severity.toLowerCase()}`}>{d.severity}</span>
                            <span style={{ fontWeight: 700, fontSize: '0.92rem' }}>{d.category}</span>
                          </div>
                          <span style={{ fontFamily: 'var(--font-mono)', fontSize: '0.8rem', color: 'var(--accent-blue)' }}>
                            Line {d.lineNumber}, Col {d.columnNumber}
                          </span>
                        </div>
                        <p style={{ fontSize: '0.9rem', marginBottom: 8 }}>{d.friendlyExplanation}</p>
                        <div style={{ fontSize: '0.82rem', color: 'var(--text-secondary)', background: 'rgba(56,189,248,0.06)', padding: '8px 10px', borderRadius: 8 }}>
                          <strong>Concept:</strong> {d.conceptSummary}
                        </div>
                        <details style={{ marginTop: 8, fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                          <summary style={{ cursor: 'pointer' }}>Raw diagnostic</summary>
                          <pre style={{ marginTop: 6, whiteSpace: 'pre-wrap', fontFamily: 'var(--font-mono)' }}>{d.rawMessage}</pre>
                        </details>
                      </div>
                    ))
                  )}
                </div>
              )}

              {activeTab === 'hints' && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  {analysis.hints.slice(0, revealedHints).map((h) => (
                    <div key={h.level} style={{ background: 'var(--bg-code)', border: '1px solid var(--border-subtle)', borderRadius: 10, padding: 14 }}>
                      <div style={{ fontSize: '0.78rem', color: 'var(--accent-blue)', fontWeight: 700, marginBottom: 4 }}>
                        HINT {h.level} • {h.title.toUpperCase()}
                      </div>
                      <p style={{ fontSize: '0.9rem', color: 'var(--text-primary)' }}>{h.content}</p>
                    </div>
                  ))}

                  <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginTop: 4 }}>
                    {revealedHints < analysis.hints.length && (
                      <button type="button" className="btn btn-secondary" onClick={() => setRevealedHints((n) => n + 1)}>
                        <Lightbulb size={15} /> Reveal Next Hint ({revealedHints}/{analysis.hints.length})
                      </button>
                    )}
                    <button type="button" className="btn btn-primary" onClick={() => setShowSolution((s) => !s)}>
                      <Eye size={15} /> {showSolution ? 'Hide Solution Explanation' : 'Show Solution Explanation'}
                    </button>
                  </div>

                  {showSolution && (
                    <div style={{ background: 'rgba(139, 92, 246, 0.09)', border: '1px solid rgba(139, 92, 246, 0.3)', borderRadius: 10, padding: 14, marginTop: 4 }}>
                      <div style={{ fontSize: '0.82rem', fontWeight: 700, color: '#c4b5fd', marginBottom: 6 }}>
                        Solution Explanation
                      </div>
                      <pre style={{ whiteSpace: 'pre-wrap', fontFamily: 'var(--font-sans)', fontSize: '0.9rem', color: 'var(--text-primary)' }}>
                        {analysis.solutionExplanation}
                      </pre>
                    </div>
                  )}
                </div>
              )}

              {activeTab === 'tests' && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  {analysis.testCases.map((tc, idx) => (
                    <div key={idx} style={{ background: 'var(--bg-code)', border: '1px solid var(--border-subtle)', borderRadius: 10, padding: 14 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6 }}>
                        <TestTube2 size={15} color="#38bdf8" />
                        <span className="badge badge-accent">{tc.type}</span>
                        <span style={{ fontWeight: 700, fontSize: '0.92rem' }}>{tc.name}</span>
                      </div>
                      <div style={{ fontSize: '0.85rem', color: 'var(--text-secondary)', marginBottom: 4 }}>
                        <strong>Input:</strong> <code>{tc.input}</code>
                      </div>
                      <div style={{ fontSize: '0.85rem', color: 'var(--text-secondary)', marginBottom: 4 }}>
                        <strong>Expected:</strong> {tc.expectedBehavior}
                      </div>
                      <div style={{ fontSize: '0.83rem', color: 'var(--text-muted)' }}>
                        <strong>Checks:</strong> {tc.checksWhat}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
