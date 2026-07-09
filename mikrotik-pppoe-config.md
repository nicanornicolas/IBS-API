# MikroTik PPPoE Server Configuration Guide
## Integration with IBS Billing System (RADIUS-based Authentication)

This guide provides a step-by-step procedure to configure a MikroTik router to act as a **PPPoE (Point-to-Point Protocol over Ethernet) Server**. Under this architecture, the MikroTik router intercepts PPPoE connection requests from subscriber home routers (CPEs) and delegates the authentication and speed limit (Rate Limit) enforcement to the IBS REST API via FreeRADIUS.

---

## 1. Network Topology & Physical Connections

To host PPPoE sessions, your network topology must distinguish between the WAN (internet source) and the LAN/Distribution network (connecting subscribers).

```
                      Internet (ISP Fiber/Ethernet)
                                   │
                           [ether1 (WAN Port)]
                                   │
                         ┌──────────────────┐
                         │  MikroTik Router │ (Acts as PPPoE Server & Gateway)
                         └─┬──────────────┬─┘
              [ether2]     │              │     [ether3-10] (or Bridge Interface)
                           ▼              ▼
                     ┌───────────┐  ┌───────────┐
                     │ Switch A  │  │ Switch B  │  <─── Distribution Switches (Layer 2)
                     └─────┬─────┘  └─────┬─────┘
                           │              │
                           ▼              ▼
                     ┌───────────┐  ┌───────────┐
                     │ Subscriber│  │ Subscriber│  <─── Client Home Routers (CPE)
                     │  Router 1 │  │  Router 2 │       Configured in PPPoE WAN Mode
                     └───────────┘  └───────────┘
```

### Physical Wiring Requirements
1. **WAN Input (`ether1`)**: Connected to your ISP gateway to supply internet to the MikroTik router.
2. **PPPoE Distribution Ports (`ether2` to `ether10`)**: Wired directly to distribution switches or base stations. All client home routers (CPEs) connect to these switches or wireless receivers. 
3. **Layer 2 Transparency**: All intermediate switches, fiber media converters, or wireless bridges between the MikroTik and client home routers must operate purely at **Layer 2 (transparent bridge mode)**. PPPoE discovery frames (PADI/PADR) cannot traverse Layer 3 boundaries (routers/NAT gateways).

---

## 2. MikroTik CLI Configuration Commands

Run the following commands in the MikroTik Terminal (CLI) to configure the PPPoE Server.

### Step A: Configure WAN & NAT Masquerade
First, ensure your MikroTik router has internet access on `ether1` and nat masquerading is active.

```routeros
# Set up WAN DHCP Client to obtain public IP from ISP
/ip dhcp-client
add interface=ether1 disabled=no comment="ISP WAN Uplink"

# Create a NAT rule so authenticated PPPoE clients can access the internet
/ip firewall nat
add chain=srcnat out-interface=ether1 action=masquerade comment="NAT Masquerade for WAN"
```

### Step B: Create a Local Bridge for PPPoE Server
If you want to run the PPPoE server on multiple ports, bind them to a bridge interface.

```routeros
# Create the bridge
/interface bridge
add name=bridge-pppoe comment="PPPoE Server Interface Bridge"

# Add distribution ports to the bridge
/interface bridge port
add bridge=bridge-pppoe interface=ether2
add bridge=bridge-pppoe interface=ether3
add bridge=bridge-pppoe interface=ether4
```

### Step C: Configure Local IP Addressing & IP Pools
Assign a local gateway IP to the PPPoE interface and define the IP pool that will be allocated to PPPoE clients.

```routeros
# Assign gateway IP to the bridge (used as Local IP in PPPoE profiles)
/ip address
add address=10.100.10.1/24 interface=bridge-pppoe comment="PPPoE Local Gateway"

# Create the IP pool for PPPoE clients (e.g., 10.100.10.2 - 10.100.10.254)
/ip pool
add name=pppoe-pool ranges=10.100.10.2-10.100.10.254
```

### Step D: Create PPPoE Profile
The profile defines settings shared by PPPoE connections, such as the local gateway IP, allocated client DNS, and IP pools.

```routeros
# Create the PPP profile
/ppp profile
add name=pppoe-profile \
    local-address=10.100.10.1 \
    remote-address=pppoe-pool \
    dns-server=8.8.8.8,8.8.4.4 \
    change-tcp-mss=yes \
    comment="IBS PPPoE Client Profile"
```

### Step E: Enable the PPPoE Server (Service)
Now, initialize the PPPoE Server service on the bridge interface.

```routeros
# Create PPPoE service instance
/interface pppoe-server server
add service-name=pppoe-service \
    interface=bridge-pppoe \
    default-profile=pppoe-profile \
    one-session-per-host=yes \
    keepalive-timeout=10 \
    max-mru=1480 \
    max-mtu=1480 \
    disabled=no
```
> [!IMPORTANT]
> The default MTU/MRU for PPPoE should be set to `1480` (or `1492`). Setting it to `1500` will cause packet fragmentation issues over standard Ethernet ports, which leads to slow webpage loads or broken SSL handshakes.

### Step F: Configure RADIUS Client Integration
To delegate authentication to the FreeRADIUS server linked with the IBS REST API, configure AAA on the router:

