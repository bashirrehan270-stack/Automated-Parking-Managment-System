import React, { useState, useEffect, useRef } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { apiRequest, speakVoice } from './api';

// ========================================================
// PAGE 3: EXIT GATE COUNTER (SILENT OPEN + AUTO-RESET FIX)
// ========================================================
export function ExitGate({ operator, setVoiceStatus, onOpenSlots, onLogout }) {
  const [plate, setPlate] = useState('');
  const [pendingBill, setPendingBill] = useState(null);
  const [paidText, setPaidText] = useState('');
  const [finalReceipt, setFinalReceipt] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const inFlight = useRef(false);
  const exitInputRef = useRef(null);

  // Silent startup on Exit Gate (Voice Agent stays silent when page opens)
  useEffect(() => {
    if (setVoiceStatus) setVoiceStatus('Standby (Silent Exit Terminal)');
    if (exitInputRef.current) exitInputRef.current.focus();
  }, [setVoiceStatus]);

  const handleLookup = async (e) => {
    e.preventDefault();
    if (!plate.trim() || inFlight.current) return;
    setPendingBill(null);
    setPaidText('');
    setFinalReceipt(null);

    inFlight.current = true;
    setBusy(true);
    setError('');
    try {
      const res = await apiRequest('/exit/lookup', 'POST', { plateNumber: plate.trim() });
      speakVoice(res.voiceMessage, setVoiceStatus);

      if (res.status === 'VIP_EXITED') {
        setFinalReceipt(res.receipt);
        setPendingBill(null);
        setPaidText('');
        setPlate('');
      } else if (res.status === 'PAYMENT_REQUIRED') {
        setPendingBill(res);
        setPaidText('');
        setFinalReceipt(null);
      } else {
        setError(res.voiceMessage || 'Vehicle not found.');
      }
    } catch (err) {
      setError(err.message);
      speakVoice(err.message, setVoiceStatus);
    } finally {
      inFlight.current = false;
      setBusy(false);
    }
  };

  const handleConfirmPaid = async (e) => {
    e.preventDefault();
    if (paidText.trim().toUpperCase() !== 'PAID' || !pendingBill || inFlight.current) return;

    inFlight.current = true;
    setBusy(true);
    setError('');
    try {
      const res = await apiRequest('/exit/confirm-paid', 'POST', {
        plateNumber: pendingBill.plateNumber,
      });

      speakVoice(res.voiceMessage, setVoiceStatus);
      if (!res.receipt) throw new Error('No receipt returned. Check slot status.');
      setFinalReceipt(res.receipt);

      // Immediately clear and hide payment section so operator is ready for next vehicle
      setPendingBill(null);
      setPaidText('');
      setPlate('');
      if (exitInputRef.current) exitInputRef.current.focus();
    } catch (err) {
      setError(err.message);
      speakVoice(err.message, setVoiceStatus);
    } finally {
      inFlight.current = false;
      setBusy(false);
    }
  };

  const handlePrintAndReset = () => {
    window.print();
    // Locked Fix: Ensure payment prompt & PAID input are completely cleared on print click
    setPendingBill(null);
    setPaidText('');
    setPlate('');
    if (exitInputRef.current) exitInputRef.current.focus();
  };

  const formatTime = (isoStr) => {
    if (!isoStr) return '';
    return new Date(isoStr).toLocaleTimeString();
  };

  return (
    <div className="page-wrap">
      <div className="top-status">
        <div><strong>Exit Gate Counter</strong></div>
        <div>
          <strong style={{ marginRight: '12px' }}>Operator: {operator.fullName}</strong>
          <button className="btn btn-outline" disabled={busy} onClick={onOpenSlots}>View Slots</button>
          <button className="btn btn-outline" disabled={busy} onClick={onLogout}>Logout</button>
        </div>
      </div>

      <div className="exit-cols" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '24px' }}>
        {/* Left Panel: Lookup & Conditional Payment Prompt */}
        <div className="col-box">
          <div className="col-title">Exit Vehicle Lookup</div>
          {error && <div className="alert-msg" role="alert">{error}</div>}
          <form onSubmit={handleLookup}>
            <label htmlFor="exit-plate">Enter Exiting Vehicle Number</label>
            <input
              id="exit-plate" readOnly={busy} required ref={exitInputRef}
              type="text"
              value={plate}
              onChange={(e) => {
                setPlate(e.target.value.toUpperCase());
                setPendingBill(null);
                setPaidText('');
                setFinalReceipt(null);
                setError('');
              }}
              placeholder="Enter Vehicle Number"
              autoComplete="off"
            />
            <button type="submit" disabled={busy || !plate.trim()} className="btn">Check Vehicle</button>
          </form>

          {pendingBill && (
            <form onSubmit={handleConfirmPaid} style={{ marginTop: '18px', borderTop: '1px solid #e2e8f0', paddingTop: '14px' }}>
              <p style={{ marginBottom: '10px', fontWeight: '600' }}>
                Slot #{pendingBill.slotNumber} | Duration: {pendingBill.durationMinutes} min | Rate: Rs.{pendingBill.hourlyRate}/hr | Total Bill: Rs.{pendingBill.totalBill}
              </p>
              <label htmlFor="paid">Paid? (Type PAID to confirm)</label>
              <input
                type="text"
                id="paid" readOnly={busy} value={paidText}
                onChange={(e) => setPaidText(e.target.value.toUpperCase())}
                placeholder="Type PAID"
                autoComplete="off"
                autoFocus
              />
              <button type="submit" disabled={busy || paidText.trim() !== 'PAID'} className="btn">Confirm Paid & Generate Bill</button>
            </form>
          )}
        </div>

        {/* Right Panel: Authentic 80mm POS Receipt + Real Scannable QR Code */}
        <div className="col-box">
          <div className="col-title">Final Exit Receipt</div>
          {finalReceipt ? (
            <div>
              <div className="thermal-slip printable-slip">
                <h3>SMART PARKING</h3>
                <div className="t-sub">
                  {finalReceipt.paymentStatus === 'VIP CARD' ? 'VIP CARD EXIT RECEIPT' : 'OFFICIAL POS TAX RECEIPT'}
                </div>
                <div className="divider"></div>
                <div className="line"><span>RECEIPT NO:</span><strong>{finalReceipt.receiptNo}</strong></div>
                <div className="line"><span>DATE:</span><span>{finalReceipt.receiptDate || finalReceipt.exitTime?.slice(0, 10)}</span></div>
                <div className="line"><span>SLOT NO:</span><strong>SLOT #{finalReceipt.slotNumber} ({finalReceipt.vehicleType})</strong></div>
                <div className="line"><span>VEHICLE:</span><strong>{finalReceipt.plateNumber}</strong></div>
                <div className="line"><span>ENTRY TIME:</span><span>{formatTime(finalReceipt.entryTime)}</span></div>
                <div className="line"><span>EXIT TIME:</span><span>{formatTime(finalReceipt.exitTime)}</span></div>
                <div className="line"><span>DURATION:</span><strong>{finalReceipt.durationMinutes} min</strong></div>
                <div className="line"><span>RATE:</span><span>Rs. {finalReceipt.hourlyRate} / hr</span></div>
                <div className="divider"></div>
                <div className="total-line"><span>TOTAL PAID:</span><span>Rs. {finalReceipt.totalPaid}</span></div>
                <div className="divider"></div>
                <div className="qr-holder">
                  <QRCodeSVG
                    value={`RECEIPT:${finalReceipt.receiptNo} | PLATE:${finalReceipt.plateNumber} | SLOT:${finalReceipt.slotNumber} | PAID:Rs.${finalReceipt.totalPaid} | STATUS:${finalReceipt.paymentStatus}`}
                    size={128} marginSize={4}
                  />
                </div>
                <div style={{ textAlign: 'center', fontSize: '10px', marginTop: '4px' }}>
                  Scan QR for receipt details<br />Thank you! Drive safely.
                </div>
              </div>
              <div style={{ textAlign: 'center', marginTop: '10px' }}>
                <button className="btn" onClick={handlePrintAndReset}>Print Bill</button>
              </div>
            </div>
          ) : (
            <div style={{ color: '#94a3b8', fontSize: '12px', textAlign: 'center', padding: '30px 0' }}>
              Final receipt appears here after payment.
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

// ========================================================
// PAGE 4: LIVE VIEW SLOTS (READ-ONLY GREEN & RED CARDS)
// ========================================================
export function ViewSlots({ onBack }) {
  const [slots, setSlots] = useState([]);
  const [nowMs, setNowMs] = useState(Date.now());

  const [error, setError] = useState('');
  useEffect(() => {
    let active = true;
    let refresh;
    const load = async () => {
      try {
        const data = await apiRequest('/slots');
        if (active) {
          setSlots(data);
          setError('');
        }
      } catch (err) {
        if (active) setError('Slot update failed. ' + err.message);
      } finally {
        if (active) refresh = setTimeout(load, 5000);
      }
    };
    load();
    const timer = setInterval(() => setNowMs(Date.now()), 1000);
    return () => {
      active = false;
      clearTimeout(refresh);
      clearInterval(timer);
    };
  }, []);

  const formatTimer = (entryIso) => {
    if (!entryIso) return '00:00:00';
    const diff = Math.max(0, Math.floor((nowMs - new Date(entryIso).getTime()) / 1000));
    const h = String(Math.floor(diff / 3600)).padStart(2, '0');
    const m = String(Math.floor((diff % 3600) / 60)).padStart(2, '0');
    const s = String(diff % 60).padStart(2, '0');
    return `${h}:${m}:${s}`;
  };

  return (
    <div className="page-wrap">
      <div className="top-status">
        <div><strong>Live 10-Slot Status</strong></div>
        <button className="btn btn-outline" onClick={onBack}>Back to Counter</button>
      </div>

      {error && <div role="alert" className="alert-msg">{error}</div>}
      <div className="slots-grid">
        {slots.map((s) => (
          <div key={s.slotNumber} className={`slot-card ${s.occupied ? 'busy' : 'free'}`}>
            <div style={{ fontWeight: '700', fontSize: '15px' }}>Slot #{s.slotNumber}</div>
            <div style={{ margin: '6px 0', fontWeight: '700' }}>{s.plateNumber}</div>
            <div style={{ fontFamily: 'monospace', fontSize: '13px' }}>{formatTimer(s.entryTime)}</div>
          </div>
        ))}
      </div>
    </div>
  );
}

