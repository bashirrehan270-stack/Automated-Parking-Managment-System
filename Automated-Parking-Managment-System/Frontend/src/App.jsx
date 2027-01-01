import React, { useState, useRef } from 'react';
import { apiRequest } from './api';
import EntryGate from './EntryGate';
import { ExitGate, ViewSlots } from './ExitandSlots';
import AdminPanel from './AdminPanel';

export default function App() {
  const hasWelcomedRef = useRef(false);
  const [busy, setBusy] = useState(false);
  const [targetGate, setTargetGate] = useState('ENTRY');
  const [user, setUser] = useState(null);
  const [viewSlotsMode, setViewSlotsMode] = useState(false);

  const [workerId, setWorkerId] = useState('');
  const [password, setPassword] = useState('');
  const [loginError, setLoginError] = useState('');
  const [voiceStatus, setVoiceStatus] = useState('Standby');

  const switchLoginGate = (gate) => {
    if (busy) return;
    setTargetGate(gate);
    setLoginError('');
    setWorkerId('');
    setPassword('');
  };

  const handleLogin = async (e) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setLoginError('');

    try {
      const loggedUser = await apiRequest('/auth/login', 'POST', {
        workerId: workerId.trim(),
        password,
        targetGate,
      });
      if (loggedUser?.assignedGate !== targetGate || !loggedUser.workerId) {
        throw new Error('Unexpected login response. Please check the API connection.');
      }
      hasWelcomedRef.current = false;
      setUser(loggedUser);
      setViewSlotsMode(false);
      setWorkerId('');
      setPassword('');
    } catch (err) {
      setLoginError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const clearTerminal = () => {
    hasWelcomedRef.current = false;
    setUser(null);
    setLoginError('');
    setViewSlotsMode(false);
    setVoiceStatus('Standby');
  };

  const handleLogout = async () => {
    if (busy) return;
    setBusy(true);
    try {
      await apiRequest('/auth/logout', 'POST');
      clearTerminal();
    } catch (err) {
      setLoginError('Logout could not be confirmed. ' + err.message);
    } finally {
      setBusy(false);
    }
  };

  const getLoginHeading = () => {
    if (targetGate === 'ENTRY') return 'Entry Gate Operator Login';
    if (targetGate === 'EXIT') return 'Exit Gate Operator Login';
    return 'Admin Panel Login';
  };

  return (
    <div>
      {/* Minimalist Top Bar */}
      <div className="gate-bar">
        <div className="gate-links">
          {!user ? (
            <>
              <button disabled={busy} className={targetGate === 'ENTRY' ? 'active' : ''} onClick={() => switchLoginGate('ENTRY')}>
                Entry Gate Login
              </button>
              <button disabled={busy} className={targetGate === 'EXIT' ? 'active' : ''} onClick={() => switchLoginGate('EXIT')}>
                Exit Gate Login
              </button>
              <button disabled={busy} className={targetGate === 'ADMIN' ? 'active' : ''} onClick={() => switchLoginGate('ADMIN')}>
                Admin Panel
              </button>
            </>
          ) : (
            <span style={{ fontWeight: '700', color: '#0f172a' }}>
              Automated Smart Parking Management System — {user.assignedGate} TERMINAL
            </span>
          )}
        </div>
        <div className="voice-strip">Voice Agent: {voiceStatus}</div>
      </div>

      {user && loginError && <div role="alert" className="alert-msg">{loginError}</div>}

      {/* PAGE 1: GATE-SPECIFIC CORPORATE LOGIN (ZERO HINTS) */}
      {!user && (
        <div className="page-wrap">
          <div className="login-wrap">
            <h2>{getLoginHeading()}</h2>
            {loginError && <div className="alert-msg">{loginError}</div>}
            <form onSubmit={handleLogin}>
              <label htmlFor="worker-id">Worker ID</label>
              <input
                id="worker-id" required type="text"
                value={workerId}
                onChange={(e) => setWorkerId(e.target.value.toUpperCase())}
                placeholder="Enter Assigned ID"
                autoComplete="off"
                autoFocus
              />
              <label htmlFor="worker-password">Password</label>
              <input
                id="worker-password" required type="password" autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter Password"
              />
              <button disabled={busy} type="submit" className="btn" style={{ width: '100%' }}>
                {busy ? 'Logging in...' : 'Login'}
              </button>
            </form>
          </div>
        </div>
      )}

      {/* PAGE 4: READ-ONLY VIEW SLOTS (ENTRY & EXIT OPERATORS) */}
      {user && viewSlotsMode && (
        <ViewSlots onBack={() => setViewSlotsMode(false)} />
      )}

      {/* PAGE 2: ENTRY GATE COUNTER */}
      {user && !viewSlotsMode && user.assignedGate === 'ENTRY' && (
        <EntryGate
          hasWelcomedRef={hasWelcomedRef}
          operator={user}
          setVoiceStatus={setVoiceStatus}
          onOpenSlots={() => setViewSlotsMode(true)}
          onLogout={handleLogout}
        />
      )}

      {/* PAGE 3: EXIT GATE COUNTER */}
      {user && !viewSlotsMode && user.assignedGate === 'EXIT' && (
        <ExitGate
          operator={user}
          setVoiceStatus={setVoiceStatus}
          onOpenSlots={() => setViewSlotsMode(true)}
          onLogout={handleLogout}
        />
      )}

      {/* PAGES 5, 6, & 7: ADMIN PANEL */}
      {user && user.assignedGate === 'ADMIN' && (
        <AdminPanel
          onShutdown={clearTerminal}
          setVoiceStatus={setVoiceStatus}
          onLogout={handleLogout}
        />
      )}
    </div>
  );
}

