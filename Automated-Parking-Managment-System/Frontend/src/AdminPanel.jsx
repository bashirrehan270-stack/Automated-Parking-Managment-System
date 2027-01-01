import React, { useState, useEffect } from 'react';
import { apiRequest, speakVoice } from './api';

export default function AdminPanel({ setVoiceStatus, onLogout, onShutdown }) {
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
      onShutdown();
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
                masterData.dailyReports.map((r) => (
                  <tr key={r.reportDate}>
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
