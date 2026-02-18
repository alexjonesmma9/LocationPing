# Server Implementation Instructions (v2 - Star Topology / RBAC)

The requirements have evolved. The server now acts as a centralized "Layer 2 Switch", managing session states and role-based access control (RBAC).

## Data Structure
1.  **Users Table (In-Memory)**: 
    *   Map of `username` -> `UserSession { role, token, lastSeen }`
    *   **Roles**: `USER`, `ADMIN`.
2.  **Blacklist (Persistent/JSON)**: 
    *   List of `usernames` banned from the network.
3.  **Pings List**:
    *   Standard storage, but now includes `author` and `type` ("LOCATION" or "COORD").

## Authentication Credentials
*   **User Password** (Role: USER): `Espan@1500$$`
*   **Admin Password** (Role: ADMIN): `Adm1nEsp@na#@`
*   *Note: These should likely be environment variables, but for this specific implementation, they are the required keys.*

## API Endpoints

### 1. Authentication
**`POST /api/auth/login`**
*   **Body**: `{"username": "PlayerName", "password": "..."}`
*   **Logic**:
    *   Check if `username` is in **Blacklist**. If yes -> Return 403 Forbidden.
    *   If `password` == `Adm1nEsp@na#@` -> Set Role = `ADMIN`. Generate Token. Return 200 `{ "token": "...", "role": "ADMIN" }`.
    *   If `password` == `Espan@1500$$` -> Set Role = `USER`. Generate Token. Return 200 `{ "token": "...", "role": "USER" }`.
    *   Else -> Return 401.

### 2. Pings (The "Switching" Logic)
**`GET /api/pings`**
*   **Headers**: `X-Auth-Token: <token>`
*   **Logic**:
    *   Validate Token. Look up User.
    *   If User is in **Blacklist** (late ban check) -> Return 403.
    *   Return list of active pings.

**`POST /api/pings`**
*   **Headers**: `X-Auth-Token: <token>`
*   **Body**: 
    ```json
    {
      "x": 100, "y": 64, "z": -200,
      "label": "Base", 
      "dimension": "minecraft:overworld",
      "duration": "5m", 
      "type": "LOCATION" // or "COORD"
    }
    ```
*   **Logic**:
    *   Validate Token. Get `User`.
    *   **Blacklist Check**: If blacklisted, reject.
    *   **Type Logic**:
        *   If `type` is `COORD`: Require `User.role == ADMIN`. If User, return 403.
        *   If `type` is `LOCATION`: 
            *   Search existing pings where `author == User.username` AND `type == LOCATION`.
            *   Delete them (Enforce "only one location ping per user").
    *   Save new ping with `expiresAt` calculated from `duration`.
    *   Return 200.

### 3. Blacklist Management (Admin Only)
**`POST /api/blacklist`**
*   **Headers**: `X-Auth-Token` (Must be ADMIN)
*   **Body**: `{"username": "BadPlayer"}`
*   **Logic**: Add to blacklist. Revoke any active sessions for that user.

**`DELETE /api/blacklist`** (Optional for removing from blacklist)
*   **Headers**: `X-Auth-Token` (Must be ADMIN)
*   **Body**: `{"username": "BadPlayer"}`

**`GET /api/blacklist`**
*   **Headers**: `X-Auth-Token` (Must be ADMIN)
*   **Logic**: Return list of blacklisted strings.

### 4. Deletion
**`DELETE /api/pings/:id`**
*   **Headers**: `X-Auth-Token`
*   **Logic**:
    *   If Admin: Can delete any ping.
    *   If User: Can only delete pings where `ping.author == user.username`.

## Auto-Expiration
*   Background task/Check on request: Remove pings where `now > expiresAt`.
