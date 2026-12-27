# /// script
# requires-python = ">=3.11,<3.14"
# dependencies = [
#   "cryptography",
#   "winrt-runtime",
#   "winrt-Windows.Devices.Bluetooth",
#   "winrt-Windows.Devices.Bluetooth.GenericAttributeProfile",
#   "winrt-Windows.Foundation",
#   "winrt-Windows.Foundation.Collections",
#   "winrt-Windows.Storage.Streams",
# ]
# ///
"""Fake CB350 over real Bluetooth LE. Run: uv run tools/fake_bike.py. Arrows = Up/Down, Backspace = Back, Enter = Enter, q = quit.
From another terminal: uv run tools/fake_bike.py send down enter back"""
import asyncio
import os
import socket
import sys
import threading
import time
from uuid import UUID

CONTROL = ("127.0.0.1", 47350)
KEYS = {"up": 1, "down": 2, "back": 3, "enter": 4, "hold": 9}

if sys.argv[1:2] == ["send"]:
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
        for i, word in enumerate(sys.argv[2:]):
            if i:
                time.sleep(0.8)  # longer than the app's 550 ms double-press window
            s.sendto(word.encode(), CONTROL)
    sys.exit()

from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.primitives.padding import PKCS7
from winrt.windows.devices.bluetooth import BluetoothError
from winrt.windows.devices.bluetooth.genericattributeprofile import (
    GattCharacteristicProperties as Prop,
    GattLocalCharacteristicParameters,
    GattProtectionLevel,
    GattServiceProvider,
    GattServiceProviderAdvertisingParameters,
    GattWriteOption,
)
from winrt.windows.storage.streams import DataWriter

# UUIDs mirror Protocol.kt.
VEHICLE_SERVICE = "4d87b1ea-528b-4798-b002-e2e1442a2e86"
VEHICLE_INFO = "4d87b1eb-528b-4798-b002-e2e1442a2e86"  # placeholder, the app never reads it
DATA_SERVICE = "8536e103-6771-4d4b-9702-287cb5e1340f"
DATA_CONTROL = "d2e23443-f1ad-4293-a70b-a9fd163f7b00"
BUTTONS = "6c060578-d1d9-460a-b86f-eb97f01b2227"
ASSIGN_SERVICE = "f0746e98-61d6-4570-be7e-7635c65c21cb"
ASSIGN_CONTROL = "4f5fbe6b-474b-4820-833f-95bfbf525d9f"
SECURITY_SERVICE = "592c1017-9c7b-4a35-aba6-f268592fb8fc"
SECURITY_CONTROL = "4fa28b27-6938-48f8-980e-7c7c9acc6c1e"
SECURITY_SOURCE = "ebb3656f-03a5-44ce-a22c-70cfccf5e247"
SECURITY_STATUS = "a65b7152-589e-4933-a426-8f729bfad439"

LAYOUT = {
    VEHICLE_SERVICE: {VEHICLE_INFO: Prop.READ},
    DATA_SERVICE: {DATA_CONTROL: Prop.WRITE_WITHOUT_RESPONSE | Prop.NOTIFY, BUTTONS: Prop.NOTIFY},
    ASSIGN_SERVICE: {ASSIGN_CONTROL: Prop.WRITE_WITHOUT_RESPONSE | Prop.NOTIFY},
    SECURITY_SERVICE: {SECURITY_CONTROL: Prop.WRITE, SECURITY_SOURCE: Prop.READ, SECURITY_STATUS: Prop.READ},
}


def log(text):
    print(f"{time.strftime('%H:%M:%S')} {text}", flush=True)


def crc16_le(data):
    crc = 0
    for byte in data:
        crc ^= byte
        for _ in range(8):
            crc = (crc >> 1) ^ 0xA001 if crc & 1 else crc >> 1
    return crc.to_bytes(2, "little")


def aes(key, data, encrypt):
    cipher = Cipher(algorithms.AES(key), modes.ECB())
    if encrypt:
        pad = PKCS7(128).padder()
        enc = cipher.encryptor()
        return enc.update(pad.update(data) + pad.finalize()) + enc.finalize()
    dec = cipher.decryptor()
    unpad = PKCS7(128).unpadder()
    return unpad.update(dec.update(data) + dec.finalize()) + unpad.finalize()


def to_buffer(data):
    writer = DataWriter()
    writer.write_bytes(data)
    return writer.detach_buffer()


