import React, { useState, useEffect, useRef, useCallback } from 'react';
import { apiRequest, speakVoice } from './api';

export default function EntryGate({ hasWelcomedRef, operator, setVoiceStatus, onOpenSlots, onLogout }) {
  const [status, setStatus] = useState({ totalSlots: 10, filledSlots: 0, leftSlots: 10, isFull: false, recentMovements: [] });
  const [now, setNow] = useState(new Date());
  const [plate, setPlate] = useState('');
  const [isVip, setIsVip] = useState(false);
  const [vehicleType, setVehicleType] = useState('CAR');
  const [token, setToken] = useState(null);

  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [statusError, setStatusError] = useState('');
  const requestId = useRef(0);
  const submitting = useRef(false);
  const loadEntryStatus = useCallback(async (announceStartup = false) => {
    const id = ++requestId.current;
    try {
      const data = await apiRequest('/entry/status');
      if (id !== requestId.current) return;
      setStatus(data);
      setStatusError('');
      if (announceStartup && !hasWelcomedRef.current) {
        hasWelcomedRef.current = true;
        const dateStr = new Date().toLocaleDateString('en-US', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });
        const timeStr = new Date().toLocaleTimeString();
        speakVoice(
          `Welcome ${operator.fullName}. Today is ${dateStr} at ${timeStr}. Currently ${data.filledSlots} slots are filled and ${data.leftSlots} slots are remaining. ${data.lastDaySummary} Proceeding to start today's parking.`,
          setVoiceStatus
        );
      }
    } catch (err) {
      if (id === requestId.current) setStatusError(err.message);
    }
  }, [operator.fullName, hasWelcomedRef, setVoiceStatus]);

  useEffect(() => {
    loadEntryStatus(true);
    const timer = setInterval(() => setNow(new Date()), 1000);
    const refresh = setInterval(() => loadEntryStatus(true), 10000);
    return () => {
      ++requestId.current;
      clearInterval(timer);
      clearInterval(refresh);
    };
  }, [loadEntryStatus]);

  useEffect(() => {
    const number = plate.trim();
    if (number.length < 3) return;
    let active = true;
    const timer = setTimeout(async () => {
      try {
        const res = await apiRequest('/entry/check-vip?plate=' + encodeURIComponent(number));
        if (active) setIsVip(res.isVip === true);
      } catch {
        // The backend also checks the plate during submission.
        if (active) setIsVip(false);
      }
    }, 200);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [plate]);

  const handlePlateChange = (value) => {
    setPlate(value.toUpperCase());
    setIsVip(false);
    setToken(null);
    setError('');
  };

  const handleEntrySubmit = async (e) => {
    e.preventDefault();
    if (!plate.trim() || submitting.current || status.isFull) return;
    submitting.current = true;
    setBusy(true);
    setError('');
    setToken(null);
    try {
      const res = await apiRequest('/entry/park', 'POST', {
        plateNumber: plate.trim(),
        vehicleType,
      });

      speakVoice(res.voiceMessage, setVoiceStatus);

      if (res.status === 'NORMAL_PARKED') {
        setToken(res);
      } else if (res.status !== 'VIP_PARKED') {
        setError(res.voiceMessage);
        loadEntryStatus(false);
        return;
      }

      setPlate('');
      setIsVip(false);
      loadEntryStatus(false);
    } catch (err) {
      setError(err.message);
      speakVoice(err.message, setVoiceStatus);
    } finally {
      submitting.current = false;
      setBusy(false);
    }
  };

  return (
    <div className="page-wrap">
      {/* Minimalist Top Header */}
      <div className="top-status">
        <div className="slot-counter">
          <span>Total Slots: {status.totalSlots}</span>
          <span>Filled: {status.filledSlots}</span>
          <span>Left: {status.leftSlots}</span>
          {status.isFull && <span className="full-alert">PARKING FULL</span>}
        </div>
        <div>
          <strong style={{ marginRight: '12px' }}>Operator: {operator.fullName}</strong>
          <button className="btn btn-outline" disabled={busy} onClick={onOpenSlots}>View Slots</button>
          <button className="btn btn-outline" disabled={busy} onClick={onLogout}>Logout</button>
        </div>
      </div>

      {statusError && <div className="alert-msg" role="alert">{statusError}</div>}
      {/* 3-Column Corporate Layout */}
      <div className="three-cols">
        {/* Column 1: Live Clock & Last 3 Movements */}
        <div className="col-box">
          <div className="col-title">1. Live Time & Recent Activity</div>
          <div className="clock-box">
            <div className="clock-time">{now.toLocaleTimeString()}</div>
            <div className="clock-date">
              {now.toLocaleDateString('en-US', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' })}
            </div>
          </div>
          <div style={{ fontSize: '12px', fontWeight: '700', marginBottom: '6px', color: '#475569' }}>
            Last 3 Movements Today:
          </div>
          {status.recentMovements && status.recentMovements.length > 0 ? (
            status.recentMovements.map((m, i) => (
              <div className="recent-item" key={i}>
                <span>#{m.dailySerialNo} — <strong>{m.plateNumber}</strong></span>
                <span>{m.status}</span>
              </div>
            ))
          ) : (
            <div style={{ color: '#94a3b8', fontSize: '12px' }}>No vehicles moved today yet.</div>
          )}
        </div>

        {/* Column 2: Fast Vehicle Entry */}
        <div className="col-box">
          <div className="col-title">2. Vehicle Entry</div>
          {error && <div className="alert-msg" role="alert">{error}</div>}
          {status.isFull ? (
            <div style={{ color: '#dc2626', fontWeight: '700', padding: '20px 0' }}>
              PARKING FULL — NO ENTRY ALLOWED
            </div>
          ) : (
            <form onSubmit={handleEntrySubmit}>
              <label htmlFor="plate">Vehicle Number</label>
              <input
                id="plate" required readOnly={busy} type="text"
                value={plate}
                onChange={(e) => handlePlateChange(e.target.value)}
                placeholder="Enter Vehicle Number"
                autoComplete="off"
                autoFocus
              />
              {!isVip && (
                <div>
                  <label htmlFor="vehicle-type">Vehicle Type</label>
                  <select id="vehicle-type" disabled={busy} value={vehicleType} onChange={(e) => setVehicleType(e.target.value)}>
                    <option value="CAR">Car (Rs. 50/hr)</option>
                    <option value="BIKE">Bike (Rs. 30/hr)</option>
                    <option value="BIG">Big Vehicle (Rs. 100/hr)</option>
                  </select>
                </div>
              )}
              <button type="submit" disabled={busy || !plate.trim()} className="btn" style={{ width: '100%' }}>
                Enter Vehicle
              </button>
            </form>
          )}
        </div>

        {/* Column 3: Generated Entry Token + Print */}
        <div className="col-box">
          <div className="col-title">3. Entry Token</div>
          {token ? (
            <div>
              <div className="thermal-slip printable-slip">
                <h3>SMART PARKING</h3>
                <div className="t-sub">GATE ENTRY TOKEN</div>
                <div className="divider"></div>
                <div className="line"><span>DATE:</span><span>{token.entryDate}</span></div>
                <div className="line"><span>SLOT NO:</span><strong>SLOT #{token.slotNumber} ({token.category})</strong></div>
                <div className="line"><span>VEHICLE:</span><strong>{token.plateNumber}</strong></div>
                <div className="line"><span>ENTRY TIME:</span><strong>{token.entryTime}</strong></div>
                <div className="divider"></div>
                <div style={{ textAlign: 'center', fontSize: '10px' }}>
                  Keep slip safe for exit gate.<br />Park inside assigned slot only.
                </div>
              </div>
              <div style={{ textAlign: 'center', marginTop: '10px' }}>
                <button className="btn" onClick={() => window.print()}>Print Token</button>
              </div>
            </div>
          ) : (
            <div style={{ color: '#94a3b8', fontSize: '12px', textAlign: 'center', padding: '30px 0' }}>
              Token appears here for normal vehicles.
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
