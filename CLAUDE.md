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
- LiveKit Egress (recording)
- MinIO / Aliyun OSS (file storage)
- Angular (frontend in `front/` directory)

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

### Running Infrastructure Services

```bash
# Start all services using docker-compose
docker-compose up -d

# View logs
docker-compose logs -f

# Stop services
docker-compose down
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
- `RecordingService` - Recording metadata management and file operations
- `LiveKitEgressService` - Direct integration with LiveKit Egress API for recording control
- `LiveKitTokenService` - JWT token generation for LiveKit room access
- `EventPublishService` / `MessagePublishService` - RabbitMQ event publishing
- `RecordingEventPublisher` - Recording event publishing to message queue
- `FileStorageService` - MinIO/Aliyun OSS file operations

**Configuration** (`src/main/java/org/cgdi/cgdimeeting/config/`)
- `LiveKitConfig` - LiveKit server connection settings
- `RabbitConfig` - RabbitMQ exchanges, queues, and bindings
- `MinioConfig` - MinIO client configuration
- `GlobalExceptionHandler` - Centralized exception handling

### Message Queue Architecture (RabbitMQ)

The system uses three main topic exchanges:

1. **meeting.events** - Meeting lifecycle events
   - `meeting.events` queue → `ChatMessageListener`
   - Routing: `meeting.*`
   - DLQ: `meeting.events.dlq`

2. **recording.exchange** - Recording events
   - `recording.events` queue → `RecordingEventListener`
   - `recording.events.json` queue
   - `recording.events.batch` queue
   - Routing patterns: `recording.#`, `recording.events`, `recording.events.json`, `recording.events.batch`
   - DLQ: `recording.events.dlq`

3. **chat.events** - Chat message events
   - `chat.messages` queue → `ChatMessageListener`
   - Routing: `chat.message.*`
   - DLQ: `chat.messages.dlq`

**RabbitMQ Features:**
- JSON serialization via `Jackson2JsonMessageConverter`
- Retry template: 3 attempts with exponential backoff (1s → 2s → 4s → max 10s)
- Concurrent consumers: 1-5 with prefetch count of 10
- Manual ACK mode for reliable message delivery
- All queues have DLQ (Dead Letter Queue) for failed messages

### LiveKit Integration Flow

**Architecture Components:**
- `LiveKit Server` - Handles WebRTC connections and room management
- `LiveKit Egress` - Separate service for recording/composition
- Application communicates with both via REST APIs

**Key Flows:**

1. **Room Creation**:
   - `MeetingRoomService.createRoom()` → LiveKit RoomServiceClient.createRoom()
   - Stores room metadata in MySQL

2. **User Join**:
   - `MeetingRoomService.joinMeeting()` → Validates room
   - `LiveKitTokenService.generateAccessToken()` → Generates JWT with permissions
   - Returns JWT + LiveKit server URL to client
   - Client connects directly to LiveKit with JWT

3. **Recording Start**:
   - `RecordingController.startRecording()` → `LiveKitEgressService.startRecording()`
   - Calls LiveKit Egress API to start recording
   - Stores metadata in `RecordingInfo` table
   - Recording runs independently in LiveKit Egress service

4. **Recording Webhook**:
   - LiveKit Egress → `WebhookController.handleRecordingWebhook()`
   - Events published to RabbitMQ
   - `RecordingEventListener` processes async
   - Downloads file from LiveKit Egress temporary storage
   - Uploads to MinIO/OSS via `FileStorageService`
   - Creates `RecordingFile` record

5. **Recording File Access**:
   - `RecordingService.getRecordingDownloadUrl()` → Generates presigned MinIO URL
   - Direct browser-to-MinIO download (no proxy through application)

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

**Recording Start Flow:**
```
Client → POST /api/recordings/start
  → RecordingController.startRecording()
  → LiveKitEgressService.startRecording()
  → LiveKit Egress API (starts independent recording)
  → Database (RecordingInfo entity)
  → Returns recording ID
```

**Recording Complete Flow:**
```
LiveKit Egress Recording Complete
  → WebhookController.handleRecordingWebhook()
  → RecordingEventPublisher (RabbitMQ)
  → RecordingEventListener (async processing)
  → FileStorageService (downloads from Egress, uploads to MinIO/OSS)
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

### Database Schema

**MySQL Tables:**
- `meeting_rooms` - Room metadata (name, status, created_by, etc.)
- `meeting_invitations` - Invitation codes and status
- `recording_info` - Recording session metadata (room_name, status, start_time)
- `recording_status` - Recording status constants (STARTED, STOPPED, etc.)
- `recording_files` - Recording file metadata (path, size, duration)
- `users` - User accounts

**MongoDB Collections:**
- `chatMessage` - Chat messages (auto-created by Spring Data MongoDB)

### Entity Relationships

**Recording Flow:**
- `RecordingInfo` (session) → multiple `RecordingFile` (actual files)
- One recording session can generate multiple files (video, audio only, etc.)
- Files are stored in MinIO/OSS with presigned URL access

**Meeting Flow:**
- `MeetingRoom` → multiple `MeetingInvitation`
- `MeetingRoom` → multiple `RecordingInfo`

## Key Configuration Files

- **application.yml** - Database, Redis, RabbitMQ, MinIO, LiveKit settings
- **pom.xml** - Maven dependencies (note: Lombok annotation processor configuration)
- **docker-compose.yml** - LiveKit infrastructure services (Redis, RabbitMQ, MinIO, LiveKit Server, LiveKit Egress)

**LiveKit External Config Files:**
- `C:/Users/Administrator/livekit.yaml` - LiveKit Server configuration (mounted in container)
- `C:/Users/Administrator/egress.yaml` - LiveKit Egress configuration (mounted in container)

## Important Implementation Notes

### Lombok Configuration
The project uses Lombok 1.18.32 with explicit annotation processor configuration in maven-compiler-plugin. Ensure Lombok plugin is installed in your IDE.

### JPA Auto-DDL
`spring.jpa.hibernate.ddl-auto: update` - Tables are auto-created/updated on startup. For production, change to `validate` and use migration scripts.

### RabbitMQ Message Conversion
All RabbitMQ messages use JSON serialization via `Jackson2JsonMessageConverter`. DTOs must be serializable.

### LiveKit Token TTL
Default token TTL is 360000 seconds (100 hours). Adjust in `application.yml`: `livekit.token-ttl`.

### LiveKit Configuration
- Server URL: `http://10.0.81.216:7880` (update for your environment)
- UDP Port Range: 7882-7999 (mapped in docker-compose)
- Requires both TCP (7880/7881) and UDP ports for WebRTC

