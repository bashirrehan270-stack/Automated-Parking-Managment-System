import React, { useState, useEffect } from 'react';
import { apiRequest, speakVoice } from './api';

export default function EntryGate({ operator, setVoiceStatus, onOpenSlots, onLogout }) {
  const [status, setStatus] = useState({ totalSlots: 10, filledSlots: 0, leftSlots: 10, isFull: false, recentMovements: [] });
  const [now, setNow] = useState(new Date());
  const [plate, setPlate] = useState('');
  const [isVip, setIsVip] = useState(false);
  const [vehicleType, setVehicleType] = useState('CAR');
  const [token, setToken] = useState(null);

       const loadEntryStatus = async (announceStartup = false) => {
    try {
      const data = await apiRequest('/entry/status');
      setStatus(data);
      const welcomeKey = `spms_welcomed_${operator.workerId}`;
      if (announceStartup && !sessionStorage.getItem(welcomeKey)) {
        sessionStorage.setItem(welcomeKey, 'true');
        const dateStr = new Date().toLocaleDateString('en-US', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });
        const timeStr = new Date().toLocaleTimeString();
        speakVoice(
          `Welcome ${operator.fullName}. Today is ${dateStr} at ${timeStr}. Currently ${data.filledSlots} slots are filled and ${data.leftSlots} slots are remaining. ${data.lastDaySummary} Proceeding to start today's parking.`,
          setVoiceStatus
        );
      }
    } catch (err) {
      speakVoice(err.message, setVoiceStatus);
    }
  };

  useEffect(() => {
    loadEntryStatus(true);
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, []);

  const handlePlateChange = async (val) => {
    const clean = val.toUpperCase();
    setPlate(clean);
    if (clean.trim().length >= 3) {
      try {
        const res = await apiRequest(`/entry/check-vip?plate=${encodeURIComponent(clean.trim())}`);
        setIsVip(res.isVip);
      } catch {
        setIsVip(false);
      }
    } else {
      setIsVip(false);
    }
  };

  const handleEntrySubmit = async (e) => {
    e.preventDefault();
    if (!plate.trim()) return;

    try {
      const res = await apiRequest('/entry/park', 'POST', {
        plateNumber: plate.trim(),
        vehicleType,
      });

      speakVoice(res.voiceMessage, setVoiceStatus);

      if (res.status === 'NORMAL_PARKED') {
        setToken(res);
      } else if (res.status === 'VIP_PARKED') {
        setToken(null);
      }

      setPlate('');
      setIsVip(false);
      loadEntryStatus(false);
    } catch (err) {
      speakVoice(err.message, setVoiceStatus);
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
          <button className="btn btn-outline" onClick={onOpenSlots}>View Slots</button>
          <button className="btn btn-outline" onClick={onLogout}>Logout</button>
        </div>
      </div>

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
          {status.isFull ? (
            <div style={{ color: '#dc2626', fontWeight: '700', padding: '20px 0' }}>
              PARKING FULL — NO ENTRY ALLOWED
            </div>
          ) : (
            <form onSubmit={handleEntrySubmit}>
              <label>Vehicle Number</label>
              <input
                type="text"
                value={plate}
                onChange={(e) => handlePlateChange(e.target.value)}
                placeholder="Enter Vehicle Number"
                autoComplete="off"
                autoFocus
              />
              {!isVip && (
                <div>
                  <label>Vehicle Type</label>
                  <select value={vehicleType} onChange={(e) => setVehicleType(e.target.value)}>
                    <option value="CAR">Car (Rs. 50/hr)</option>
                    <option value="BIKE">Bike (Rs. 30/hr)</option>
                    <option value="BIG">Big Vehicle (Rs. 100/hr)</option>
                  </select>
                </div>
              )}
              <button type="submit" className="btn" style={{ width: '100%' }}>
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
