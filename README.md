# Flex Attendance System

A modern, automated attendance tracking system for university classrooms built with Spring Boot. The system provides real-time attendance management through a captive portal interface with WiFi hotspot integration and supports both student and teacher workflows.

## 📋 Features

- **Real-time Attendance Tracking**: Automatic session management and attendance recording
- **Captive Portal Integration**: WiFi-based student check-in system
- **Hotspot Management**: WiFi hotspot control via PowerShell scripts
- **Dual Interface**: Separate student and teacher portals
- **WebSocket Support**: Real-time updates and communication
- **Excel Export**: Generate attendance reports in Excel format
- **PIN-based Access**: Secure attendance sessions with PIN authentication
- **Session Management**: Time-based session states and status tracking

## 🛠️ Tech Stack

- **Backend**: Spring Boot 3.2.0
- **Java Version**: Java 17
- **Build Tool**: Maven
- **Frontend**: HTML5 with WebSocket support
- **Export**: Apache POI 5.2.3 (Excel support)
- **Architecture**: REST API + WebSocket architecture

## 📦 Project Structure

```
flex/
├── src/
│   ├── main/
│   │   ├── java/com/flex/
│   │   │   ├── FlexApplication.java           # Main Spring Boot application
│   │   │   ├── config/
│   │   │   │   └── CorsConfig.java            # CORS configuration
│   │   │   ├── controller/
│   │   │   │   ├── AttendanceController.java  # Attendance endpoints
│   │   │   │   ├── CaptivePortalController.java # Captive portal logic
│   │   │   │   ├── HotspotController.java     # Hotspot management
│   │   │   │   └── PageController.java        # UI page routes
│   │   │   ├── model/
│   │   │   │   ├── AttendanceRecord.java
│   │   │   │   ├── Student.java
│   │   │   │   ├── HotspotStatus.java
│   │   │   │   └── ...                        # Other DTOs and models
│   │   │   ├── service/
│   │   │   │   ├── AttendanceFileService.java    # File-based attendance storage
│   │   │   │   ├── ExcelExportService.java       # Excel report generation
│   │   │   │   ├── HotspotService.java           # Hotspot operations
│   │   │   │   ├── SessionService.java           # Session management
│   │   │   │   └── RosterLoader.java             # Student roster loading
│   │   │   └── websocket/
│   │   │       └── WebSocketConfig.java      # WebSocket configuration
│   │   └── resources/
│   │       ├── application.properties         # Application configuration
│   │       └── static/
│   │           ├── student.html               # Student interface
│   │           └── teacher.html               # Teacher interface
│   └── test/
│       └── java/com/flex/
│           └── FlexApplicationTests.java
├── scripts/
│   ├── startHotspot.ps1                      # PowerShell: Start WiFi hotspot
│   ├── stopHotspot.ps1                       # PowerShell: Stop WiFi hotspot
│   └── getHotspotStatus.ps1                  # PowerShell: Check hotspot status
├── flex-attendance.json                      # Attendance records storage
├── flex-wifi.json                            # WiFi configuration
├── flex-pin.txt                              # Session PIN storage
├── pom.xml                                   # Maven configuration
└── mvnw, mvnw.cmd                           # Maven wrapper scripts
```

## 🚀 Getting Started

### Prerequisites

- **Java 17** or higher
- **Maven 3.6+** (or use included Maven wrapper)
- **Windows 10/11** (for hotspot PowerShell scripts)
- **Administrator privileges** (for hotspot control)

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/flex-attendance.git
   cd flex
   ```

2. **Build the project**
   ```bash
   # Using Maven wrapper
   ./mvnw clean install
   
   # Or with system Maven
   mvn clean install
   ```

3. **Run the application**
   ```bash
   # Using Maven
   ./mvnw spring-boot:run
   
   # Or run the JAR directly
   java -jar target/flex-1.0.0.jar
   ```

4. **Access the application**
   - Student Portal: `http://localhost:8080/student`
   - Teacher Portal: `http://localhost:8080/teacher`

## ⚙️ Configuration

### application.properties

The application can be configured via `src/main/resources/application.properties`:

```properties
spring.application.name=flex
server.port=8080
spring.web.resources.static-locations=classpath:/static/
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

### Hotspot Management (Windows)

Manage WiFi hotspot using PowerShell scripts in the `scripts/` directory:

```bash
# Start hotspot
.\scripts\startHotspot.ps1

# Stop hotspot
.\scripts\stopHotspot.ps1

# Check hotspot status
.\scripts\getHotspotStatus.ps1
```