### MinIO Configuration
- Default bucket: `livekit-recordings`
- Auto-creation enabled in config
- URL expiration: 7200 seconds (2 hours)
- Path prefix: `meetings/recordings/`
- Console: http://10.0.81.216:9090

### Invitation Codes
- Default expiration: 24 hours
- Default length: 8 characters
- Single-use by default (configurable via `useAccount`)

### Error Handling
- `GlobalExceptionHandler` handles common exceptions
- Custom exceptions: `DuplicateRoomNameException`, `LiveKitException`, `LiveKitRoomCreationException`
- RabbitMQ messages that fail processing go to DLQ for manual inspection

### Docker Compose Network
All services run on `livekit-net` bridge network. Services can communicate using container names as hostnames.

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
- MinIO (ports 9000, 9090) - Optional, can use Aliyun OSS
- LiveKit Server (default: http://10.0.81.216:7880)
- LiveKit Egress - For recording functionality

All except MySQL and MongoDB can be started with `docker-compose up -d`.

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
- `GET /api/recordings/{id}/download` - Generate download URL (presigned MinIO URL)
- `GET /api/recordings/room/{roomName}` - List recordings by room

### Webhooks
- `POST /api/webhook/livekit/recording` - LiveKit recording events
- `POST /api/webhook/livekit/general` - LiveKit general events
- `GET /api/webhook/health` - Webhook service health check

## Troubleshooting

### Common Issues

1. **LiveKit Connection Failed**
   - Verify `livekit.server-url` in application.yml
   - Check firewall ports (7880, 7881, UDP 7882-7999)
   - Verify API key/secret match LiveKit server config
   - Ensure LiveKit Server and Redis are running

2. **Recording Not Starting**
   - Verify LiveKit Egress service is running: `docker ps | grep egress`
   - Check egress configuration file: `C:/Users/Administrator/egress.yaml`
   - Ensure room exists and is active
   - Check LiveKit Egress logs: `docker-compose logs livekit-egress`

3. **Database Connection Errors**
   - Ensure MySQL/MongoDB services are running
   - Verify database credentials in application.yml
   - Check JPA dialect: `org.hibernate.dialect.MySQL8Dialect`

4. **RabbitMQ Message Not Consumed**
   - Check RabbitMQ management UI (http://10.0.81.216:15672, admin/Admin!123)
   - Verify queue bindings in RabbitConfig
   - Check listener logs for ACK/NACK errors
   - Inspect DLQ for failed messages

5. **MinIO File Upload Failed**
   - Verify MinIO service is accessible
   - Check bucket exists: `mc ls local/livekit-recordings`
   - Verify access credentials in application.yml
   - Check console at http://10.0.81.216:9090

6. **No Audio/Video in Meeting**
   - Ensure UDP ports 7882-7999 are open (mapped in docker-compose)
   - Check firewall allows WebRTC traffic
   - Verify client has camera/microphone permissions
   - Check LiveKit server logs for connection errors

### Debug Logging
Enable debug logging for specific packages in application.yml:
```yaml
logging:
  level:
    org.cgdi.cgdimeeting: DEBUG
    org.springframework.amqp: DEBUG
    io.livekit: DEBUG
```

### Useful Docker Commands

```bash
# View all service logs
docker-compose logs -f

# View specific service logs
docker-compose logs -f livekit
docker-compose logs -f livekit-egress

# Restart a specific service
docker-compose restart livekit

# Execute command in container
docker-compose exec livekit /bin/sh

# Check container status
docker-compose ps
```

## Development Workflow

When adding new features:

1. **Create Entity** (if needed) in `entity/` package
2. **Create Repository** interface in `repository/` package
3. **Create DTOs** in `dto/` package for API requests/responses
4. **Create Service** in `service/` package with business logic
5. **Create Controller** in `controller/` package for REST endpoints
6. **Update RabbitConfig** if adding new message queues
7. **Test** with stress test suite in `stress-test/`

When working with LiveKit:
- Test room operations with LiveKit Server first
- For recording, test via `LiveKitEgressService` directly
- Check webhook delivery via `WebhookController`
- Verify file uploads to MinIO
- Test download URLs are accessible
