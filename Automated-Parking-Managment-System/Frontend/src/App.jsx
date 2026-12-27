import React, { useState } from 'react';
import { apiRequest } from './api';
import EntryGate from './EntryGate';
import { ExitGate, ViewSlots } from './ExitAndSlots';
import AdminPanel from './AdminPanel';

export default function App() {
  const [targetGate, setTargetGate] = useState('ENTRY');
  const [user, setUser] = useState(null);
  const [viewSlotsMode, setViewSlotsMode] = useState(false);

  const [workerId, setWorkerId] = useState('');
  const [password, setPassword] = useState('');
  const [loginError, setLoginError] = useState('');
  const [voiceStatus, setVoiceStatus] = useState('Standby');

  const switchLoginGate = (gate) => {
    setTargetGate(gate);
    setLoginError('');
    setWorkerId('');
    setPassword('');
  };

  const handleLogin = async (e) => {
    e.preventDefault();
    setLoginError('');

    try {
      const loggedUser = await apiRequest('/auth/login', 'POST', {
        workerId,
        password,
        targetGate,
      });
      setUser(loggedUser);
      setViewSlotsMode(false);
      setWorkerId('');
      setPassword('');
    } catch (err) {
      setLoginError(err.message);
    }
  };

  const handleLogout = async () => {
    try {
      await apiRequest('/auth/logout', 'POST');
    } catch {}
    sessionStorage.clear();
    setUser(null);
    setViewSlotsMode(false);
    setVoiceStatus('Standby');
  };

  const getLoginHeading = () => {
    if (targetGate === 'ENTRY') return 'Entry Gate Operator Login';
    if (targetGate === 'EXIT') return 'Exit Gate Operator Login';
    return 'Admin Panel Login';
  };

  return (
    <div>
      <div className="gate-bar">
        <div className="gate-links">
          {!user ? (
            <>
              <button className={targetGate === 'ENTRY' ? 'active' : ''} onClick={() => switchLoginGate('ENTRY')}>
                Entry Gate Login
              </button>
              <button className={targetGate === 'EXIT' ? 'active' : ''} onClick={() => switchLoginGate('EXIT')}>
                Exit Gate Login
              </button>
              <button className={targetGate === 'ADMIN' ? 'active' : ''} onClick={() => switchLoginGate('ADMIN')}>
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

      {!user && (
        <div className="page-wrap">
          <div className="login-wrap">
            <h2>{getLoginHeading()}</h2>
            {loginError && <div className="alert-msg">{loginError}</div>}
            <form onSubmit={handleLogin}>
              <label>Worker ID</label>
              <input
                type="text"
                value={workerId}
                onChange={(e) => setWorkerId(e.target.value.toUpperCase())}
                placeholder="Enter Assigned ID"
                autoComplete="off"
                autoFocus
              />
              <label>Password</label>
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter Password"
              />
              <button type="submit" className="btn" style={{ width: '100%' }}>
                Login
              </button>
            </form>
          </div>
        </div>
      )}

      {user && viewSlotsMode && (
        <ViewSlots onBack={() => setViewSlotsMode(false)} />
      )}

      {user && !viewSlotsMode && user.assignedGate === 'ENTRY' && (
        <EntryGate
          operator={user}
          setVoiceStatus={setVoiceStatus}
          onOpenSlots={() => setViewSlotsMode(true)}
          onLogout={handleLogout}
        />
      )}

      {user && !viewSlotsMode && user.assignedGate === 'EXIT' && (
        <ExitGate
          operator={user}
          setVoiceStatus={setVoiceStatus}
          onOpenSlots={() => setViewSlotsMode(true)}
          onLogout={handleLogout}
        />
      )}

      {user && user.assignedGate === 'ADMIN' && (
        <AdminPanel setVoiceStatus={setVoiceStatus} onLogout={handleLogout} />
      )}
    </div>
  );
}
