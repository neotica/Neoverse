# Nusk Database Schema

This document is the reference for nusk's PostgreSQL schema. The executable
source of truth is [`migrations/0001_init.sql`](../migrations/0001_init.sql);
`docs/nusk.md` §6 remains the implementation spec.

## Scope and ownership

Nusk owns these tables in its own database (`db_nusk` locally):

- `chat_users`
- `conversations`
- `direct_conversations`
- `conversation_members`
- `messages`
- `kinships`
- `friend_requests`

Nusk does **not** own auth users. Authentication data lives in the auth service
(neoserver/auth3) and is never joined across databases. `chat_users` is a local
projection used for display names and stable peer lookup.

`_sqlx_migrations` is managed by SQLx and should not be modified by hand.

## Entity-relationship overview

```mermaid
erDiagram
    conversations ||--|| direct_conversations : "1:1 pair"
    conversations ||--o{ conversation_members : "members"
    conversations ||--o{ messages : "messages"

    chat_users {
        uuid user_id PK
        text username
        timestamptz updated_at
    }

    conversations {
        uuid id PK
        text last_message_preview
        timestamptz created_at
        timestamptz updated_at
    }

    direct_conversations {
        uuid conversation_id PK
        uuid user_low
        uuid user_high
    }

    conversation_members {
        uuid conversation_id PK
        uuid user_id PK
        timestamptz hidden_at
        uuid last_read_message_id
    }

    messages {
        uuid id PK
        uuid conversation_id
        uuid sender_id
        uuid client_message_id
        text body
        timestamptz created_at
    }

    kinships {
        uuid user_low PK
        uuid user_high PK
        timestamptz created_at
    }

    friend_requests {
        uuid id PK
        uuid sender_id
        uuid receiver_id
        timestamptz created_at
    }
```

`chat_users` is intentionally not FK-linked to memberships, messages, or
conversations. Auth users can disappear without deleting the surviving member's
conversation or message history.

## Tables

### `chat_users`

Local username projection for peers and senders.

| Column | Type | Null | Default | Notes |
|---|---|---|---|---|
| `user_id` | `uuid` | no | — | Primary key; matches auth3's user id. |
| `username` | `text` | no | — | Current display name, upserted on writes. |
| `updated_at` | `timestamptz` | no | `now()` | Updated by upserts. |

- No foreign key to auth3; this is a cache/projection.
- Upserted when creating a conversation and when sending a message.
- If a peer's row is absent, API responses use `username: "deleted_user"`.

### `conversations`

One row per direct conversation. The row owns timestamps, ordering, and the
denormalized inbox preview.

| Column | Type | Null | Default | Notes |
|---|---|---|---|---|
| `id` | `uuid` | no | — | Primary key; server-generated UUIDv7. |
| `last_message_preview` | `text` | yes | `NULL` | First 200 Unicode scalar values of the latest body. |
| `created_at` | `timestamptz` | no | `now()` | Creation time. |
| `updated_at` | `timestamptz` | no | `now()` | Set to the latest message's `created_at`. |

Inbox ordering is `updated_at DESC, id DESC`.

### `direct_conversations`

Enforces the unique unordered pair for 1:1 chats.

| Column | Type | Null | Default | Notes |
|---|---|---|---|---|
| `conversation_id` | `uuid` | no | — | PK, FK to `conversations(id)` `ON DELETE CASCADE`. |
| `user_low` | `uuid` | no | — | Smaller UUID of the pair. |
| `user_high` | `uuid` | no | — | Larger UUID of the pair. |

Constraints:

- `CHECK (user_low < user_high)`
- `UNIQUE (user_low, user_high)`

Application code must always compute the ordered pair before inserting or
querying. Concurrent creation can hit the unique constraint; the winner is
re-selected rather than returning a 500.

### `conversation_members`

Per-user membership and inbox state.

| Column | Type | Null | Default | Notes |
|---|---|---|---|---|
| `conversation_id` | `uuid` | no | — | FK to `conversations(id)` `ON DELETE CASCADE`. |
| `user_id` | `uuid` | no | — | Auth user id. No FK to `chat_users`. |
| `hidden_at` | `timestamptz` | yes | `NULL` | Per-user inbox hiding; `NULL` means visible. |
| `last_read_message_id` | `uuid` | yes | `NULL` | Reserved for future read receipts; currently unused. |

Primary key: `(conversation_id, user_id)`.

Deleting a member row never deletes the conversation by itself. A conversation
is deleted when it has no remaining members.

### `messages`

Plain-text messages with client-side idempotency.

