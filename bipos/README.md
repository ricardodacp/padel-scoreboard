# Padel Scoreboard for the Amazfit Bip

This prototype tests touchscreen input on the original Amazfit Bip (A1608). Tapping **OUR POINT** asks the watch to send the same Bluetooth short-press event that the Android scoreboard receives through Gadgetbridge. When Bluetooth is connected, the watch displays **Check phone**. Check the Android scoreboard to confirm that it recorded the point.

The watch app stays open when the backlight turns off. Briefly press the side button to turn the light back on. Hold the button or swipe right to return to the watch face. The Android app keeps the match score.

## Install on a watch already running BipOS

If the watch already runs the matching **BipOS 0.5.5 build 7 for firmware 1.1.2.05 (non-Latin)**, return to the watch face and use Gadgetbridge to install only `Padel-BipOS-0.5.5-b7-1.1.2.05-ENGLISH-v5.res`. Disconnect and reconnect the watch so BipOS reloads its application list. The prototype appears as **Padel v5**. If **Applications** is hidden, enable **Alipay** in the watch's Gadgetbridge settings under **Display → Display items**.

## Install on the watch

Build `Padel-BipOS-0.5.5-b7-1.1.2.05-ENGLISH-v5.res` before starting the installation. [Build on Linux](#build-on-linux)

The package requires **BipOS 0.5.5 build 7**, based on firmware **1.1.2.05 (non-Latin)**. Stock firmware **1.1.6.34 (non-Latin)** uses a different set of resources. Installation changes the watch firmware. Gadgetbridge documents a possible downgrade and marks this transition as untested. [Amazfit Bip firmware and installation](https://gadgetbridge.org/internals/specifics/amazfit-bip/) · [BipOS flashing order](https://gadgetbridge.org/internals/specifics/amazfit-bip-os/#flashing)

1. Confirm that the watch is an **A1608**, sync any data you want to keep, charge the watch, and verify that Gadgetbridge is connected. Keep a matching **1.1.6.34** recovery set on hand before proceeding. Gadgetbridge lists the stock firmware's MD5 as `005a7e0c7e0524e5aa7c298d9f220430` and the v84 resource file's MD5 as `d9a0b2040a20276941af82fcf23fa1e1`. Availability of those stock files for manual recovery is still unconfirmed.
2. Download the firmware and font using **Download raw file** on each GitHub page. [BipOS 0.5.5 b7 1.1.2.05 English firmware](https://github.com/ngxson/amazfit-bip-web/blob/74ee2ba142f88d1a7d08babe61e8ff372b431661/public/files/fw/BipOS_0.5.5_b7_not_latin_1.1.2.05_ENGLISH.fw) · [BOLD V6.2 non-Latin font](https://github.com/ngxson/amazfit-bip-web/blob/74ee2ba142f88d1a7d08babe61e8ff372b431661/public/files/font/BOLD_V6.2_not_latin.ft)
3. Copy those two files and `Padel-BipOS-0.5.5-b7-1.1.2.05-ENGLISH-v5.res` to the Android device. Open the `.fw`, `.ft`, and `.res` files in Gadgetbridge in that order, waiting for each transfer to finish. After the firmware restarts the watch, wait for Gadgetbridge to reconnect before continuing. After installing the resources, disconnect and reconnect the watch. [Example installation using the same firmware base and font](https://meinard.dev/blog/amazfit-bip-os/#flashing)
4. In Gadgetbridge, verify that the short-press action sends the broadcast expected by the Android scoreboard. Start a test match on the phone and select the serving team. On the watch, open **Applications → Padel v5** and tap **OUR POINT** once. Check that the Android app records exactly one point, then repeat after a few seconds. If the watch loses its Bluetooth connection, it displays **No Bluetooth**.

## Build on Linux

Install Git, Make, Python 3, and the GNU Arm Embedded Toolchain with `arm-none-eabi-gcc`, `arm-none-eabi-ld`, and `arm-none-eabi-objcopy`. Run these commands from the `bipos` directory.

```sh
mkdir -p vendor
git clone https://github.com/MNVolkov/libbip.git vendor/libbip
git -C vendor/libbip checkout df2e0122fa7fd3954df818c63ab9a43f29fa0b1b
make
```

`make` writes the executable to `build/padel_bip.elf`. To create the installable resource file, download the matching base resources and relocation table to the `bipos` directory. [Base resources (.res)](https://github.com/ngxson/amazfit-bip-web/blob/74ee2ba142f88d1a7d08babe61e8ff372b431661/public/files/res/BipOS_0.5.5_b7_not_latin_1.1.2.05_ENGLISH.res) · [LIBBIP relocation table (.bin)](https://github.com/ngxson/amazfit-bip-web/blob/74ee2ba142f88d1a7d08babe61e8ff372b431661/public/files/libbip/BipOS_0.5.5_b7_not_latin_1.1.2.05_ENGLISH.bin)

```sh
python3 pack-res.py \
  BipOS_0.5.5_b7_not_latin_1.1.2.05_ENGLISH.res \
  BipOS_0.5.5_b7_not_latin_1.1.2.05_ENGLISH.bin \
  build/padel_bip.elf \
  build/Padel-BipOS-0.5.5-b7-1.1.2.05-ENGLISH-v5.res
```

The firmware, fonts, and base resources are available separately. Check that the original terms grant you redistribution rights before sharing those files or a resource package that incorporates them. Include the applicable `libbip` license and notices if you distribute a binary linked against it. [libbip repository](https://github.com/MNVolkov/libbip)
