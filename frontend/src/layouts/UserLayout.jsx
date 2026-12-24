import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard, ShieldAlert, Route as RouteIcon, FilePlus2,
  ClipboardList, MessageSquare, Bell, User, Users
} from 'lucide-react';
import DashboardShell from './DashboardShell';

const USER_NAV = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/sos', label: 'Emergency SOS', icon: ShieldAlert },
  { to: '/routes', label: 'Safe Route Finder', icon: RouteIcon },
  { to: '/incidents/new', label: 'Report Incident', icon: FilePlus2 },
  { to: '/incidents', label: 'My Incidents', icon: ClipboardList, end: true },
  { to: '/chatbot', label: 'AI Safety Assistant', icon: MessageSquare },
  { to: '/notifications', label: 'Notifications', icon: Bell },
  { to: '/contacts', label: 'Emergency Contacts', icon: Users },
  { to: '/profile', label: 'User Profile', icon: User },
];

export default function UserLayout() {
  return (
    <DashboardShell
      navItems={USER_NAV}
      subtitle="Women's Safety Ecosystem"
      headerTitle="Velora Safety Portal"
      logoutRedirect="/login"
      footerSubtext={(u) => `${u?.phone || ''} • ${u?.role || 'USER'}`}
      headerRight={
        <div className="row-actions">
          <NavLink to="/sos" className="btn btn-danger btn-sm"><ShieldAlert size={15} /> SOS</NavLink>
          <NavLink to="/notifications" className="btn btn-outline btn-sm"><Bell size={15} /></NavLink>
        </div>
      }
      mobileNav={
        <nav className="mobile-nav-bar" aria-label="Mobile Quick Navigation">
          <NavLink to="/dashboard"><LayoutDashboard size={18} /><span>Home</span></NavLink>
          <NavLink to="/sos"><ShieldAlert size={18} color="#dc2626" /><span>SOS</span></NavLink>
          <NavLink to="/routes"><RouteIcon size={18} /><span>Routes</span></NavLink>
          <NavLink to="/incidents"><ClipboardList size={18} /><span>Incidents</span></NavLink>
          <NavLink to="/chatbot"><MessageSquare size={18} /><span>AI</span></NavLink>
        </nav>
      }
    />
  );
}