```routeros
# Tell the PPP system to authenticate users via RADIUS
/ppp aaa
set use-radius=yes accounting=yes interim-update=1m

# Configure RADIUS server connection
# Replace '184.168.21.114' with your RADIUS server IP and 'my_shared_secret' with your RADIUS secret.
/radius
add service=ppp \
    address=184.168.21.114 \
    secret=my_shared_secret \
    authentication-port=1812 \
    accounting-port=1813 \
    timeout=3s \
    comment="IBS billing RADIUS server"
```

---

## 3. Visual Winbox Configuration Guide

For administrators who prefer the Winbox Graphic User Interface:

### Step 1: Create Bridge & Bind Ports
1. Open **Winbox**, click on **Bridge** -> **Bridge** tab -> **+** (Add). Name it `bridge-pppoe`.
2. Click on the **Ports** tab -> **+** (Add). Select `ether2` and assign it to bridge `bridge-pppoe`. Repeat for other distribution ports (e.g., `ether3`, `ether4`).

### Step 2: Assign Gateway IP & IP Pool
1. Go to **IP** -> **Addresses** -> Click **+** (Add). Enter `10.100.10.1/24` and choose Interface `bridge-pppoe`.
2. Go to **IP** -> **Pool** -> Click **+** (Add). Name it `pppoe-pool` and set the Address Range to `10.100.10.2-10.100.10.254`.

### Step 3: Create PPP Profile
1. Go to **PPP** -> **Profiles** tab -> Click **+** (Add). Name it `pppoe-profile`.
2. Set **Local Address** to `10.100.10.1`.
3. Set **Remote Address** to `pppoe-pool`.
4. Set **DNS Servers** to `8.8.8.8` and `8.8.4.4`.
5. Go to **Protocols** tab -> Set **Change TCP MSS** to `yes`. Click OK.

### Step 4: Configure PPPoE Server
1. Go to **PPP** -> **PPPoE Servers** tab -> Click **+** (Add).
2. Set **Service Name** to `pppoe-service`.
3. Set **Interface** to `bridge-pppoe`.
4. Set **Default Profile** to `pppoe-profile`.
5. Check the box for **One Session Per Host**. Set **Max MTU** and **Max MRU** to `1480`. Click OK.

### Step 5: Configure AAA & RADIUS Client
1. Go to **PPP** -> Click **Secrets** tab -> Click the **AAA** button at the top.
2. Check **Use Radius** and **Accounting**. Set **Interim Update** to `00:01:00` (1 minute). Click OK.
3. In the left navigation, click on **Radius** -> Click **+** (Add).
4. Check **ppp** under Services.
5. Enter your RADIUS Server **Address** and **Secret**.
6. Set **Timeout** to `3000` ms (3 seconds). Click OK.

---

## 4. Downstream Subscriber Router (CPE) Setup

On the subscriber's home router (e.g. TP-Link, D-Link, Tenda, Huawei):

1. **Physical Cable connection**: Connect the ethernet cable from the building's switch (routed to the MikroTik PPPoE bridge) to the **WAN port** of the customer's router.
2. **WAN Configuration**:
   - Access the router admin portal (usually `192.168.0.1` or `192.168.1.1`).
   - Change the **WAN Connection Type** from *Dynamic IP (DHCP)* to **PPPoE**.
   - Input the **Username** and **Password** created for the customer in the IBS Billing portal (e.g. Username: `cust_john`, Password: `my-pppoe-pass`).
   - Save and Apply. The router will send a connection request, establish an authenticated tunnel, receive an IP from `pppoe-pool`, and gain internet access.

---

## 5. End-to-End Authentication Workflow (How it Coordinates)

Here is how the MikroTik configuration works in harmony with the Spring Boot IBS backend:

1. **Session Request**: The CPE router sends a connection request containing the subscriber's username and password over the bridge interface.
2. **RADIUS Relayer**: The MikroTik intercepts this and forwards a RADIUS Access-Request packet to FreeRADIUS.
3. **IBS Authentication API**: FreeRADIUS forwards this request to the IBS REST endpoint `/api/v1/pppoe/radius/auth` (defined in [PppoeController.java](file:///home/never-broke-again/Downloads/IBS-API220620261031/ibs-api/src/main/java/com/ikonex/ibs_api/customer/controller/PppoeController.java#L154-L158)).
4. **Validation Check**: The backend service [RadiusService.java](file:///home/never-broke-again/Downloads/IBS-API220620261031/ibs-api/src/main/java/com/ikonex/ibs_api/customer/service/RadiusService.java#L46-L100):
   - Verifies the PPPoE account exists and status is `ACTIVE`.
   - Matches the password hash.
   - Verifies the subscription is valid and has not expired.
5. **Rate-Limit Enforcement**: If valid, IBS returns `ACCEPT` along with the `mikrotikRateLimit` (e.g., `10M/10M`) mapped to the subscription package.
6. **MikroTik Queue Provisioning**: FreeRADIUS returns an Access-Accept packet containing the attribute `Mikrotik-Rate-Limit = "10M/10M"`. The MikroTik router accepts the session, assigns the client an IP, and **automatically creates a dynamic Simple Queue** limiting that client's IP speed to 10 Mbps Download / 10 Mbps Upload.
7. **Expiry Disconnect**: When the customer's subscription expires, the background scheduler in IBS runs and calls `mikrotikService.disconnectPppUser(deviceId, username)` (defined in [MikrotikService.java](file:///home/never-broke-again/Downloads/IBS-API220620261031/ibs-api/src/main/java/com/ikonex/ibs_api/customer/service/MikrotikService.java)), immediately killing the client's PPPoE tunnel on the MikroTik router and locking them out of the network until renewal.

