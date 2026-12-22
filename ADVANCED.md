# 😼 Advanced
⬇️ Advanced options waiting for you to discover are below. ⬇️

Do you need help? Join [our community](https://anbui.ovh/community/) now!

## 🔃 Upgrade tool
Upgrade or change the Qemu version you want to use without resetting the Bread VM using the Terminal.

QEMU 7.2.22 - 3dfx:
```bash
apk add bash && curl -H 'Cache-Control: no-cache' -o setup.sh https://raw.githubusercontent.com/AnBui2004/BreadVM/refs/heads/master/qemu/7.2.22/upgrade.sh?ref_type=heads && chmod +rwx setup.sh && ./setup.sh; rm setup.sh
```

## ⚙️ Bootstraps

QEMU 7.2.22 - 3dfx:
- [For Android ARM (64-bit)](https://go.anbui.ovh/pool/alpine/packages/3.19/qemu/7.2.22/202609/base-3dfx-arm64-v8a.tar.gz)
- [For Android ARM (32-bit)](https://go.anbui.ovh/pool/alpine/packages/3.19/qemu/7.2.22/202609/base-armeabi-v7a.tar.gz)
- [For Android x86 (64-bit)](https://go.anbui.ovh/pool/alpine/packages/3.19/qemu/7.2.22/202609/base-3dfx-x86_64.tar.gz)
- [For Android x86 (32-bit)](https://go.anbui.ovh/pool/alpine/packages/3.19/qemu/7.2.22/202609/base-x86.tar.gz)
- [See more at the Internet Archive](https://archive.org/details/qemu-7-2-22-for-bread-vm-nbab0)

## 💽 3Dfx Wrappers

- [For x86_64v2](https://raw.githubusercontent.com/AnBui2004/BreadVM/refs/heads/master/3dfx/3dfx-wrappers-x86_64v2.iso)
- [For x86_64](https://raw.githubusercontent.com/AnBui2004/BreadVM/refs/heads/master/3dfx/3dfx-wrappers-x86_64.iso)
- [For i686](https://raw.githubusercontent.com/AnBui2004/BreadVM/refs/heads/master/3dfx/3dfx-wrappers-i686.iso)
- [For i586](https://raw.githubusercontent.com/AnBui2004/BreadVM/refs/heads/master/3dfx/3dfx-wrappers-i586.iso)

## 🔬 For developers
[Build libXlorie.so](termux-x11/README.md)