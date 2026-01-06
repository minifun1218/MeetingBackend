# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

CGDI Meeting is a Spring Boot-based distributed online meeting system that integrates real-time communication, chat, recording, and invitation features. The system uses LiveKit for WebRTC-based video/audio streaming.

**Tech Stack:**
- Spring Boot 3.2.1 + Java 17
- MySQL (structured data) + MongoDB (chat messages)
- Redis (caching)
- RabbitMQ (message queue)
- LiveKit Server (real-time communication)
- MinIO / Aliyun OSS (file storage)

## Common Development Commands

### Building and Running

```bash
# Compile the project
mvn clean compile

# Run the application (development mode)
mvn spring-boot:run

# Package as JAR
mvn clean package

# Run packaged JAR
java -jar target/CGDIMeeting-0.0.1-SNAPSHOT.jar

# Run tests
mvn test
```

### Running Stress Tests

```bash
# Navigate to stress test directory
cd stress-test

# Install dependencies (first time only)
npm install

# Prepare test data
npm run prepare-data

# Run full stress test suite
npm test

# Run API tests only
npm run test:api

# Run WebSocket tests only
npm run test:websocket

# Run JMeter tests only
npm run test:jmeter

# Quick test (low concurrency, short duration)
npm run test:quick

# Heavy load test (high concurrency, long duration)
npm run test:heavy

# Cleanup test data
npm run cleanup-data

# Validate test data
npm run validate-data

# Monitor system resources during tests
npm run monitor
```

### Database Setup

```bash
# MySQL - Create database and import schema
mysql -u root -p
CREATE DATABASE cgdi_meeting;
USE cgdi_meeting;
source src/main/resources/sql/schema.sql;
source src/main/resources/sql/recording_tables.sql;
source src/main/resources/sql/meeting_invitations_table.sql;

# MongoDB - Chat messages database
# MongoDB collection is auto-created by Spring Data MongoDB
# URI: mongodb://localhost:27017/cgdi_meeting_chat
```

### Infrastructure Services (Docker)

```bash
# Start all required services
docker-compose up -d

# Individual services:
docker run -d --name mysql-cgdi -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=cgdi_meeting mysql:8.0
docker run -d --name mongodb-cgdi -p 27017:27017 mongo:4.4
docker run -d --name redis-cgdi -p 6379:6379 redis:6.2-alpine redis-server --appendonly yes
docker run -d --name rabbitmq-cgdi -p 5672:5672 -p 15672:15672 -e RABBITMQ_DEFAULT_USER=admin -e RABBITMQ_DEFAULT_PASS=admin123 rabbitmq:3.8-management
docker run -d --name minio-cgdi -p 9000:9000 -p 9001:9001 -e MINIO_ROOT_USER=minioadmin -e MINIO_ROOT_PASSWORD=minioadmin minio/minio server /data --console-address ":9001"
```

## Architecture Overview

### Core Module Structure

**Controllers** (`src/main/java/org/cgdi/cgdimeeting/controller/`)
- `MeetingController` - Room creation, joining, ending, invitation management
- `ChatController` - Real-time chat messaging
- `RecordingController` - Recording operations (start/stop/pause/resume) and file management
- `WebhookController` - LiveKit webhook callbacks for recording events
- `MeetingJoinController` - Meeting join flow integration

**Services** (`src/main/java/org/cgdi/cgdimeeting/service/`)
- `MeetingRoomService` - Core meeting room lifecycle management
- `MeetingInvitationService` - Invitation code generation and validation
- `ChatService` - Chat message persistence and retrieval
- `RecordingService` - Recording session management via LiveKit
- `LiveKitTokenService` - JWT token generation for LiveKit room access
- `EventPublishService` / `MessagePublishService` - RabbitMQ event publishing
- `RecordingEventPublisher` - Recording event publishing to message queue
- `FileStorageService` - MinIO/Aliyun OSS file operations

**Configuration** (`src/main/java/org/cgdi/cgdimeeting/config/`)
- `LiveKitConfig` - LiveKit server connection settings
- `RabbitConfig` - RabbitMQ exchanges, queues, and bindings
- `MinioConfig` - MinIO client configuration

### Message Queue Architecture (RabbitMQ)

The system uses three main exchanges:

1. **meeting.events** - Meeting lifecycle events
   - `meeting.events` queue → `ChatMessageListener`
   - Routing: `meeting.*`

2. **recording.exchange** - Recording events
   - `recording.events` queue → `RecordingEventListener`
   - `recording.events.json` queue
   - `recording.events.batch` queue
   - Routing: `recording.events`, `recording.events.json`, `recording.events.batch`

3. **chat.events** - Chat message events
   - `chat.messages` queue → `ChatMessageListener`
   - Routing: `chat.message.*`

All queues have DLQ (Dead Letter Queue) configuration for failed messages.

### LiveKit Integration Flow

1. **Room Creation**: `MeetingRoomService.createRoom()` → LiveKit RoomServiceClient
2. **User Join**: `MeetingRoomService.joinMeeting()` → `LiveKitTokenService.generateAccessToken()` → JWT token for client
3. **Recording**: `RecordingService` → LiveKit Egress API
4. **Webhook**: LiveKit → `WebhookController` → RabbitMQ → async processing

### Data Flow Patterns

**Meeting Join Flow:**
```
Client → POST /api/meetings/join
  → MeetingController.joinMeeting()
  → MeetingRoomService.joinMeeting()
  → LiveKitTokenService (generates JWT)
  → EventPublishService (publishes USER_JOINED event)
  → Returns JWT + LiveKit server URL
```

