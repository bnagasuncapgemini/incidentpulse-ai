import React, { useState } from 'react';
import { X, Sparkles, Loader2 } from 'lucide-react';

const PRESETS = [
  {
    label: '502 Bad Gateway',
    title: 'Checkout API 502 Bad Gateway Spike',
    service: 'checkout-gateway',
    environment: 'Production',
    rawLog:
      '2026-12-20T18:04:11Z ERROR nginx ingress: connect() failed (111: Connection refused) while connecting to upstream checkout-gateway:8080, status=502, retries=3',
  },
  {
    label: 'HikariCP Pool',
    title: 'Inventory DB Connection Pool Exhausted',
    service: 'inventory-service',
    environment: 'Production',
    rawLog:
      '2026-12-20T18:10:02Z ERROR HikariPool-1 - Connection is not available, request timed out after 30000ms (total=20, active=20, idle=0, waiting=61)',
  },
  {
    label: 'JVM OutOfMemory',
    title: 'Report Export JVM Heap Exhaustion',
    service: 'analytics-exporter',
    environment: 'Staging',
    rawLog:
      'Exception in thread "http-nio-8080-exec-12" java.lang.OutOfMemoryError: Java heap space at java.util.Arrays.copyOf (report CSV buffer exceeded 2GB)',
  },
  {
    label: 'JWT Clock Skew',
    title: 'Auth Service Sudden 401 Surge',
    service: 'identity-api',
    environment: 'Production',
    rawLog:
      '2026-12-20T17:55:21Z WARN JwtAuthFilter - Token validation failed (401 Unauthorized): JWT expired or clock skew detected on node auth-prod-03',
  },
];

export default function IncidentModal({ onClose, onSubmit }) {
  const [title, setTitle] = useState('');
  const [service, setService] = useState('');
  const [environment, setEnvironment] = useState('Production');
  const [rawLog, setRawLog] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const applyPreset = (p) => {
    setTitle(p.title);
    setService(p.service);
    setEnvironment(p.environment);
    setRawLog(p.rawLog);
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (title.trim().length < 5) return setError('Title must be at least 5 characters.');
    if (service.trim().length < 2) return setError('Service name is required.');
    if (rawLog.trim().length < 15) return setError('Paste at least 15 characters of log or error details.');

    setError('');
    setSubmitting(true);
    try {
      await onSubmit({ title, service, environment, rawLog });
      onClose();
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 backdrop-blur-sm p-4">
      <div className="w-full max-w-2xl rounded-2xl bg-slate-900 border border-slate-800 shadow-2xl overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-800 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-indigo-400" />
            <h2 className="font-semibold text-base">Report Incident &amp; Run AI Triage</h2>
          </div>
          <button onClick={onClose} className="p-1.5 rounded-lg text-slate-400 hover:bg-slate-800">
            <X className="w-4 h-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-5 space-y-4">
          <div>
            <p className="text-[11px] font-medium uppercase tracking-wider text-slate-400 mb-2">
              Quick Sample Logs
            </p>
            <div className="flex flex-wrap gap-2">
              {PRESETS.map((p) => (
                <button
                  key={p.label}
                  type="button"
                  onClick={() => applyPreset(p)}
                  className="px-2.5 py-1 text-xs rounded-lg bg-slate-800 hover:bg-indigo-600/30 border border-slate-700 hover:border-indigo-500/50 transition"
                >
                  {p.label}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-slate-300 mb-1">Incident Title</label>
              <input
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="e.g., Payment API 504 Timeout Spike"
                className="w-full px-3 py-2 text-sm rounded-xl bg-slate-950 border border-slate-700 focus:outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1">Environment</label>
              <select
                value={environment}
                onChange={(e) => setEnvironment(e.target.value)}
                className="w-full px-3 py-2 text-sm rounded-xl bg-slate-950 border border-slate-700 focus:outline-none focus:border-indigo-500"
              >
                <option>Production</option>
                <option>Staging</option>
                <option>Development</option>
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Affected Service</label>
            <input
              value={service}
              onChange={(e) => setService(e.target.value)}
              placeholder="e.g., checkout-service"
              className="w-full px-3 py-2 text-sm rounded-xl bg-slate-950 border border-slate-700 focus:outline-none focus:border-indigo-500"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">
              Raw Error Log / Stack Trace
            </label>
            <textarea
              rows={5}
              value={rawLog}
              onChange={(e) => setRawLog(e.target.value)}
              placeholder="Paste stack trace, HTTP errors, or alert message..."
              className="w-full px-3 py-2 text-xs font-mono rounded-xl bg-slate-950 border border-slate-700 focus:outline-none focus:border-indigo-500"
            />
          </div>

          {error && (
            <div className="px-3 py-2 rounded-xl bg-rose-500/10 border border-rose-500/30 text-xs text-rose-400">
              {error}
            </div>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 text-sm rounded-xl border border-slate-700 hover:bg-slate-800"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="px-4 py-2 text-sm font-semibold rounded-xl bg-indigo-600 hover:bg-indigo-700 disabled:opacity-60 flex items-center gap-2"
            >
              {submitting ? <Loader2 className="w-4 h-4 animate-spin" /> : <Sparkles className="w-4 h-4" />}
              {submitting ? 'Analyzing...' : 'Analyze with AI'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