| Column | Type | Null | Default | Notes |
|---|---|---|---|---|
| `id` | `uuid` | no | — | Primary key; server-generated UUIDv7 (time-ordered). |
| `conversation_id` | `uuid` | no | — | FK to `conversations(id)` `ON DELETE CASCADE`. |
| `sender_id` | `uuid` | no | — | Auth user id. No FK to `chat_users`; survives deletion. |
| `client_message_id` | `uuid` | no | — | Client idempotency key. |
| `body` | `text` | no | — | Trimmed body, 1-4000 Unicode scalar values. |
| `created_at` | `timestamptz` | no | `now()` | Insert time; also copied to `conversations.updated_at`. |

Constraint: `UNIQUE (conversation_id, client_message_id)`.

A duplicate idempotency key returns the existing row with HTTP 200 and does not
rebroadcast WebSocket events.

### `kinships`

One accepted friendship per unordered pair.

| Column | Type | Null | Default | Notes |
|---|---|---|---|---|
| `user_low` | `uuid` | no | — | Smaller auth user id. |
| `user_high` | `uuid` | no | — | Larger auth user id. |
| `created_at` | `timestamptz` | no | `now()` | Used as `friendsSince` in API responses. |

Primary key: `(user_low, user_high)`.

Constraints:

- `CHECK (user_low < user_high)` — always store the ordered pair.

No FKs to `chat_users`; account deletion removes the rows explicitly.

### `friend_requests`

Pending friend requests. Rows are deleted on accept, decline, or cancel, so this
table contains only pending requests.

| Column | Type | Null | Default | Notes |
|---|---|---|---|---|
| `id` | `uuid` | no | — | Primary key; server-generated UUIDv7. |
| `sender_id` | `uuid` | no | — | Requesting auth user. |
| `receiver_id` | `uuid` | no | — | Target auth user. |
| `created_at` | `timestamptz` | no | `now()` | Request time. |

Constraints/indexes:

- `CHECK (sender_id <> receiver_id)`
- unique `(least(sender_id, receiver_id), greatest(sender_id, receiver_id))` —
  prevents duplicate and reverse pending requests for the same pair.
- indexes on `sender_id` and `receiver_id` for listing/cleanup.

No FKs to `chat_users`; `chat_users` is upserted when the request is created.

## Indexes

| Index | Table | Definition / purpose |
|---|---|---|
| `chat_users_pkey` | `chat_users` | Primary key on `user_id`. |
| `conversations_pkey` | `conversations` | Primary key on `id`. |
| `direct_conversations_pkey` | `direct_conversations` | Primary key on `conversation_id`. |
| `direct_conversations_unique_pair` | `direct_conversations` | Unique `(user_low, user_high)`; enforces one conversation per pair. |
| `conversation_members_pkey` | `conversation_members` | Primary key `(conversation_id, user_id)`. |
| `conversation_members_user_visible_idx` | `conversation_members` | Partial btree on `user_id WHERE hidden_at IS NULL`; fast visible inbox. |
| `conversation_members_user_idx` | `conversation_members` | Btree on `user_id`; membership checks and account deletion. |
| `messages_pkey` | `messages` | Primary key on `id`. |
| `messages_conversation_id_client_message_id_key` | `messages` | Unique `(conversation_id, client_message_id)`; idempotent sends. |
| `messages_conversation_id_idx` | `messages` | Btree on `(conversation_id, id DESC)`; `before`/`after` cursor scans. |
| `kinships_pkey` | `kinships` | Primary key `(user_low, user_high)`; prevents duplicate friendships. |
| `kinships_user_high_idx` | `kinships` | Btree on `user_high`; reverse-side friend-list lookups. |
| `friend_requests_pkey` | `friend_requests` | Primary key on `id`. |
| `friend_requests_pair_idx` | `friend_requests` | Unique unordered pair; prevents duplicate/reverse pending requests. |
| `friend_requests_receiver_idx` | `friend_requests` | Btree on `receiver_id`; incoming requests and cleanup. |
| `friend_requests_sender_idx` | `friend_requests` | Btree on `sender_id`; outgoing requests and cleanup. |

## Invariants and application rules

- **Ordered pairs:** `user_low < user_high` is enforced by a check and a unique
  constraint for both `direct_conversations` and `kinships`. Never store an
  unordered pair.
- **Message ordering:** IDs are server-generated UUIDv7 values; `before` and
  `after` compare raw UUIDs, not timestamps.
- **Denormalized preview:** `conversations.last_message_preview` is updated in
  the same transaction as the message insert and `updated_at`.
- **Hiding:** `hidden_at` is per member. Hiding affects only the caller. A new
  message clears `hidden_at` for all members.
- **Pending friend requests only:** `friend_requests` rows are deleted on
  accept/decline/cancel. Duplicate and reverse requests are blocked by the
  unordered-pair unique index.
- **Friend cleanup:** account deletion removes the user's `friend_requests` and
  `kinships` rows, so they disappear from the other user's list.
