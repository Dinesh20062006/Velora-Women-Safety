import React from 'react';

export default function StatusBadge({ value }) {
  const raw = String(value || 'UNKNOWN');
  const norm = raw.toLowerCase().replace(/\s+/g, '_');
  let cls = 'badge-purple';
  if (['low', 'low_risk', 'resolved', 'closed', 'approved', 'up', 'delivered_in_app', 'sent_sms'].includes(norm)) cls = 'badge-low';
  else if (['medium', 'medium_risk', 'under_review', 'in_progress', 'acknowledged', 'officer_assigned', 'responding', 'pending_approval', 'dev_mode_logged'].includes(norm)) cls = 'badge-medium';
  else if (['high', 'high_risk', 'active', 'rejected', 'suspended', 'down', 'failed'].includes(norm)) cls = 'badge-high';
  else if (['submitted', 'cancelled', 'new', 'assigned'].includes(norm)) cls = 'badge-submitted';
  else if (['investigation_in_progress', 'action_taken'].includes(norm)) cls = 'badge-investigation_in_progress';

  return <span className={`badge ${cls}`}>{raw}</span>;
}
