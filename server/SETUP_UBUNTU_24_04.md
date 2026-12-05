# Kalamola VPN — Oracle Cloud Ubuntu 24.04 AmneziaWG Setup Guide

## 1. Install AmneziaWG on Ubuntu 24.04
```bash
sudo apt update && sudo apt upgrade -y
sudo apt install -y software-properties-common curl ufw iptables
sudo add-apt-repository -y ppa:amnezia/ppa
sudo apt update
sudo apt install -y amneziawg amneziawg-tools
```

Verify the kernel module loaded cleanly:
```bash
sudo modprobe amneziawg
lsmod | grep amneziawg
```

---

## 2. Enable IP Forwarding + TCP BBR (Best for SCO High-Latency Links)
```bash
sudo tee /etc/sysctl.d/99-kalamola-bbr.conf << 'EOF'
net.ipv4.ip_forward=1
net.ipv6.conf.all.forwarding=1
net.core.default_qdisc=fq
net.ipv4.tcp_congestion_control=bbr
net.core.rmem_max=26214400
net.core.wmem_max=26214400
EOF

sudo sysctl --system
sysctl net.ipv4.tcp_congestion_control
```

---

## 3. Generate Server & Client Keys
```bash
umask 077
awg genkey | tee server_private.key | awg pubkey > server_public.key
awg genkey | tee client_private.key | awg pubkey > client_public.key

echo "SERVER_PRIVATE (put in /etc/amnezia/amneziawg/awg0.conf):" && cat server_private.key
echo "SERVER_PUBLIC  (put in KalamolaTunnelConfig.kt EMBEDDED_SERVER_PUBLIC_KEY):" && cat server_public.key
echo "CLIENT_PRIVATE (put in KalamolaTunnelConfig.kt EMBEDDED_CLIENT_PRIVATE_KEY):" && cat client_private.key
echo "CLIENT_PUBLIC  (put in /etc/amnezia/amneziawg/awg0.conf [Peer]):" && cat client_public.key
```

---

## 4. Install `/etc/amnezia/amneziawg/awg0.conf`
Check your network interface name first (Oracle Cloud Ubuntu 24.04 often uses `ens3` or `enp0s6` instead of `eth0`):
```bash
ip route show default
```
Copy `server/awg0.conf` to `/etc/amnezia/amneziawg/awg0.conf`, replace `eth0` if your NIC is `ens3`/`enp0s6`, and insert your `SERVER_PRIVATE` and `CLIENT_PUBLIC` keys:
```bash
sudo mkdir -p /etc/amnezia/amneziawg
sudo nano /etc/amnezia/amneziawg/awg0.conf
sudo chmod 600 /etc/amnezia/amneziawg/awg0.conf
```

---

## 5. Open UFW & Oracle Cloud Firewall (UDP 443)
```bash
sudo ufw allow 22/tcp
sudo ufw allow 443/udp
sudo ufw --force enable
sudo ufw status
```
**Important (Oracle Cloud Console):**
Go to **Networking → Virtual Cloud Networks → Your VCN → Security Lists → Default Security List → Add Ingress Rules**:
- Source CIDR: `0.0.0.0/0`
- IP Protocol: `UDP`
- Destination Port Range: `443`

---

## 6. Start and Enable AmneziaWG
```bash
sudo systemctl enable --now awg-quick@awg0
sudo awg show
```

---

## 7. Build Signed APK / AAB for WhatsApp Sideloading
- In AI Studio, use the menu to **Export / Generate APK or AAB**, or locally with Gradle:
```bash
gradle :app:assembleRelease
gradle :app:bundleRelease
```
Output APK: `app/build/outputs/apk/release/app-release.apk`
Output AAB: `app/build/outputs/bundle/release/app-release.aab`