- **Deleted peers:** Removing `chat_users` does not remove conversations or
  messages. Surviving members still see the conversation; the peer's username
  falls back to `deleted_user`.
- **No cross-service FKs:** `user_id`, `sender_id`, `user_low`, and `user_high`
  are auth identifiers, not local users. Do not add FKs to `chat_users`.
- **Timestamps:** DB values are `timestamptz`; API values are Unix epoch
  milliseconds (`i64`).
- **Read receipts:** `last_read_message_id` is intentionally nullable and
  unreferenced until the feature exists.

## Common queries

### Inbox

```sql
select c.id,
       c.last_message_preview,
       c.created_at,
       c.updated_at,
       case when d.user_low = $1 then d.user_high else d.user_low end as peer_id,
       peer.username as peer_username
from conversation_members m
join conversations c on c.id = m.conversation_id
join direct_conversations d on d.conversation_id = c.id
left join chat_users peer
       on peer.user_id = case when d.user_low = $1 then d.user_high else d.user_low end
where m.user_id = $1 and m.hidden_at is null
order by c.updated_at desc, c.id desc;
```

### Membership check

```sql
select exists(select 1 from conversations where id = $1),
       exists(select 1 from conversation_members
              where conversation_id = $1 and user_id = $2);
```

Missing conversation maps to 404; existing conversation without membership maps
to 403.

### Message pagination

```sql
-- before cursor: older messages
select id, conversation_id, sender_id, body, created_at
from messages
where conversation_id = $1 and id < $2
order by id desc
limit $3;

-- after cursor: newer messages (reconnect backfill)
select id, conversation_id, sender_id, body, created_at
from messages
where conversation_id = $1 and id > $2
order by id asc
limit $3;
```

The API fetches `limit + 1` rows to decide whether `nextCursor` is present.

### Idempotent insert

```sql
insert into messages
    (id, conversation_id, sender_id, client_message_id, body, created_at)
values ($1, $2, $3, $4, $5, $6)
on conflict (conversation_id, client_message_id) do nothing
returning id, conversation_id, sender_id, body, created_at;
```

A returned row means a fresh message (201 + WebSocket broadcast). No row means
fetch the existing message and return 200 without rebroadcasting.

### Unhide on new message

```sql
update conversation_members
set hidden_at = null
where conversation_id = $1 and hidden_at is not null;
```

### Account-deletion cleanup

```sql
delete from friend_requests
where sender_id = $1 or receiver_id = $1;

delete from kinships
where user_low = $1 or user_high = $1;

delete from conversation_members where user_id = $1;

delete from conversations c
where not exists (
    select 1 from conversation_members m where m.conversation_id = c.id
);

delete from chat_users where user_id = $1;
```

The conversation delete cascades to `direct_conversations` and `messages` for
conversations that lost their last member. Shared conversations remain intact.

### Friend list

```sql
select case when k.user_low = $1 then k.user_high else k.user_low end as peer_id,
       peer.username,
       k.created_at
from kinships k
left join chat_users peer
       on peer.user_id = case when k.user_low = $1 then k.user_high else k.user_low end
where k.user_low = $1 or k.user_high = $1
order by k.created_at desc;
```

### Pending friend requests

```sql
select r.id,
       r.receiver_id,
       r.created_at,
       case when r.receiver_id = $1 then r.sender_id else r.receiver_id end as peer_id,
       peer.username
from friend_requests r
left join chat_users peer
       on peer.user_id = case when r.receiver_id = $1 then r.sender_id else r.receiver_id end
where r.sender_id = $1 or r.receiver_id = $1
order by r.created_at desc;
```

### Accept friend request

```sql
-- Lock the pending request for the receiver; bind sender_id as $3 next.
select sender_id
from friend_requests
where id = $1 and receiver_id = $2
for update;

insert into kinships (user_low, user_high)
values (least($2::uuid, $3::uuid), greatest($2::uuid, $3::uuid))
on conflict (user_low, user_high) do nothing;

delete from friend_requests where id = $1;
```

## Migrations and local development

- Migrations are embedded with `sqlx::migrate!("./migrations")` and run at boot
  when `RUN_MIGRATIONS=true` (default). The current files are
  `0001_init.sql` (chat) and `0002_friends.sql` (kinships/requests).
- SQLx records applied versions in `_sqlx_migrations`.
- Migration files are append-only. Never edit an applied migration; add a new
  numbered file instead.
- Tests use `#[sqlx::test(migrations = "./migrations")]`, which creates and drops
  isolated databases; the configured role needs `CREATEDB`.
- Local development uses the `db_nusk` database inside the existing `neoserver`
  Postgres container on host port `5433`. Auth3 uses its own database; do not
  point nusk at the auth service's database.