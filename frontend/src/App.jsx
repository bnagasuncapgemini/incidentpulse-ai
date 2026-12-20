import React, { useEffect, useState, useCallback } from 'react';
import {
  Activity, AlertTriangle, CheckCircle2, Flame, Plus, Search, Sparkles
} from 'lucide-react';
import { api } from './api';
import MetricCard from './components/MetricCard';
import IncidentModal from './components/IncidentModal';
import IncidentDetail from './components/IncidentDetail';

const SEV_STYLE = {
  'SEV-1': 'bg-rose-500/15 text-rose-400 border-rose-500/30',
  'SEV-2': 'bg-amber-500/15 text-amber-400 border-amber-500/30',
  'SEV-3': 'bg-sky-500/15 text-sky-400 border-sky-500/30',
  'SEV-4': 'bg-slate-700/40 text-slate-300 border-slate-600',
};

export default function App() {
  const [health, setHealth] = useState(null);
  const [metrics, setMetrics] = useState(null);
  const [incidents, setIncidents] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [search, setSearch] = useState('');
  const [severity, setSeverity] = useState('ALL');
  const [status, setStatus] = useState('ALL');
  const [showModal, setShowModal] = useState(false);
  const [error, setError] = useState('');

  const loadData = useCallback(async () => {
    try {
      const [h, m, list] = await Promise.all([
        api.health(),
        api.metrics(),
        api.listIncidents({ search, severity, status }),
      ]);
      setHealth(h);
      setMetrics(m);
      setIncidents(list);
      setError('');
      setSelectedId((prev) => (prev && list.some((i) => i.id === prev) ? prev : list[0]?.id || null));
    } catch (err) {
      setError('Cannot reach Spring Boot API on localhost:8080. Make sure the backend is running.');
    }
  }, [search, severity, status]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleCreate = async (payload) => {
    const created = await api.createIncident(payload);
    await loadData();
    setSelectedId(created.id);
  };

  const handleStatusChange = async (id, nextStatus) => {
    await api.updateStatus(id, nextStatus);
    await loadData();
  };

  const handlePostmortem = async (id) => {
    await api.generatePostmortem(id);
    await loadData();
  };

  const handleDelete = async (id) => {
    await api.deleteIncident(id);
    await loadData();
  };

  const selected = incidents.find((i) => i.id === selectedId) || null;

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      {/* Header */}
      <header className="sticky top-0 z-20 bg-slate-950/85 backdrop-blur-md border-b border-slate-800 px-4 sm:px-6 py-4">
        <div className="max-w-7xl mx-auto flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-indigo-500 via-violet-500 to-fuchsia-500 flex items-center justify-center shadow-lg shadow-indigo-500/20">
              <Sparkles className="w-5 h-5 text-white" />
            </div>
            <div>
              <h1 className="text-lg font-bold tracking-tight leading-none">IncidentPulse AI</h1>
              <p className="text-xs text-slate-400 mt-1">React + Spring Boot 3 SRE Triage &amp; Postmortem Studio</p>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            {health && (
              <span className="hidden sm:inline-flex items-center gap-1.5 text-xs px-3 py-1.5 rounded-full bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                <span className="w-2 h-2 rounded-full bg-emerald-400" />
                {health.aiMode === 'gemini-live' ? 'Gemini Live AI' : 'Smart Fallback AI'}
              </span>
            )}
            <button
              onClick={() => setShowModal(true)}
              className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-sm font-semibold flex items-center gap-1.5 shadow-md shadow-indigo-500/20 transition"
            >
              <Plus className="w-4 h-4" /> Report Incident
            </button>
          </div>
        </div>
      </header>

      <main className="max-w-7xl mx-auto p-4 sm:p-6 space-y-6">
        {error && (
          <div className="p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/30 text-sm text-rose-400">
            {error}
          </div>
        )}

        {/* KPI Cards */}
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
          <MetricCard label="Total Incidents" value={metrics?.totalIncidents ?? '—'} icon={Activity} accent="text-indigo-400" />
          <MetricCard label="Open Active" value={metrics?.openIncidents ?? '—'} icon={AlertTriangle} accent="text-amber-400" />
          <MetricCard label="Critical Open" value={metrics?.criticalOpen ?? '—'} icon={Flame} accent="text-rose-400" />
          <MetricCard label="Resolved" value={metrics?.resolvedIncidents ?? '—'} icon={CheckCircle2} accent="text-emerald-400" />
        </div>

        {/* Filter Bar */}
        <div className="flex flex-wrap items-center gap-2.5">
          <div className="relative flex-1 min-w-[200px]">
            <Search className="w-4 h-4 text-slate-500 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search title, service, or root cause..."
              className="w-full pl-9 pr-3 py-2 text-sm rounded-xl bg-slate-900 border border-slate-800 focus:outline-none focus:border-indigo-500"
            />
          </div>
          <select
            value={severity}
            onChange={(e) => setSeverity(e.target.value)}
            className="px-3 py-2 text-sm rounded-xl bg-slate-900 border border-slate-800 focus:outline-none focus:border-indigo-500"
          >
            <option value="ALL">All Severities</option>
            <option value="SEV-1">SEV-1</option>
            <option value="SEV-2">SEV-2</option>
            <option value="SEV-3">SEV-3</option>
            <option value="SEV-4">SEV-4</option>
          </select>
          <select
            value={status}
            onChange={(e) => setStatus(e.target.value)}
            className="px-3 py-2 text-sm rounded-xl bg-slate-900 border border-slate-800 focus:outline-none focus:border-indigo-500"
          >
            <option value="ALL">All Statuses</option>
            <option value="OPEN">OPEN</option>
            <option value="INVESTIGATING">INVESTIGATING</option>
            <option value="MITIGATED">MITIGATED</option>
            <option value="RESOLVED">RESOLVED</option>
          </select>
        </div>

        {/* Main Split View */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <div className="lg:col-span-5 space-y-2.5">
            {incidents.map((inc) => (
              <button
                key={inc.id}
                onClick={() => setSelectedId(inc.id)}
                className={`w-full text-left p-4 rounded-2xl border transition ${
                  inc.id === selectedId
                    ? 'bg-indigo-500/10 border-indigo-500/60'
                    : 'bg-slate-900 border-slate-800 hover:border-slate-700'
                }`}
              >
                <div className="flex items-center justify-between gap-2 mb-1.5">
                  <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${SEV_STYLE[inc.severity] || SEV_STYLE['SEV-3']}`}>
                    {inc.severity}
                  </span>
                  <span className="text-[11px] font-medium text-slate-400">{inc.status}</span>
                </div>
                <p className="font-semibold text-sm text-slate-100 leading-snug">{inc.title}</p>
                <div className="flex items-center justify-between text-[11px] text-slate-400 mt-2">
                  <span className="font-mono text-indigo-300">{inc.service}</span>
                  <span>{inc.environment}</span>
                </div>
              </button>
            ))}
            {incidents.length === 0 && (
              <div className="p-8 rounded-2xl border border-dashed border-slate-800 text-center text-sm text-slate-500">
                No incidents match your filter.
              </div>
            )}
          </div>

          <div className="lg:col-span-7">
            <IncidentDetail
              incident={selected}
              onStatusChange={handleStatusChange}
              onGeneratePostmortem={handlePostmortem}
              onDelete={handleDelete}
            />
          </div>
        </div>
      </main>

      {showModal && (
        <IncidentModal onClose={() => setShowModal(false)} onSubmit={handleCreate} />
      )}
    </div>
  );
}
