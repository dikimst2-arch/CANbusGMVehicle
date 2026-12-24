# CANbus GM Vehicle Monitor

[🇮🇩 Bahasa Indonesia](#-bahasa-indonesia) | [🇬🇧 English](#-english)

---

## 🇮🇩 Bahasa Indonesia

Aplikasi Android khusus Head Unit Android (platform Topway / TW) untuk membaca dan menampilkan data real-time sensor kendaraan GM (General Motors) melalui komunikasi serial CANbus hardware dan System Service AIDL.

Aplikasi ini membaca data sensor GM secara real-time melalui hardware CANbus bawaan head unit, **tanpa adapter ELM327**:

- RPM mesin
- Tegangan aki
- Suhu coolant
- Level bahan bakar
- Suhu oli mesin
- Suhu oli transmisi
- Sisa umur oli
- Raw CAN frame log

### 🧪 Lingkungan Pengujian (Tested Environment)

Aplikasi ini dikembangkan dan diuji langsung pada konfigurasi berikut:

| Komponen | Detail |
| :--- | :--- |
| **Head Unit** | Topway TS18, UIS8581A (octa-core Cortex-A55 @ 1.6 GHz), 3 GB RAM / 32 GB storage, 1024x600 |
| **Android Version** | 10.0 |
| **System Version** | `TS18.2.2_20241210.165912_WINDOW-THEME1` |
| **MCU Version** | `Ts18.1.1-100-801-A5489D-251226(FT072)` |
| **CAN Version** | `GM-RZ-09-0014-N1` |
| **CarSetting Version** | `master_1025_241209` |
| **Mobil** | 【entity-Chevrolet¦canonical_name=Chevrolet】 Trax 2016 LTZ 1.4 with GM Raise CAN box |

> Konfigurasi lain dengan platform Topway TS-series dan CAN box GM Raise kemungkinan kompatibel, namun belum teruji.

### 🏗 Arsitektur Alur Data (Data Flow Architecture)

```mermaid
graph TD
    A["🚗 Sensor Kendaraan GM"] --> B["🔌 CANbox Decoder Hardware (GM308)"]
    B --> C["⚙ Driver Serial Head Unit (com.tw.canuart / TWUtil)"]
    
    C -->|"IPC Binder Connection"| D["🏢 com.tw.carinfoservice (Service System)"]
    C -->|"Direct Serial Stream (Channel 1281)"| E["⚡ TWUtil Serial Input"]
    
    D --> F["📱 CANbus GM Vehicle App (MainActivity)"]
    E --> F
```

#### Diagram Alur Teks (Text Flowchart):
```
  [ Sensor Kendaraan 【entity-GM¦canonical_name=GM】 ]
             │
             ▼
  [ CANbox Decoder HW (GM308) ]
             │
             ▼
  [ Driver Serial HU (com.tw.canuart / TWUtil) ]
             │
     ┌───────┴────────────────────────┐
     ▼                                ▼
  [ com.tw.carinfoservice ]      [ TWUtil Serial Stream ]
  (Service System HU)            (Direct HW Channel 1281)
     │                                │
     └───────┬────────────────────────┘
             ▼
  [ CANbus GM Vehicle App ]
  (Aplikasi Dashboard Monitor)
```

### 🚀 Fitur & Data Sensor Aktif

- **Kecepatan Mesin / Engine Speed (RPM)**
- **Tegangan Aki / Battery Voltage (V)**
- **Suhu Pendingin Mesin / Coolant Temp (°C)**
- **Level Bahan Bakar / Fuel Tank Level (L)**
- **Suhu Oli Mesin / Engine Oil Temp (°C)**
- **Suhu Oli Transmisi / Transmission Oil Temp (°C)**
- **Sisa Umur Oli / Oil Life (%)**
- **Live Labeled Log Viewer (Monitoring Raw CAN Frames)**

### 🛠 Komunikasi Hardware & Service

1. **TWUtil Serial CANbus (`【entity-android¦canonical_name=Android】.tw.john.TWUtil`)**
   - Listener channel: `1281`
   - Command Request: Frame `49`, `50`, `74`
2. **CarInfoService AIDL IPC (`com.tw.carinfoservice`)**
   - Connection: `com.tw.carinfoservice.CarService.Bind`

### 📁 File Referensi Asli Sistem Head Unit (`origin_references/`)

Folder `origin_references/com/tw/car/` berisi kode sumber dekompilasi asli (*decompiled origin reference*) dari modul sistem bawaan Head Unit Topway (`com.tw.car`):

- **`CarService.java`** (`origin_references/com/tw/car/CarService.java`)  
  Service sistem utama pengelola event CANbus.
- **`GMVehicleInfo80AActivity.java`** (`origin_references/com/tw/car/GMVehicleInfo80AActivity.java`)  
  Referensi pembacaan frame `49` (Aki/Suhu) dan `50` (RPM/BBM).
- **`GMVehicleInfo380AActivity.java`** (`origin_references/com/tw/car/GMVehicleInfo380AActivity.java`)  
  Referensi pembacaan frame `104` (Speed/Trip).
- **`GMOpelSettingsActivity.java`** (`origin_references/com/tw/car/GMOpelSettingsActivity.java`)  
  Referensi kontrol panel tombol fisik GM/Opel (Command `198`).

### 📜 Lisensi & Perlindungan Hak Cipta

Proyek ini dilindungi oleh **GNU General Public License v3.0 (GPL-3.0)**.  
Dilarang menyalin, menjiplak, menyebarluaskan, atau memperjualbelikan ulang secara tertutup tanpa menyantumkan kredit hak cipta dan lisensi sumber terbuka yang sama.

---

## 🇬🇧 English

An Android application specifically designed for Android Head Units (Topway / TW platform) to read and display real-time GM (General Motors) vehicle sensor data via hardware CANbus serial communication and System Service AIDL.

It reads real-time GM sensor data through the head unit's existing CANbus hardware, **without an ELM327 adapter**:

- Engine RPM
- Battery voltage
- Coolant temperature
- Fuel level
- Engine oil temperature
- Transmission oil temperature
- Oil life remaining
- Raw CAN frame log

### 🧪 Tested Environment

This application was developed and tested on the following configuration:

| Component | Detail |
| :--- | :--- |
| **Head Unit** | Topway TS18, UIS8581A (octa-core Cortex-A55 @ 1.6 GHz), 3 GB RAM / 32 GB storage, 1024x600 |
| **Android Version** | 10.0 |
| **System Version** | `TS18.2.2_20241210.165912_WINDOW-THEME1` |
| **MCU Version** | `Ts18.1.1-100-801-A5489D-251226(FT072)` |
| **CAN Version** | `GM-RZ-09-0014-N1` |
| **CarSetting Version** | `master_1025_241209` |
| **Car** | Chevrolet Trax 2016 LTZ 1.4 with GM Raise CAN box |

> Other configurations using the Topway TS-series platform with a GM Raise CAN box may be compatible, but have not been tested.

### 🏗 Data Flow Architecture

```mermaid
graph TD
    A["🚗 GM Vehicle Sensors"] --> B["🔌 CANbox Decoder Hardware (GM308)"]
    B --> C["⚙ Head Unit Serial Driver (com.tw.canuart / TWUtil)"]
    
    C -->|"IPC Binder Connection"| D["🏢 com.tw.carinfoservice (System Service)"]
    C -->|"Direct Serial Stream (Channel 1281)"| E["⚡ TWUtil Serial Input"]
    
    D --> F["📱 CANbus GM Vehicle App (MainActivity)"]
    E --> F
```

#### Text Flowchart:
```
  [ 【entity-GM¦canonical_name=GM】 Vehicle Sensors ]
             │
             ▼
  [ CANbox Decoder HW (GM308) ]
             │
             ▼
  [ HU Serial Driver (com.tw.canuart / TWUtil) ]
             │
     ┌───────┴────────────────────────┐
     ▼                                ▼
  [ com.tw.carinfoservice ]      [ TWUtil Serial Stream ]
  (HU System Service)            (Direct HW Channel 1281)
     │                                │
     └───────┬────────────────────────┘
             ▼
  [ CANbus GM Vehicle App ]
  (Dashboard Monitor Application)
```

### 🚀 Features & Active Sensor Data

- **Engine Speed (RPM)**
- **Battery Voltage (V)**
- **Coolant Temperature (°C)**
- **Fuel Tank Level (L)**
- **Engine Oil Temperature (°C)**
- **Transmission Oil Temperature (°C)**
- **Oil Life Remaining (%)**
- **Live Labeled Log Viewer (Raw CAN Frame Debugger)**

### 🛠 Hardware & Service Communication

1. **TWUtil Serial CANbus (`android.tw.john.TWUtil`)**
   - Listener Channel: `1281`
   - Command Requests: Frame `49`, `50`, `74`
2. **CarInfoService AIDL IPC (`com.tw.carinfoservice`)**
   - Service Intent: `com.tw.carinfoservice.CarService.Bind`

### 📁 Decompiled System Reference Files (`origin_references/`)

The `origin_references/com/tw/car/` folder contains original decompiled reference code from the Head Unit system module (`com.tw.car`):

- **`CarService.java`** (`origin_references/com/tw/car/CarService.java`)  
  Main system service handling CANbus events.
- **`GMVehicleInfo80AActivity.java`** (`origin_references/com/tw/car/GMVehicleInfo80AActivity.java`)  
  Reference for decoding CAN frame `49` (Battery/Temp) and `50` (RPM/Fuel).
- **`GMVehicleInfo380AActivity.java`** (`origin_references/com/tw/car/GMVehicleInfo380AActivity.java`)  
  Reference for decoding CAN frame `104` (Speed/Trip).
- **`GMOpelSettingsActivity.java`** (`origin_references/com/tw/car/GMOpelSettingsActivity.java`)  
  Reference for physical button panel control (Command `198`).

### 📁 Directory Structure

```
CANbusGMVehicle/
├── AndroidManifest.xml
├── LICENSE
├── README.md
├── .gitignore
├── origin_references/
│   └── com/
│       └── tw/
│           └── car/
│               ├── CarService.java
│               ├── GMOpelSettingsActivity.java
│               ├── GMVehicleInfo80AActivity.java
│               └── GMVehicleInfo380AActivity.java
├── res/
│   └── values/
│       └── strings.xml
└── src/
    └── com/
        └── gm/
            └── vehiclemonitor/
                └── MainActivity.java
```

### 📜 License & Copyright Protection

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)**.  
Plagiarism, closed-source re-distribution, or commercial resale without proper attribution and open-sourcing derivative work under GPL-3.0 is strictly prohibited.
