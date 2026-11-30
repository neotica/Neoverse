# Nusk WebSocket Proxy Requirement

## Status
Resolved: the WebSocket issue was Nginx, not Nusk or Neoserver.

## Symptom
The Android client reached Nusk, but the WebSocket upgrade returned `400 Bad Request`.
Messages only appeared after leaving and re-entering the chat, because that triggered
a REST history fetch.

## Root cause
The Nginx route for the chat service was not forwarding the WebSocket upgrade.

## Required Nginx behavior
The reverse proxy must forward the WebSocket handshake and keep the connection open:

```nginx
location /nusk/ {
    proxy_pass http://<nusk-upstream>/;
    proxy_http_version 1.1;
    proxy_set_header Upgrade $http_upgrade;
    proxy_set_header Connection "upgrade";
    proxy_set_header Authorization $http_authorization;
    proxy_read_timeout 3600s;
    proxy_buffering off;
}

location /internal/ {
    deny all;
}
```

Also verify that the upstream host and Cloudflare pass these headers:

- `Authorization`
- `Connection: Upgrade`
- `Upgrade: websocket`
- `Sec-WebSocket-Version`
- `Sec-WebSocket-Key`

## Backend impact
- Nusk: no changes required.
- Neoserver: no changes required.
- The Android client must use a WebSocket-capable Ktor engine (OkHttp), not
  `ktor-client-android`.

## Verification
- Valid-token WebSocket upgrade returns `101 Switching Protocols`.
- Two open chat screens receive messages live.
- REST remains available for initial history and reconnect backfill.
