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
   - Captive Portal: `http://localhost:8080/captive-portal`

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

## 📊 API Endpoints

### Attendance Management
- `GET /api/attendance` - Get attendance records
- `POST /api/attendance` - Record attendance
- `PUT /api/attendance/{id}` - Update attendance record
- `DELETE /api/attendance/{id}` - Delete attendance record
- `POST /api/attendance/export` - Export to Excel

### Session Management
- `POST /api/session/start` - Start a new session
- `GET /api/session/status` - Get current session status
- `POST /api/session/end` - End current session

### Hotspot Control
- `GET /api/hotspot/status` - Get hotspot status
- `POST /api/hotspot/start` - Start hotspot
- `POST /api/hotspot/stop` - Stop hotspot

### Captive Portal
- `GET /captive-portal` - Captive portal page
- `POST /captive-portal/join` - Join session

## 🔐 Security Considerations

- **PIN-based Access**: Sessions are protected with a PIN
- **CORS Configuration**: Configured for specific origins
- **File-based Storage**: Attendance data stored in JSON format
- **Session Validation**: Validates student roster before recording attendance

## 💾 Data Storage

- **Attendance Records**: `flex-attendance.json` - JSON-based attendance records
- **WiFi Configuration**: `flex-wifi.json` - WiFi hotspot configuration
- **Session PIN**: `flex-pin.txt` - Current session PIN

## 🧪 Testing

Run the test suite:

```bash
# Run all tests
./mvnw test

# Run specific test class
./mvnw test -Dtest=FlexApplicationTests
```

## 📈 Performance

- **File-based Storage**: Suitable for small to medium deployments
- **WebSocket**: Real-time updates without polling
- **Scalability**: Consider database migration for larger deployments

## 🔄 Build & Deployment

### Build

```bash
./mvnw clean package
```

### Run as Service

The application can be run as a Windows service or systemd service depending on your platform.

### Docker (Optional)

To containerize the application:

```bash
docker build -t flex-attendance .
docker run -p 8080:8080 flex-attendance
```

## 📝 Development

### Adding Dependencies

Edit `pom.xml` and run:
```bash
./mvnw dependency:tree
```

### Code Style

The project uses Lombok to reduce boilerplate code. Ensure your IDE is configured for Lombok annotation processing.

### Building Locally

```bash
./mvnw clean install -DskipTests
```

## 🐛 Troubleshooting

| Issue | Solution |
|-------|----------|
| Port 8080 already in use | Change port in `application.properties`: `server.port=8081` |
| JSON file not found | Ensure files are in the working directory or set proper file paths |
| Hotspot scripts fail | Run PowerShell as Administrator |
| WebSocket connection fails | Check firewall settings and CORS configuration |

## 📚 Documentation

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [Apache POI Guide](https://poi.apache.org/components/spreadsheet/)
- [WebSocket Protocol](https://tools.ietf.org/html/rfc6455)

## 🤝 Contributing

Contributions are welcome! Please:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 👥 Authors

- **Your Name** - *Initial work* - [Your GitHub](https://github.com/yourusername)

## 📞 Support

For issues and questions:
- Open an issue on [GitHub Issues](https://github.com/yourusername/flex-attendance/issues)
- Contact: your-email@example.com

## 🙏 Acknowledgments

- Spring Boot team for the excellent framework
- Apache POI for Excel export capabilities
- University community for feature feedback

---

**Last Updated**: 2024
**Version**: 1.0.0
