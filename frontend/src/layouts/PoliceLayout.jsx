import React from 'react';
import { LayoutDashboard, ShieldAlert, ClipboardList, Briefcase, MapPin, History, Bell, UserCheck } from 'lucide-react';
import DashboardShell from './DashboardShell';

const POLICE_NAV = [
  { to: '/police/dashboard', label: 'Dashboard Overview', icon: LayoutDashboard },
  { to: '/police/sos', label: 'Emergency SOS Alerts', icon: ShieldAlert },
  { to: '/police/incidents', label: 'Incident Reports', icon: ClipboardList },
  { to: '/police/cases', label: 'Assigned Cases', icon: Briefcase },
  { to: '/police/map', label: 'Incident Map', icon: MapPin },
  { to: '/police/history', label: 'Case History', icon: History },
  { to: '/police/notifications', label: 'Notifications', icon: Bell },
  { to: '/police/profile', label: 'Police Profile', icon: UserCheck },
];

export default function PoliceLayout() {
  return (
    <DashboardShell
      navItems={POLICE_NAV}
      subtitle="Police Response Portal"
      headerTitle="Velora Law Enforcement Console"
      logoutRedirect="/police/login"
      themeClass="police-theme"
      shieldColor="#93c5fd"
      includeSidebarLogout
      footerSubtext={(u) => `${u?.officialPoliceId || 'POLICE'} • ${u?.policeStation || 'Velora Unit'}`}
      headerRight={(<span className="badge badge-new">POLICE ROLE</span>)}
    />
  );
}
