import React from 'react';

export default function MetricCard({ label, value, icon: Icon, accent = 'text-indigo-400' }) {
  return (
    <div className="rounded-2xl bg-slate-900/90 border border-slate-800 p-4 flex items-center justify-between gap-3">
      <div>
        <p className="text-[11px] font-medium uppercase tracking-wider text-slate-400">{label}</p>
        <p className="text-2xl font-bold mt-1 text-slate-100">{value}</p>
      </div>
      <div className={`w-10 h-10 rounded-xl bg-slate-800/80 flex items-center justify-center ${accent}`}>
        <Icon className="w-5 h-5" />
      </div>
    </div>
  );
}
