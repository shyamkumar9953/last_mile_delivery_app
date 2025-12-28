# System Architecture Documentation

## Overview
This document provides detailed architecture documentation for the Last-Mile Delivery Confirmation System.

## Architecture Type: 3-Tier Architecture

### Tier 1: Presentation Layer (Mobile Application)

**Technology Stack**:
- Language: Kotlin
- Framework: Android SDK
- UI: Material Design Components
- Networking: Retrofit 2.9.0 + OkHttp 4.11.0
- Async: Kotlin Coroutines

**Responsibilities**:
- User interface rendering
- Input validation (client-side)
- HTTP request construction
- Response parsing and display
- User feedback (toasts, dialogs)

**Components**:
1. **MainActivity**: Primary activity hosting the delivery confirmation form
2. **ApiService**: Retrofit interface defining API endpoints
3. **RetrofitClient**: Singleton providing configured HTTP client
4. **Data Models**: Request/Response POJOs

**Communication**:
- Communicates with Application Tier via REST API over HTTP
- Uses JSON for data serialization
- Implements retry logic and timeout handling

---

### Tier 2: Application Layer (Backend API)

**Technology Stack**:
- Runtime: Node.js (v16+)
- Framework: Express.js 4.18.2
- Database Driver: mysql2 (promise-based)
- Environment: dotenv for configuration

**Responsibilities**:
- Business logic execution
- Request validation (server-side)
- OTP verification algorithm
- Transaction management
- Logging and monitoring
- Error handling and response formatting

**Components**:

1. **server.js**: Application entry point
   - Initializes Express app
   - Configures middleware
   - Defines route handlers
   - Starts HTTP server

2. **Routes** (`routes/deliveryRoutes.js`):
   - POST `/api/delivery/confirm`: Delivery confirmation endpoint
   - GET `/api/delivery/:shipment_id`: Shipment lookup
   - GET `/api/delivery`: List all shipments

3. **Controllers** (`controllers/deliveryController.js`):
   - `confirmDelivery()`: Core business logic
     - Validates input
     - Begins database transaction
     - Verifies shipment exists
     - Checks current status
     - Validates OTP
     - Updates delivery status
     - Commits transaction
   - `getShipment()`: Retrieves single shipment
   - `getAllShipments()`: Lists all shipments

4. **Middleware**:
   - `logger.js`: Request/response logging
   - `errorHandler.js`: Centralized error handling
   - `cors`: Cross-origin resource sharing
   - `body-parser`: JSON/URL-encoded parsing

**Business Logic Flow**:
```
Request → Validation → Transaction Start → Lock Row → 
Verify Shipment → Check Status → Validate OTP → 
Update Record → Commit → Response
```

**Error Handling**:
- Rollback transactions on failure
- Return appropriate HTTP status codes
- Log errors with stack traces (dev mode)
- Generic error messages (production)

---

### Tier 3: Data Layer (Database)

**Technology Stack**:
- DBMS: MySQL 8.0+
- Storage Engine: InnoDB (ACID compliance)
- Character Set: utf8mb4 (Unicode support)

**Schema Design**:

```sql
CREATE TABLE shipments (
    id INT PRIMARY KEY AUTO_INCREMENT,
    shipment_id VARCHAR(50) UNIQUE NOT NULL,
    customer_name VARCHAR(100) NOT NULL,
    otp_code VARCHAR(6) NOT NULL,
    status ENUM('Pending', 'In-Transit', 'Delivered'),
    delivered_at TIMESTAMP NULL,
    delivered_by VARCHAR(100) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_shipment_id (shipment_id),
    INDEX idx_status (status),
    INDEX idx_otp_code (otp_code)
);
```

**Data Integrity**:
1. **Primary Key**: Auto-incrementing `id`
2. **Unique Constraint**: `shipment_id` prevents duplicates
3. **NOT NULL Constraints**: Enforce required fields
4. **ENUM Type**: Restricts status to valid values
5. **Foreign Keys**: Not needed (single table design)

**Indexing Strategy**:
- `idx_shipment_id`: Fast lookups by public ID
- `idx_status`: Filter by delivery status
- `idx_otp_code`: Quick OTP verification

**Transaction Support**:
- InnoDB engine provides ACID compliance
- Row-level locking with `FOR UPDATE`
- Prevents concurrent delivery confirmations

**Backup & Recovery**:
- Timestamp fields enable audit trails
- Soft deletes possible (add `deleted_at` field)
- Point-in-time recovery with binary logs

---

## Data Flow Diagram

### Successful Delivery Confirmation

