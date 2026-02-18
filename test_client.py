import requests
import json
import time
import random

# Configuration - PASTE YOUR REAL RENDER URL HERE
# Example: "https://your-app-name.onrender.com"
SERVER_URL = "https://locationpingserv.onrender.com" 

# Credentials
USER_PASS = "Espana_1500NLS"
ADMIN_PASS = "Adm1n_EspanaNLS"

def login(username, password):
    print(f"\n--- Logging in as {username} ---")
    try:
        res = requests.post(f"{SERVER_URL}/api/auth/login", json={
            "username": username,
            "password": password
        })
        if res.status_code == 200:
            data = res.json()
            print(f"Logged in! Role: {data['role']}")
            return data["token"]
        else:
            print(f"Login failed: {res.status_code} - {res.text}")
            return None
    except Exception as e:
        print(f"Error: {e}")
        return None

def send_ping(token, username, role, label=None):
    x = random.randint(-100, 100)
    y = random.randint(64, 100)
    z = random.randint(-100, 100)
    
    # User pings are LOCATION, Admin can be COORD
    type_ = "COORD" if role == "ADMIN" and label else "LOCATION"
    lbl = label if label else f"{username} [LOC]"
    
    print(f"\n--- Sending {type_} Ping as {username} ---")
    
    payload = {
        "x": x,
        "y": y,
        "z": z,
        "label": lbl,
        "dimension": "minecraft:overworld",
        "duration": "5m",
        "type": type_
    }
    
    headers = {"X-Auth-Token": token}
    res = requests.post(f"{SERVER_URL}/api/pings", json=payload, headers=headers)
    print(f"Status: {res.status_code}, Body: {res.text}")

def main():
    # 1. Admin Ping (Random Coords)
    # Replaced _Dvck with AdminUser
    token_admin = login("AdminUser", ADMIN_PASS)
    if token_admin:
        send_ping(token_admin, "AdminUser", "ADMIN", "Admin Base")
    
    # 2. Regular User Ping (Random Coords)
    token_user = login("RegularUser", USER_PASS)
    if token_user:
        send_ping(token_user, "RegularUser", "USER")
        
    # 3. Another Admin Ping
    if token_admin:
        send_ping(token_admin, "AdminUser", "ADMIN", "Hidden Vault")
        
    # 4. Unauthorized User (Should Fail)
    print("\n--- Sending Ping as Unauthorized User ---")
    payload = {
        "x": 0, "y": 100, "z": 0,
        "label": "Hacker",
        "dimension": "minecraft:overworld",
        "duration": "5m"
    }
    # No Authorization header / Bad token
    res = requests.post(f"{SERVER_URL}/api/pings", json=payload, headers={"X-Auth-Token": "INVALID_TOKEN"})
    print(f"Status: {res.status_code} (Expected 401/403)")

if __name__ == "__main__":
    main()
