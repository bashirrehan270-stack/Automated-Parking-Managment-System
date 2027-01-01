# 🅿️ Automated Smart Parking Management System

[![Codacy grade](https://app.codacy.com/project/badge/Grade/8ba22e6d3aab42d7930fec0a3f40616d)](https://app.codacy.com/gh/bashirrehan270-stack/Automated-Parking-Managment-System/dashboard)　 **Live · Personal Project · Under Active Development**

A web application that connects the entry counter, exit counter and daily reporting for a ten-space parking lot. Operators use a vehicle’s number plate to follow its visit from arrival to payment. Both gates share a live view of the lot.

## 🎬 Full Walkthrough · 84 Seconds

https://github.com/user-attachments/assets/1e84462c-76bb-4b9b-ad39-dee7c578b725

[![Open the live website](https://img.shields.io/badge/Open_the_live_website_%E2%86%97-096B56?style=for-the-badge)](https://automated-parking-managment-system.vercel.app/)

*The video shows the complete workflow without a login. The live application requires an authorised operator account.*

---

## ⭐ Core Features

- **Automatic bay assignment** — The system assigns an available space based on vehicle type and directs recognised VIP vehicles to their reserved bays.
- **Duplicate entry alerts** — If a plate is already in the lot, the system blocks a second entry and alerts the operator by voice.
- **Live parking board** — Both gates can see which bays are free, which vehicles are parked and how long each has been there.
- **Voice guidance** — The entry counter announces the assigned bay. At checkout, the exit counter reads out the parking duration and fee.
- **Billing and receipts** — The system calculates the charge from the recorded arrival time. Once the operator confirms payment, the bay becomes available and a printable QR receipt is ready.
- **Daily and 30-day reports** — Administrators can review vehicle counts by category, close the day and compare revenue across the latest 30 saved reports.

---

## 📂 Repository Guide

- [**Frontend**](Automated-Parking-Managment-System/Frontend) — Operator screens, live parking board, voice announcements and printable receipts.
- [**Backend**](Automated-Parking-Managment-System/Backend) — Sign-in, gate permissions, bay allocation, billing and reporting.
- [**Development and Technical Reflection**](Automated-Parking-Managment-System/Project-Development-and-Technical-Reflection.pdf) — My design decisions, use of AI and lessons from deployment.
- [**Privacy Notice**](Automated-Parking-Managment-System/Smart-Parking-Privacy-Notice.pdf) — What the demo records, who can see it and how long it may remain stored.

---

## 🚀 How to Try the System

1. **Entry Gate** — Sign in with an entry account, enter a fictional plate and select a vehicle type. Note the assigned bay on the entry slip.
2. **Live Slots** — Find the same plate on the board and watch its timer. Try entering it again to see the duplicate alert.
3. **Exit Gate** — Sign in with an exit account and look up the plate. Review the fee, confirm the test payment and print the receipt.
4. **Admin Panel** — Sign in with an admin account and check how the completed visit changed the day’s vehicle count and revenue.

---

**Rehan Bashir** · [GitHub](https://github.com/bashirrehan270-stack) · [LinkedIn](https://www.linkedin.com/in/rehan-bashir-se/)

I designed the workflows, integrated the code, tested the system and managed deployment. ChatGPT and Google AI Mode generated the application code from my instructions.