```
┌─────────────┐
│ Android App │
└──────┬──────┘
       │ 1. User enters:
       │    - Shipment ID: SHP001
       │    - OTP: 123456
       │    - Agent: John Agent
       │
       ▼
┌──────────────────┐
│ POST /api/delivery/confirm │
│ {                          │
│   "shipment_id": "SHP001", │
│   "otp_code": "123456",    │
│   "delivered_by": "John Agent" │
│ }                          │
└──────┬───────────┘
       │ 2. Express receives request
       │
       ▼
┌──────────────────┐
│ Validation Layer │
│ - Check all fields present │
│ - Validate formats         │
└──────┬───────────┘
       │ 3. All valid
       │
       ▼
┌──────────────────────┐
│ Database Transaction │
└──────┬───────────────┘
       │ 4. BEGIN TRANSACTION
       │
       ▼
┌────────────────────────────┐
│ SELECT * FROM shipments    │
│ WHERE shipment_id='SHP001' │
│ FOR UPDATE                 │
└──────┬─────────────────────┘
       │ 5. Row locked, data returned
       │
       ▼
┌──────────────────────┐
│ Business Logic       │
│ - Exists? ✓          │
│ - Already delivered? ✗ │
│ - OTP match? ✓       │
└──────┬───────────────┘
       │ 6. All checks pass
       │
       ▼
┌────────────────────────────────┐
│ UPDATE shipments               │
│ SET status='Delivered',        │
│     delivered_at=NOW(),        │
│     delivered_by='John Agent'  │
│ WHERE shipment_id='SHP001'     │
└──────┬─────────────────────────┘
       │ 7. Record updated
       │
       ▼
┌──────────────────────┐
│ COMMIT TRANSACTION   │
└──────┬───────────────┘
       │ 8. Changes persisted
       │
       ▼
┌──────────────────────┐
│ HTTP Response 200    │
│ {                    │
│   "success": true,   │
│   "message": "Delivery confirmed", │
│   "data": {...}      │
│ }                    │
└──────┬───────────────┘
       │
       ▼
┌──────────────────────┐
│ Android App          │
│ - Parse response     │
│ - Show success dialog│
│ - Clear form         │
└──────────────────────┘
```

### Error Case: Invalid OTP

```
[Same flow until business logic check]
       │
       ▼
┌──────────────────────┐
│ Business Logic       │
│ - Exists? ✓          │
│ - Already delivered? ✗ │
│ - OTP match? ✗       │ <-- OTP doesn't match
└──────┬───────────────┘
       │ 
       ▼
┌──────────────────────┐
│ ROLLBACK TRANSACTION │
└──────┬───────────────┘
       │
       ▼
┌──────────────────────┐
│ HTTP Response 401    │
│ {                    │
│   "success": false,  │
│   "message": "Invalid OTP code" │
│ }                    │
└──────┬───────────────┘
       │
       ▼
┌──────────────────────┐
│ Android App          │
│ - Parse error        │
│ - Show toast message │
│ - Keep form filled   │
└──────────────────────┘
```

---

## Security Architecture

### Authentication
- No user authentication (delivery agent system)
- OTP serves as shipment-level authentication
- Can be extended with JWT tokens for agent login

### Authorization
- API is currently open (no API keys)
- Production should implement:
  - API key authentication
  - Rate limiting (express-rate-limit)
  - IP whitelisting

### Data Protection
1. **In Transit**: 
   - HTTPS/TLS encryption (production)
   - Currently HTTP (development)

2. **At Rest**:
   - MySQL user permissions
   - Database password protection
   - Environment variable storage

3. **Input Sanitization**:
   - Parameterized queries prevent SQL injection
   - Body-parser limits prevent payload attacks
   - Input validation on both client and server

### ACID Compliance
- **Atomicity**: Transaction either fully commits or rolls back
- **Consistency**: ENUM and constraints maintain valid states
- **Isolation**: Row-level locks prevent race conditions
- **Durability**: InnoDB WAL ensures data persistence

---

## Scalability Considerations

### Current Limitations
- Single server instance
- Single database instance
- No caching layer
- Synchronous processing

### Scaling Strategies

#### Horizontal Scaling (Application Tier)
```
                    ┌─────────────┐
                    │ Load Balancer│
                    └──────┬───────┘
                           │
        ┌──────────────────┼──────────────────┐
        │                  │                  │
   ┌────▼────┐       ┌────▼────┐       ┌────▼────┐
   │ Server 1│       │ Server 2│       │ Server 3│
   └────┬────┘       └────┬────┘       └────┬────┘
        │                  │                  │
        └──────────────────┼──────────────────┘
                           │
                    ┌──────▼───────┐
                    │   Database   │
                    └──────────────┘
```

**Implementation**:
- Use Nginx or HAProxy for load balancing
- Session-less design (stateless API)
- Connection pooling per instance

#### Database Scaling

