import React, { useState } from 'react';
import {
  Copy, Check, FileText, Trash2, Download, Loader2, ShieldAlert, MessageSquare
} from 'lucide-react';

const STATUSES = ['OPEN', 'INVESTIGATING', 'MITIGATED', 'RESOLVED'];

export default function IncidentDetail({ incident, onStatusChange, onGeneratePostmortem, onDelete }) {
  const [copiedSlack, setCopiedSlack] = useState(false);
  const [copiedPm, setCopiedPm] = useState(false);
  const [generating, setGenerating] = useState(false);

  if (!incident) {
    return (
      <div className="h-full min-h-[320px] rounded-2xl bg-slate-900/60 border border-dashed border-slate-800 flex items-center justify-center p-6 text-center text-sm text-slate-400">
        Select an incident from the feed to inspect AI root-cause analysis, mitigation steps, Slack update, and postmortem.
      </div>
    );
  }

  const steps = (incident.mitigationSteps || '').split('\n').filter(Boolean);
  const components = (incident.affectedComponents || '').split(',').map((s) => s.trim()).filter(Boolean);

  const copyText = (text, setter) => {
    navigator.clipboard?.writeText(text);
    setter(true);
    setTimeout(() => setter(false), 1800);
  };

  const downloadPostmortem = () => {
    const blob = new Blob([incident.postmortemMarkdown], { type: 'text/markdown' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `postmortem-INC-${incident.id}.md`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleGenerate = async () => {
    setGenerating(true);
    try {
      await onGeneratePostmortem(incident.id);
    } finally {
      setGenerating(false);
    }
  };

  return (
    <div className="rounded-2xl bg-slate-900 border border-slate-800 p-5 space-y-5">
      <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-800 pb-4">
        <div>
          <div className="flex items-center gap-2 flex-wrap">
            <span className="font-mono text-xs text-indigo-400 font-semibold">INC-{incident.id}</span>
            <span className="text-[11px] px-2 py-0.5 rounded-full bg-slate-800 text-slate-300">
              {incident.environment}
            </span>
            <span className="text-[11px] px-2 py-0.5 rounded-full bg-indigo-500/15 text-indigo-300">
              {incident.aiProvider}
            </span>
          </div>
          <h2 className="text-lg font-bold mt-1.5">{incident.title}</h2>
          <p className="text-xs text-slate-400 mt-0.5">Service: <code className="text-slate-200">{incident.service}</code></p>
        </div>

        <div className="flex items-center gap-2">
          <select
            value={incident.status}
            onChange={(e) => onStatusChange(incident.id, e.target.value)}
            className="px-3 py-1.5 text-xs font-semibold rounded-xl bg-slate-950 border border-slate-700 focus:outline-none focus:border-indigo-500"
          >
            {STATUSES.map((s) => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
          <button
            onClick={() => onDelete(incident.id)}
            title="Delete incident"
            className="p-2 rounded-xl border border-slate-700 text-slate-400 hover:text-rose-400 hover:border-rose-500/50 transition"
          >
            <Trash2 className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Root Cause */}
      <div className="rounded-xl bg-slate-950/70 border border-slate-800 p-4 space-y-2">
        <div className="flex items-center justify-between gap-2">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-indigo-400 flex items-center gap-1.5">
            <ShieldAlert className="w-4 h-4" /> AI Root Cause Hypothesis
          </h3>
          <span className="text-xs font-semibold text-emerald-400">{incident.confidence || 0}% confidence</span>
        </div>
        <p className="text-sm text-slate-200 leading-relaxed">{incident.rootCause}</p>
        <div className="w-full h-1.5 rounded-full bg-slate-800 overflow-hidden mt-2">
          <div className="h-full bg-gradient-to-r from-indigo-500 to-emerald-400" style={{ width: `${incident.confidence || 0}%` }} />
        </div>
        {components.length > 0 && (
          <div className="flex flex-wrap gap-1.5 pt-2">
            {components.map((c) => (
              <span key={c} className="text-[11px] px-2 py-0.5 rounded-md bg-slate-800 text-slate-300">
                {c}
              </span>
            ))}
          </div>
        )}
      </div>

      {/* Mitigation Checklist */}
      <div>
        <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-2">
          Recommended Mitigation Steps
        </h3>
        <ol className="space-y-2">
          {steps.map((step, i) => (
            <li key={i} className="flex items-start gap-2.5 text-sm text-slate-200 bg-slate-950/50 border border-slate-800/80 rounded-xl px-3 py-2">
              <span className="w-5 h-5 rounded-full bg-indigo-500/20 text-indigo-300 text-xs font-semibold flex items-center justify-center shrink-0 mt-0.5">
                {i + 1}
              </span>
              <span>{step}</span>
            </li>
          ))}
        </ol>
      </div>

      {/* Slack Update */}
      <div className="rounded-xl bg-slate-950/70 border border-slate-800 p-4">
        <div className="flex items-center justify-between mb-2">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 flex items-center gap-1.5">
            <MessageSquare className="w-3.5 h-3.5" /> Ready-to-Send Slack Update
          </h3>
          <button
            onClick={() => copyText(incident.slackUpdate, setCopiedSlack)}
            className="text-xs text-indigo-400 hover:text-indigo-300 flex items-center gap-1"
          >
            {copiedSlack ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
            {copiedSlack ? 'Copied' : 'Copy'}
          </button>
        </div>
        <p className="text-xs text-slate-300 leading-relaxed">{incident.slackUpdate}</p>
      </div>

      {/* Raw Log */}
      <div>
        <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-1.5">Raw Log Snippet</h3>
        <pre className="p-3 rounded-xl bg-slate-950 border border-slate-800 text-[11px] font-mono text-slate-300 overflow-x-auto whitespace-pre-wrap">
          {incident.rawLog}
        </pre>
      </div>

      {/* Postmortem */}
      <div className="pt-2 border-t border-slate-800">
        <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 flex items-center gap-1.5">
            <FileText className="w-4 h-4" /> Blameless Postmortem
          </h3>
          <div className="flex gap-2">
            {incident.postmortemMarkdown && (
              <>
                <button
                  onClick={() => copyText(incident.postmortemMarkdown, setCopiedPm)}
                  className="px-2.5 py-1.5 text-xs rounded-lg border border-slate-700 hover:bg-slate-800 flex items-center gap-1"
                >
                  {copiedPm ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
                  {copiedPm ? 'Copied' : 'Copy MD'}
                </button>
                <button
                  onClick={downloadPostmortem}
                  className="px-2.5 py-1.5 text-xs rounded-lg border border-slate-700 hover:bg-slate-800 flex items-center gap-1"
                >
                  <Download className="w-3.5 h-3.5" /> Download
                </button>
              </>
            )}
            <button
              onClick={handleGenerate}
              disabled={generating}
              className="px-3 py-1.5 text-xs font-semibold rounded-lg bg-emerald-600 hover:bg-emerald-700 disabled:opacity-60 flex items-center gap-1.5"
            >
              {generating && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
              {incident.postmortemMarkdown ? 'Regenerate' : 'Generate Postmortem'}
            </button>
          </div>
        </div>
        {incident.postmortemMarkdown && (
          <pre className="p-4 rounded-xl bg-slate-950 border border-slate-800 text-xs font-mono text-slate-200 overflow-x-auto whitespace-pre-wrap leading-relaxed">
            {incident.postmortemMarkdown}
          </pre>
        )}
      </div>
    </div>
  );
}
