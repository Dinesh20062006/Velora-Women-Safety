import React from 'react';
import { BarChart3, Users, ClipboardList, ShieldAlert, FileSpreadsheet, BadgeCheck } from 'lucide-react';
import DashboardShell from './DashboardShell';

const ADMIN_NAV = [
  { to: '/admin/dashboard', label: 'Dashboard Overview', icon: BarChart3, end: true },
  { to: '/admin/users', label: 'User Management', icon: Users },
  { to: '/admin/police', label: 'Police & Case Assignment', icon: BadgeCheck },
  { to: '/admin/incidents', label: 'Incident Management', icon: ClipboardList },
  { to: '/admin/sos', label: 'SOS Monitoring', icon: ShieldAlert },
  { to: '/admin/reports', label: 'Reports & Analytics', icon: FileSpreadsheet },
];

export default function AdminLayout() {
  return (
    <DashboardShell
      navItems={ADMIN_NAV}
      subtitle="Admin Operations Console"
      headerTitle="Velora Admin Console"
      logoutRedirect="/admin/login"
      footerSubtext={(u) => `${u?.phone || ''} • ${u?.role || 'ADMIN'}`}
      headerRight={<span className="badge badge-purple">ADMIN ACCESS</span>}
    />
  );
}
