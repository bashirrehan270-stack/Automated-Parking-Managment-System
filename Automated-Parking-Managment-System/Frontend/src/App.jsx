import React, { useState, useEffect } from 'react';
import { apiRequest, speakVoice } from './api';
import EntryGate from './EntryGate';
import { ExitGate, ViewSlots } from './ExitAndSlots';

// ========================================================
// ADMIN PANEL (PAGES 5, 6, & 7)
// ========================================================
function AdminPanel({ setVoiceStatus, onLogout }) {
  const [subPage, setSubPage] = useState('master');
  const [masterData, setMasterData] = useState({ dailyReports: [], monthlyReady: false, daysRecorded: 0 });
  const [liveToday, setLiveToday] = useState(null);

  const loadMasterFile = async () => {
    setSubPage('master');
    try {
      const data = await apiRequest('/admin/master-report');
      setMasterData(data);
    } catch (err) {
      speakVoice(err.message, setVoiceStatus);
    }
  };

  const loadLiveEndDay = async () => {
    setSubPage('endday');
    try {
      const data = await apiRequest('/admin/live-end-day');
      setLiveToday(data);
      // Page 6 Voice Rule: Speaks only Date, Total Vehicles, and Total Revenue
      speakVoice(data.voiceMessage, setVoiceStatus);
    } catch (err) {
      speakVoice(err.message, setVoiceStatus);
    }
  };

  const handleConfirmEndDay = async () => {
    try {
      await apiRequest('/admin/confirm-end-day', 'POST');
      loadMasterFile();
    } catch (err) {
      speakVoice(err.message, setVoiceStatus);
    }
  };

  const handleShutdown = async () => {
    try {
      const res = await apiRequest('/admin/shutdown', 'POST');
      speakVoice(res.voiceMessage, setVoiceStatus);
      onLogout();
    } catch (err) {
      speakVoice(err.message, setVoiceStatus);
    }
  };

  useEffect(() => {
    loadMasterFile();
  }, []);

  return (
    <div className="page-wrap">
      <div className="top-status">
        <div><strong>Admin Panel</strong></div>
        <div>
          <button className="btn btn-outline" onClick={loadMasterFile}>View Encrypted Master File</button>
          <button className="btn btn-outline" onClick={loadLiveEndDay}>End Day & Announce Report</button>
          <button className="btn btn-outline" onClick={() => setSubPage('shutdown')}>Shutdown System</button>
          <button className="btn btn-outline" onClick={onLogout}>Logout</button>
        </div>
      </div>

      {/* PAGE 5: MASTER REPORT (DAY-BY-DAY + AUTO 30-DAY MONTHLY REPORT) */}
      {subPage === 'master' && (
        <div className="col-box">
          <div className="col-title">Master Report (Day-by-Day & Auto 30-Day Monthly Report)</div>
          <table>
            <thead>
              <tr>
                <th>Date</th>
                <th>Total Vehicles</th>
                <th>Bikes</th>
                <th>Cars</th>
                <th>VIP</th>
                <th>Big Vehicles</th>
                <th>Total Revenue</th>
              </tr>
            </thead>
            <tbody>
              {masterData.dailyReports.length > 0 ? (
                masterData.dailyReports.map((r, idx) => (
                  <tr key={idx}>
                    <td>{r.reportDate}</td>
                    <td>{r.totalVehicles}</td>
                    <td>{r.bikes}</td>
                    <td>{r.cars}</td>
                    <td>{r.vipVehicles}</td>
                    <td>{r.bigVehicles}</td>
                    <td>Rs. {r.totalRevenue}</td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan="7" style={{ textAlign: 'center', color: '#64748b' }}>
                    No closed daily reports saved yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>

          <div style={{ marginTop: '16px', padding: '12px', background: '#f8fafc', border: '1px solid #cbd5e1', fontSize: '13px' }}>
            {masterData.monthlyReady ? (
              <div>
                <strong>30-Day Monthly Report Summary:</strong> Total Vehicles: {masterData.monthlyTotalVehicles} | Total Monthly Revenue: Rs. {masterData.monthlyTotalRevenue}
              </div>
            ) : (
              <div>
                <strong>30-Day Monthly Report Status:</strong> {masterData.daysRecorded} of 30 days recorded (Monthly summary auto-generates upon completing 30 days).
              </div>
            )}
          </div>
        </div>
      )}

      {/* PAGE 6: LIVE TODAY-ONLY REPORT */}
      {subPage === 'endday' && liveToday && (
        <div className="col-box">
          <div className="col-title">Today's Live Report (Up to Current Time)</div>
          <div style={{ lineHeight: '1.9', marginBottom: '14px' }}>
            <strong>Date:</strong> {liveToday.date}<br />
            <strong>Total Vehicles:</strong> {liveToday.totalVehicles} (Bikes: {liveToday.bikes}, Cars: {liveToday.cars}, VIP: {liveToday.vip}, Big Vehicles: {liveToday.bigVehicles})<br />
            <strong>Total Revenue:</strong> Rs. {liveToday.totalRevenue}
          </div>
          <button className="btn" onClick={handleConfirmEndDay}>Confirm End Day & Save to Master File</button>
        </div>
      )}

      {/* PAGE 7: SYSTEM SHUTDOWN */}
      {subPage === 'shutdown' && (
        <div className="col-box">
          <div className="col-title">System Shutdown</div>
          <p style={{ marginBottom: '14px' }}>Click below to revoke active tokens, lock sessions, and shut down the terminal.</p>
          <button className="btn" onClick={handleShutdown}>Confirm Shutdown</button>
        </div>
      )}
    </div>
  );
}

// ========================================================
// MAIN APP ROUTER & GATE-SPECIFIC LOGIN GUARD
// ========================================================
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
      {/* Minimalist Top Bar */}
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

      {/* PAGE 1: GATE-SPECIFIC CORPORATE LOGIN (ZERO HINTS) */}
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

      {/* PAGE 4: READ-ONLY VIEW SLOTS (ENTRY & EXIT OPERATORS) */}
      {user && viewSlotsMode && (
        <ViewSlots onBack={() => setViewSlotsMode(false)} />
      )}

      {/* PAGE 2: ENTRY GATE COUNTER */}
      {user && !viewSlotsMode && user.assignedGate === 'ENTRY' && (
        <EntryGate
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
          setVoiceStatus={setVoiceStatus}
          onLogout={handleLogout}
        />
      )}
    </div>
  );
}

