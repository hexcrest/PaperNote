# Appwrite Cloud Setup Guide for PaperNote

PaperNote uses **Appwrite** (Account, Databases, and Storage) as its zero-Google cloud sync backend. Every note, folder, checklist, color tag, pin state, and media attachment (images, voice memos, freehand sketches) is stored offline-first in Room and synced per-user to Appwrite so deleting and reinstalling `PaperNote.apk` on any Android device restores everything automatically upon login.

> **Pre-configured Project:** This workspace already includes `local.properties` pointing to Project ID `6b240224000dc7317422` (`PaperNote`) with database `papernote_db`, collections `folders` & `notes`, bucket `note_attachments`, and Android platform `com.papernote.app` provisioned. You can also change any Endpoint, Project ID, Database ID, Collection IDs, or Bucket ID directly inside the app under **Settings & Cloud Sync → Cloud Settings (Appwrite)** without rebuilding the APK.

---

## 1. Create Project & Register Android Platform

1. Open [Appwrite Console](https://cloud.appwrite.io/) (or your self-hosted Appwrite instance).
2. Create a project named **PaperNote** (or use existing Project ID `6b240224000dc7317422`).
3. Go to **Overview → Integrations → Add Platform → Android**:
   - **Name:** `PaperNote Android`
   - **Package Name:** `com.papernote.app`
   - **SHA-256 Fingerprint (Release Keystore `app/papernote.jks`):**
     `95:25:5C:88:E2:2D:CF:A6:A3:4F:86:A6:E4:DC:60:52:EE:22:11:DD:AE:6B:D3:4E:4B:D6:4F:C6:85:4D:D3:27`

---

## 2. Enable Email/Password Authentication

1. Go to **Auth → Settings**.
2. Ensure **Email/Password** auth method is enabled.

---

## 3. Create Database & Collections

Create a Database:
- **Database Name:** `PaperNote Database`
- **Database ID:** `papernote_db`

### Collection 1: `folders`
- **Collection ID:** `folders`
- **Collection Name:** `Folders`
- **Settings → Permissions:**
  - Role `Users`: check **Create** (leave Read/Update/Delete unchecked at collection level)
  - Enable **Document Security** (`ON`) — PaperNote attaches per-user permissions (`Permission.read(Role.user(userId))`, `Permission.update(Role.user(userId))`, `Permission.delete(Role.user(userId))`) to every folder document.

**Attributes:**

| Key | Type | Size | Required | Default |
|---|---|---|---|---|
| `userId` | String | `64` | Yes | — |
| `name` | String | `128` | Yes | — |
| `iconName` | String | `64` | No | `folder` |
| `colorHex` | String | `16` | No | `#F59E0B` |
| `sortOrder` | Integer | — | No | `0` |
| `isSystem` | Boolean | — | No | `false` |
| `createdAt` | Integer | — | Yes | — |
| `updatedAt` | Integer | — | Yes | — |
| `isDeleted` | Boolean | — | No | `false` |

**Indexes:**
- `idx_folders_user`: Type `key`, Attributes `["userId"]`

---

### Collection 2: `notes`
- **Collection ID:** `notes`
- **Collection Name:** `Notes`
- **Settings → Permissions:**
  - Role `Users`: check **Create**
  - Enable **Document Security** (`ON`) — PaperNote sets `Permission.read/update/delete(Role.user(userId))` per document.

**Attributes:**

| Key | Type | Size | Required | Default |
|---|---|---|---|---|
| `userId` | String | `64` | Yes | — |
| `folderId` | String | `64` | No | `null` |
| `title` | String | `500` | No | `""` |
| `content` | Mediumtext (or String `65535`) | — | No | `""` |
| `richSpansJson` | Mediumtext (or String `65535`) | — | No | `"[]"` |
| `checklistJson` | Mediumtext (or String `65535`) | — | No | `"[]"` |
| `attachmentsJson` | Mediumtext (or String `65535`) | — | No | `"[]"` |
| `labelsJson` | String | `4000` | No | `"[]"` |
| `colorKey` | String | `32` | No | `"DEFAULT"` |
| `isPinned` | Boolean | — | No | `false` |
| `isLocked` | Boolean | — | No | `false` |
| `isChecklistMode` | Boolean | — | No | `false` |
| `reminderAt` | Integer | — | No | `null` |
| `isTrashed` | Boolean | — | No | `false` |
| `trashedAt` | Integer | — | No | `null` |
| `createdAt` | Integer | — | Yes | — |
| `updatedAt` | Integer | — | Yes | — |

**Indexes:**
- `idx_notes_user`: Type `key`, Attributes `["userId"]`
- `idx_notes_user_updated`: Type `key`, Attributes `["userId", "updatedAt"]`, Orders `["ASC", "DESC"]`

---

## 4. Create Storage Bucket (`note_attachments`)

Go to **Storage → Create Bucket**:
- **Bucket ID:** `note_attachments`
- **Name:** `Note Attachments`
- **Settings → Permissions:**
  - Role `Users`: check **Create**
  - Enable **File Security** (`ON`) — PaperNote attaches `Permission.read/update/delete(Role.user(userId))` per uploaded image, voice memo, or drawing.
- **Allowed File Extensions:** `jpg`, `jpeg`, `png`, `webp`, `m4a`, `mp3`, `aac`, `wav`, `ogg`, `svg`
- **Encryption:** Enabled
- **Compression:** `gzip`

---

## 5. Build Configuration (`local.properties`)

```properties
sdk.dir=D\:\\Android\\Sdk
APPWRITE_ENDPOINT=https://sgp.cloud.appwrite.io/v1
APPWRITE_PROJECT_ID=6b240224000dc7317422
APPWRITE_DATABASE_ID=papernote_db
APPWRITE_FOLDERS_COLLECTION_ID=folders
APPWRITE_NOTES_COLLECTION_ID=notes
APPWRITE_BUCKET_ID=note_attachments
```

Or configure these values live inside **PaperNote → Settings & Cloud Sync → Cloud Settings (Appwrite)**.
