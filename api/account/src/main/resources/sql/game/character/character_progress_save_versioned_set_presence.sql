UPDATE character_progress
SET x = ?, z = ?, level = ?, last_login = ?, run_energy = ?,
    xp_rate_in_hundreds = ?,
    online_central_world_id = ?, online_session_heartbeat = CURRENT_TIMESTAMP,
    last_logout = CURRENT_TIMESTAMP,
    save_version = save_version + 1,
    last_online_save_at = CURRENT_TIMESTAMP
WHERE character_id = ? AND save_version = ?