class FakeBike:
    def __init__(self):
        self.loop = asyncio.get_running_loop()
        self.key = None
        self.response = b""
        self.counter = 0
        self.assignments = 0
        self.providers = []
        self.chars = {}

    async def start(self):
        for service, chars in LAYOUT.items():
            result = await GattServiceProvider.create_async(UUID(service))
            if result.error != BluetoothError.SUCCESS:
                raise SystemExit(f"Windows refused service {service}: {result.error.name}")
            provider = result.service_provider
            for uuid, props in chars.items():
                params = GattLocalCharacteristicParameters()
                params.characteristic_properties = props
                params.read_protection_level = GattProtectionLevel.PLAIN
                params.write_protection_level = GattProtectionLevel.PLAIN
                made = await provider.service.create_characteristic_async(UUID(uuid), params)
                if made.error != BluetoothError.SUCCESS:
                    raise SystemExit(f"Windows refused characteristic {uuid}: {made.error.name}")
                char = made.characteristic
                char.add_read_requested(lambda _, a, u=uuid: self.defer(self.on_read, u, a))
                char.add_write_requested(lambda _, a, u=uuid: self.defer(self.on_write, u, a))
                if uuid == BUTTONS:
                    char.add_subscribed_clients_changed(
                        lambda c, _: log(f"button subscribers: {len(c.subscribed_clients)}"))
                self.chars[uuid] = char
            self.providers.append(provider)
        # Only the scan-filter UUID is discoverable: one 128-bit UUID fills the advert.
        for provider in self.providers[1:] + self.providers[:1]:
            params = GattServiceProviderAdvertisingParameters()
            params.is_connectable = True
            params.is_discoverable = provider is self.providers[0]
            provider.start_advertising(params)
        await asyncio.sleep(1)
        log(f"advertising: {self.providers[0].advertisement_status.name}")

    def stop(self):
        for provider in self.providers:
            provider.stop_advertising()

    def defer(self, handler, uuid, args):
        deferral = args.get_deferral()

        async def run():
            try:
                await handler(uuid, await args.get_request_async())
            except Exception as e:
                log(f"ERROR in {handler.__name__}: {e!r}")
            finally:
                deferral.complete()

        asyncio.run_coroutine_threadsafe(run(), self.loop)

    async def on_read(self, uuid, request):
        value = {SECURITY_STATUS: bytes([1 if self.key else 0]), SECURITY_SOURCE: self.response}.get(uuid, b"\0")
        request.respond_with_value(to_buffer(value[request.offset:]))

    async def on_write(self, uuid, request):
        data = bytes(request.value)
        if uuid == SECURITY_CONTROL:
            self.security(data)
        if request.option == GattWriteOption.WRITE_WITH_RESPONSE:
            request.respond()
        if uuid == ASSIGN_CONTROL:
            if data[0] == 3:
                log(f"assignments done: {self.assignments} registered")
                self.assignments = 0
            elif data[0] in (1, 2):
                self.assignments += 1
                await self.notify(ASSIGN_CONTROL, data[:3] + b"\x01")
            else:
                log(f"UNEXPECTED assignment command: {data.hex()}")
        elif uuid == DATA_CONTROL:
            if data[0] == 0x0B:
                log("!!! FIRMWARE UPDATE COMMAND RECEIVED. The app must never send this !!!")
            elif data[0] in (0x01, 0x0A):
                log(f"data command: {data.hex()}")
                await self.notify(DATA_CONTROL, data[:2] + b"\x01")
            else:
                log(f"UNEXPECTED data command: {data.hex()}")

    def security(self, data):
        if data[0] == 2 and len(data) == 129:
            self.key = os.urandom(16)
            plain = bytes(110) + self.key + crc16_le(self.key)
            n = int.from_bytes(data[1:], "big")
            self.response = pow(int.from_bytes(plain, "big"), 65537, n).to_bytes(128, "big")
            log("key exchange: sent a new key")
        elif data[0] == 1 and self.key:
            try:
                ok = aes(self.key, data[2:], False) == b"\x03" + crc16_le(b"\x03")
            except ValueError:
                ok = False
            self.counter += 1
            text = (b"\x01" if ok else b"\x00") + self.counter.to_bytes(4, "little")
            self.response = b"\0\0" + aes(self.key, text, True)
            log(f"key validation: {'OK' if ok else 'REJECTED'}")
        else:
            self.response = b""
            log(f"UNEXPECTED security write ({len(data)} B)")

    async def notify(self, uuid, data):
        await self.chars[uuid].notify_value_async(to_buffer(data))

    async def press(self, name):
        if name not in KEYS:
            log(f"unknown key: {name}")
        elif not len(self.chars[BUTTONS].subscribed_clients):
            log(f"{name}: no phone connected")
        else:
            await self.notify(BUTTONS, bytes([KEYS[name]]))
            log(f"pressed {name}")


def read_keyboard(put):
    import msvcrt
    plain = {"\r": "enter", "\x08": "back", "q": "quit"}
    arrows = {"H": "up", "P": "down"}
    while True:
        ch = msvcrt.getwch()
        name = arrows.get(msvcrt.getwch()) if ch in "\0\xe0" else plain.get(ch)
        if name:
            put(name)


async def main():
    loop = asyncio.get_running_loop()
    queue = asyncio.Queue()

    class Control(asyncio.DatagramProtocol):
        def datagram_received(self, data, addr):
            queue.put_nowait(data.decode(errors="replace"))

    await loop.create_datagram_endpoint(Control, local_addr=CONTROL)
    bike = FakeBike()
    await bike.start()
    if sys.stdin.isatty():
        put = lambda name: loop.call_soon_threadsafe(queue.put_nowait, name)
        threading.Thread(target=read_keyboard, args=(put,), daemon=True).start()
        log("Arrows = Up/Down, Backspace = Back, Enter = Enter, q = quit")
    try:
        while (name := await queue.get()) != "quit":
            await bike.press(name)
    finally:
        bike.stop()
        log("bike off")


try:
    asyncio.run(main())
except KeyboardInterrupt:
    pass
