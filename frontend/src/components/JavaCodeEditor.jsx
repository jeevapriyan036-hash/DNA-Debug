import { useMemo } from 'react';

export default function JavaCodeEditor({ value, onChange, diagnostics = [] }) {
  const lines = useMemo(() => (value || '').split('\n'), [value]);

  const severityByLine = useMemo(() => {
    const map = {};
    for (const d of diagnostics) {
      const prev = map[d.lineNumber];
      if (prev !== 'ERROR') {
        map[d.lineNumber] = d.severity;
      }
    }
    return map;
  }, [diagnostics]);

  const handleKeyDown = (e) => {
    if (e.key === 'Tab') {
      e.preventDefault();
      const start = e.target.selectionStart;
      const end = e.target.selectionEnd;
      const next = value.substring(0, start) + '    ' + value.substring(end);
      onChange(next);
      requestAnimationFrame(() => {
        e.target.selectionStart = e.target.selectionEnd = start + 4;
      });
    }
  };

  return (
    <div className="editor-body">
      <div className="gutter" aria-hidden="true">
        {lines.map((_, idx) => {
          const lineNum = idx + 1;
          const sev = severityByLine[lineNum];
          const cls = sev === 'ERROR' ? 'has-error' : sev === 'WARNING' ? 'has-warning' : '';
          return (
            <div key={lineNum} className={`gutter-line ${cls}`} title={sev ? `${sev} on line ${lineNum}` : undefined}>
              {lineNum}
            </div>
          );
        })}
      </div>
      <textarea
        className="code-textarea"
        spellCheck={false}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onKeyDown={handleKeyDown}
        placeholder="Paste or write your Java program here..."
        aria-label="Java Source Code Editor"
      />
    </div>
  );
}
