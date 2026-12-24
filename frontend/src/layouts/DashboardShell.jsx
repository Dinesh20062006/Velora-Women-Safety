import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { LogOut, Menu, Shield, X } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

export default function DashboardShell({
  navItems,
  subtitle,
  headerTitle,
  logoutRedirect = '/login',
  themeClass = '',
  shieldColor = '#ddd6fe',
  footerSubtext,
  headerRight = null,
  includeSidebarLogout = false,
  mobileNav = null,
}) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate(logoutRedirect);
  };

  return (
    <div className={`dashboard-shell ${themeClass}`.trim()}>
      <aside className={`sidebar ${mobileOpen ? 'mobile-open' : ''}`}>
        <div>
          <div className="sidebar-brand">
            <Shield size={24} color={shieldColor} />
            <div>
              <h1>VELORA</h1>
              <small>{subtitle}</small>
            </div>
            {mobileOpen && (
              <button className="btn btn-sm btn-secondary" onClick={() => setMobileOpen(false)}>
                <X size={15} />
              </button>
            )}
          </div>

          <nav className="sidebar-nav" aria-label={subtitle}>
            {navItems.map(({ to, label, icon: Icon, end }) => (
              <NavLink
                key={to}
                to={to}
                end={end}
                className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <span className="sidebar-link-left">
                  <Icon size={17} />
                  <span>{label}</span>
                </span>
              </NavLink>
            ))}
            {includeSidebarLogout && (
              <button
                type="button"
                className="sidebar-link"
                style={{ background: 'transparent', border: 0, cursor: 'pointer', width: '100%', textAlign: 'left' }}
                onClick={handleLogout}
              >
                <span className="sidebar-link-left">
                  <LogOut size={17} />
                  <span>Logout</span>
                </span>
              </button>
            )}
          </nav>
        </div>

        <div className="sidebar-footer">
          <div style={{ fontSize: 13 }}>
            <strong>{user?.fullName || 'Velora User'}</strong>
            <div style={{ color: shieldColor, fontSize: 12 }}>{footerSubtext(user)}</div>
          </div>
          <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout}>
            <LogOut size={15} /> Sign Out
          </button>
        </div>
      </aside>

      <div className="main-column">
        <header className="main-header">
          <div className="header-left">
            <button type="button" className="mobile-menu-btn" onClick={() => setMobileOpen(true)} aria-label="Open menu">
              <Menu size={20} />
            </button>
            <strong>{headerTitle}</strong>
          </div>
          {headerRight}
        </header>

        <main className="page-body">
          <Outlet />
        </main>

        {mobileNav}
      </div>
    </div>
  );
}