**Read Replicas**:
```
┌────────────┐      ┌─────────────┐
│   Master   │─────▶│  Replica 1  │
│  (Writes)  │      │   (Reads)   │
└──────┬─────┘      └─────────────┘
       │            ┌─────────────┐
       └───────────▶│  Replica 2  │
                    │   (Reads)   │
                    └─────────────┘
```

**Sharding** (by region/warehouse):
```
┌──────────────┐   ┌──────────────┐   ┌──────────────┐
│   Shard 1    │   │   Shard 2    │   │   Shard 3    │
│ Warehouse A  │   │ Warehouse B  │   │ Warehouse C  │
│ SHP-A001-999 │   │ SHP-B001-999 │   │ SHP-C001-999 │
└──────────────┘   └──────────────┘   └──────────────┘
```

#### Caching Layer

```
┌────────────┐
│ Redis Cache│
│            │
│ - Shipment │
│   status   │
│ - OTP      │
│   attempts │
└─────┬──────┘
      │
   [Cache Miss]
      │
      ▼
┌─────────────┐
│  Database   │
└─────────────┘
```

**Implementation**:
```javascript
// Check cache first
const cachedShipment = await redis.get(`shipment:${shipment_id}`);
if (cachedShipment) return JSON.parse(cachedShipment);

// Cache miss - query database
const shipment = await db.query(...);
await redis.setex(`shipment:${shipment_id}`, 3600, JSON.stringify(shipment));
return shipment;
```

---

## Deployment Architecture

### Development Environment
```
┌─────────────────────┐
│   Developer Machine │
│                     │
│  ┌──────────────┐   │
│  │ Android App  │   │
│  └──────┬───────┘   │
│         │           │
│  ┌──────▼───────┐   │
│  │ Node Server  │   │
│  │ (Port 3000)  │   │
│  └──────┬───────┘   │
│         │           │
│  ┌──────▼───────┐   │
│  │    MySQL     │   │
│  │ (Port 3306)  │   │
│  └──────────────┘   │
└─────────────────────┘
```

### Production Environment
```
┌─────────────────────────────────────────────┐
│              Cloud Provider                 │
│                                             │
│  ┌───────────────────────────────────────┐ │
│  │      Application Load Balancer        │ │
│  │         (SSL Termination)             │ │
│  └──────────────┬────────────────────────┘ │
│                 │                           │
│  ┌──────────────┼───────────────────┐      │
│  │              │                   │      │
│  │  ┌───────────▼──────┐  ┌────────▼────┐ │
│  │  │  EC2 Instance 1  │  │EC2 Instance2│ │
│  │  │   Node.js API    │  │ Node.js API │ │
│  │  └───────┬──────────┘  └────┬────────┘ │
│  │          │                   │          │
│  │          └───────┬───────────┘          │
│  │                  │                      │
│  │          ┌───────▼──────────┐           │
│  │          │   RDS MySQL      │           │
│  │          │  (Multi-AZ)      │           │
│  │          └──────────────────┘           │
│  │                                         │
│  │          ┌──────────────────┐           │
│  │          │ S3 (APK Storage) │           │
│  │          └──────────────────┘           │
│  └─────────────────────────────────────────┘
└─────────────────────────────────────────────┘
```

---

## Monitoring & Observability

### Logging Strategy

**Application Logs**:
```javascript
console.log(`[${timestamp}] ${req.method} ${req.path}`);
console.log(`[${timestamp}] Response: ${res.statusCode}`);
console.error('Error:', err.message, err.stack);
```

**Database Logs**:
- Slow query log (>1 second)
- Error log
- Binary log (replication/recovery)

### Metrics to Track

1. **Performance**:
   - API response time (P50, P95, P99)
   - Database query duration
   - Connection pool utilization

2. **Business**:
   - Deliveries confirmed per hour
   - Failed OTP attempts
   - Average time to delivery

3. **System**:
   - CPU/Memory usage
   - Network throughput
   - Disk I/O

### Health Checks

```javascript
app.get('/health', async (req, res) => {
  try {
    await db.query('SELECT 1');
    res.json({ status: 'healthy', db: 'connected' });
  } catch (error) {
    res.status(503).json({ status: 'unhealthy', db: 'disconnected' });
  }
});
```

---

## Future Enhancements

1. **Real-time Updates**:
   - WebSocket connections
   - Push notifications to customers
   - Live delivery tracking

2. **Analytics Dashboard**:
   - Admin web portal
   - Delivery statistics
   - Agent performance metrics

3. **Multi-factor Authentication**:
   - SMS OTP generation
   - Photo proof of delivery
   - GPS location verification

4. **Offline Support**:
   - Local database (SQLite)
   - Sync when online
   - Conflict resolution

5. **AI Integration**:
   - Route optimization
   - Delivery time prediction
   - Fraud detection

---

**Document Version**: 1.0  
**Last Updated**: 2025-01-15  
**Author**: System Architect