**Recording Flow:**
```
Client → POST /api/recordings/start
  → RecordingController.startRecording()
  → RecordingService.startRecording()
  → LiveKit Egress API (starts recording)
  → Database (RecordingInfo entity)

LiveKit Recording Complete
  → WebhookController.handleRecordingWebhook()
  → RecordingEventPublisher (RabbitMQ)
  → RecordingEventListener (async processing)
  → FileStorageService (saves to MinIO/OSS)
  → Database (RecordingFile entity)
```

**Chat Message Flow:**
```
Client → POST /api/chat/send
  → ChatController.sendMessage()
  → ChatService (saves to MongoDB)
  → MessagePublishService (RabbitMQ)
  → ChatMessageListener (broadcast to WebSocket subscribers)
```

## Key Configuration Files

- **application.yml** - Database, Redis, RabbitMQ, MinIO, LiveKit settings
- **pom.xml** - Maven dependencies (note: Lombok annotation processor configuration)

## Important Implementation Notes

### Lombok Configuration
The project uses Lombok 1.18.32 with explicit annotation processor configuration in maven-compiler-plugin. Ensure Lombok plugin is installed in your IDE.

### JPA Auto-DDL
`spring.jpa.hibernate.ddl-auto: update` - Tables are auto-created/updated on startup. For production, change to `validate` and use migration scripts.

### RabbitMQ Message Conversion
All RabbitMQ messages use JSON serialization via `Jackson2JsonMessageConverter`. DTOs must be serializable.

### LiveKit Token TTL
Default token TTL is 360000 seconds (100 hours). Adjust in `application.yml`: `livekit.token-ttl`.

### MinIO Configuration
Default bucket: `recordings`. Auto-creation enabled in config. URL expiration: 7200 seconds (2 hours).

### Invitation Codes
- Default expiration: 24 hours
- Default length: 8 characters
- Single-use by default (configurable via `useAccount`)

### Error Handling
- `GlobalExceptionHandler` handles common exceptions
- Custom exceptions: `DuplicateRoomNameException`, `LiveKitException`, `LiveKitRoomCreationException`

## Testing Strategy

### API Testing
- Artillery configuration in `stress-test/meeting-api-test.yml`
- Tests: room creation, join, chat, recording

### Stress Test Suite
Located in `stress-test/` directory:
- `run-stress-test.js` - Main test runner
- `utils/test-data-manager.js` - Test data preparation/cleanup
- `utils/system-monitor.js` - Performance metrics collection
- `websocket-stress-test.js` - WebSocket-specific tests
- `meeting-api-test.yml` - Artillery API test configuration
- Reports generated in `reports/` directory

**Node.js Requirement**: Requires Node.js >= 16.0.0

## Service Dependencies

Before running the application, ensure these services are running:
- MySQL (port 3306)
- MongoDB (port 27017)
- Redis (port 6379)
- RabbitMQ (ports 5672, 15672)
- MinIO (ports 9000, 9001) - Optional, can use Aliyun OSS
- LiveKit Server (default: http://10.0.81.216:7880)

**Note**: The default LiveKit server URL in application.yml is configured for a local/development environment at `http://10.0.81.216:7880`. Update this value for your deployment environment.

## API Endpoints Reference

### Meeting Management
- `POST /api/meetings/rooms` - Create room
- `POST /api/meetings/join` - Join meeting (returns LiveKit token)
- `POST /api/meetings/rooms/{roomName}/end` - End room
- `GET /api/meetings/rooms/my` - Get user's rooms
- `GET /api/meetings/rooms/active` - Get active rooms
- `GET /api/meetings/health` - Health check

### Invitations
- `POST /api/meetings/invitations` - Generate invitation code
- `GET /api/meetings/invitations` - List invitations (sent/received)
- `POST /api/meetings/invitation/accept` - Accept invitation
- `POST /api/meetings/invitation/reject` - Reject invitation
- `POST /api/meetings/invitation/join-by-code` - Join via invitation code

### Recording
- `POST /api/recordings/start` - Start recording
- `POST /api/recordings/stop` - Stop recording
- `POST /api/recordings/pause` - Pause recording
- `POST /api/recordings/resume` - Resume recording
- `GET /api/recordings/{id}` - Get recording details
- `GET /api/recordings/{id}/download` - Generate download URL
- `GET /api/recordings/room/{roomName}` - List recordings by room

### Webhooks
- `POST /api/webhook/livekit/recording` - LiveKit recording events
- `POST /api/webhook/livekit/general` - LiveKit general events
- `GET /api/webhook/health` - Webhook service health check

## Troubleshooting

### Common Issues

1. **LiveKit Connection Failed**
   - Verify `livekit.server-url` in application.yml
   - Check firewall ports (7880, 7881, UDP 50000-60000)
   - Verify API key/secret match LiveKit server config

2. **Database Connection Errors**
   - Ensure MySQL/MongoDB services are running
   - Verify database credentials in application.yml
   - Check JPA dialect: `org.hibernate.dialect.MySQL8Dialect`

3. **RabbitMQ Message Not Consumed**
   - Check RabbitMQ management UI (http://localhost:15672)
   - Verify queue bindings in RabbitConfig
   - Check listener logs for ACK/NACK errors

4. **MinIO File Upload Failed**
   - Verify MinIO service is accessible
   - Check bucket exists: `mc ls local/cgdi-meeting`
   - Verify access credentials in application.yml

### Debug Logging
Enable debug logging for specific packages in application.yml:
```yaml
logging:
  level:
    org.cgdi.cgdimeeting: DEBUG
    org.springframework.amqp: DEBUG
    io.livekit: DEBUG
```
